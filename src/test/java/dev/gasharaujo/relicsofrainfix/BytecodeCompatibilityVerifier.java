package dev.gasharaujo.relicsofrainfix;

import cpw.mods.modlauncher.api.ITransformer;
import dev.gasharaujo.relicsofrainfix.core.LegacyRelicsApiTransformer;
import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.AbilitiesData;
import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.AbilityData;
import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.LevelingSourceData;
import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.LevelingSourcesData;
import dev.gasharaujo.relicsofrainfix.legacy.data.research.ResearchData;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.stream.Collectors;
import net.neoforged.coremod.CoreModScriptingEngine;
import net.neoforged.coremod.ICoreModScriptSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

public final class BytecodeCompatibilityVerifier {
    private static final String ADDON_PREFIX = "meow/binary/relicsofrain/";
    private static final String BRIDGE_PREFIX = "dev/gasharaujo/relicsofrainfix/legacy/";
    private static final String CURRENT_RELIC_ITEM =
        "it/hurts/sskirillss/relics/items/relics/base/RelicItem";
    private static final String ADDON_RELIC_ITEM = ADDON_PREFIX + "item/AbstractRORItem";
    private static final String LEGACY_RELIC_ITEM = BRIDGE_PREFIX + "LegacyRelicItem";
    private static final String LEGACY_RENDERABLE = BRIDGE_PREFIX + "client/LegacyRenderableCurio";
    private static final String LEGACY_RUNTIME = BRIDGE_PREFIX + "LegacyRuntime";
    private static final String LEGACY_RELIC_DATA = BRIDGE_PREFIX + "data/RelicData";

    private static final Set<String> RELIC_ITEMS = Set.of(
        ADDON_PREFIX + "item/relic/BrokenMirrorItem",
        ADDON_PREFIX + "item/relic/BustlingFungusItem",
        ADDON_PREFIX + "item/relic/CrowbarItem",
        ADDON_PREFIX + "item/relic/EnergyDrinkItem",
        ADDON_PREFIX + "item/relic/FrostRelicItem",
        ADDON_PREFIX + "item/relic/IrradiantPearlItem",
        ADDON_PREFIX + "item/relic/KatanaTrinketItem",
        ADDON_PREFIX + "item/relic/MimicCoreItem",
        ADDON_PREFIX + "item/relic/PlatinumHorseshoeItem",
        ADDON_PREFIX + "item/relic/SoldierSyringeItem",
        ADDON_PREFIX + "item/relic/UkuleleItem",
        ADDON_PREFIX + "item/relic/UnlabeledSyringeItem",
        ADDON_PREFIX + "item/relic/WaxQuailItem"
    );

    private static final List<String> BANNED = List.of(
        "it/hurts/sskirillss/relics/client/models/items/CurioModel",
        "it/hurts/sskirillss/relics/init/CreativeTabRegistry",
        "it/hurts/sskirillss/relics/init/EffectRegistry",
        "it/hurts/sskirillss/relics/items/relics/base/IRelicItem",
        "it/hurts/sskirillss/relics/items/relics/base/IRenderableCurio",
        "it/hurts/sskirillss/relics/items/relics/base/data/RelicData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/AbilitiesData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/AbilityData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/LevelingData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/LevelingSourceData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/LevelingSourcesData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/StatData",
        "it/hurts/sskirillss/relics/items/relics/base/data/leveling/misc/UpgradeOperation",
        "it/hurts/sskirillss/relics/items/relics/base/data/research/ResearchData",
        "it/hurts/sskirillss/relics/items/relics/base/data/style/BeamsData",
        "it/hurts/sskirillss/relics/items/relics/base/data/style/StyleData",
        "it/hurts/sskirillss/relics/items/relics/base/data/style/TooltipData",
        "it/hurts/sskirillss/relics/items/relics/MagicMirrorItem",
        "it/hurts/sskirillss/relics/network/packets/sync/S2CEntityTargetPacket"
    );

    private static final Map<String, ClassNode> CLASS_CACHE = new HashMap<>();
    private static final Set<String> RESOLVED_API_TYPES = new LinkedHashSet<>();
    private static int checkedReferences;
    private static int checkedAddonHierarchyReferences;

    private record TransformedClass(String className, ClassNode node, byte[] bytes) {
    }

    private BytecodeCompatibilityVerifier() {
    }

    public static void main(String[] arguments) throws Exception {
        if (arguments.length != 2) {
            throw new IllegalArgumentException("Expected Relics of Rain JAR and compatibility JAR");
        }
        Path addon = Path.of(arguments[0]);
        Path compat = Path.of(arguments[1]);
        ITransformer<ClassNode> transformer = loadCoreModTransformer(compat);
        Set<String> targets = transformer.targets().stream()
            .map(ITransformer.Target::className)
            .collect(Collectors.toSet());
        Set<String> javaTargets = new LegacyRelicsApiTransformer().targets().stream()
            .map(ITransformer.Target::className)
            .collect(Collectors.toSet());
        if (!targets.equals(javaTargets)) {
            throw new AssertionError("JavaScript and Java transformer targets differ");
        }

        int classCount = 0;
        Set<String> seenTargets = new HashSet<>();
        List<TransformedClass> transformedClasses = new ArrayList<>();
        try (ZipFile archive = new ZipFile(addon.toFile())) {
            var entries = archive.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) continue;
                classCount++;
                byte[] bytes = archive.getInputStream(entry).readAllBytes();
                ClassNode node = new ClassNode();
                new ClassReader(bytes).accept(node, 0);
                String className = node.name.replace('/', '.');
                if (!targets.contains(className)) {
                    throw new AssertionError("Add-on class is outside the complete transformer audit: " + className);
                }
                seenTargets.add(className);
                transformer.transform(node, null);
                ClassWriter writer = new ClassWriter(0);
                node.accept(writer);
                bytes = writer.toByteArray();
                new ClassReader(bytes);
                CLASS_CACHE.put(node.name, node);
                transformedClasses.add(new TransformedClass(className, node, bytes));
            }
        }
        if (!seenTargets.equals(targets)) {
            Set<String> absent = new HashSet<>(targets);
            absent.removeAll(seenTargets);
            throw new AssertionError("Coremod targets absent from add-on JAR: " + absent);
        }

        for (TransformedClass transformed : transformedClasses) {
            verifyMemberReferences(transformed.node());
            verifyReferencedTypes(transformed.node());
            assertNoBannedReferences(transformed.className(), transformed.bytes());
        }
        verifyMixinBridge();
        verifyItemDefinitions();
        verifySpecialRewrites();
        verifyBridgeSemantics();
        int bridgeClassCount = verifyCompatJar(compat);

        System.out.printf(
            "Verified %d/51 add-on classes and %d bridge classes; resolved %d Relics/bridge member references, "
                + "%d add-on hierarchy calls, and %d API types; no removed Relics symbols remain.%n",
            classCount, bridgeClassCount, checkedReferences, checkedAddonHierarchyReferences,
            RESOLVED_API_TYPES.size()
        );
    }

    @SuppressWarnings("unchecked")
    private static ITransformer<ClassNode> loadCoreModTransformer(Path compat) throws IOException {
        CoreModScriptingEngine engine = new CoreModScriptingEngine();
        engine.loadCoreMod(new JarScriptSource(compat));
        List<ITransformer<?>> transformers = engine.initializeCoreMods();
        if (transformers.size() != 1) {
            throw new AssertionError("Expected one JavaScript coremod transformer, found " + transformers.size());
        }
        ITransformer<?> transformer = transformers.getFirst();
        if (!transformer.getTargetType().equals(cpw.mods.modlauncher.api.TargetType.CLASS)) {
            throw new AssertionError("JavaScript coremod did not create a class transformer");
        }
        return (ITransformer<ClassNode>) transformer;
    }

    private record JarScriptSource(Path jar) implements ICoreModScriptSource {
        @Override
        public String getOwnerId() {
            return "relicsofrain_new_relics_fix";
        }

        @Override
        public Reader readCoreMod() throws IOException {
            return readEntry("coremods/legacy_relics_api.js");
        }

        @Override
        public Reader getAdditionalFile(String name) throws IOException {
            return readEntry(name);
        }

        @Override
        public String getDebugSource() {
            return jar + "!/coremods/legacy_relics_api.js";
        }

        private Reader readEntry(String name) throws IOException {
            try (ZipFile archive = new ZipFile(jar.toFile())) {
                ZipEntry entry = archive.getEntry(name);
                if (entry == null) throw new IOException("Missing coremod resource: " + name);
                return new StringReader(new String(
                    archive.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8
                ));
            }
        }
    }

    private static void verifyMemberReferences(ClassNode node) throws IOException {
        for (var method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && isAuditedOwner(call.owner)) {
                    if (!hasMethod(call.owner, call.name, call.desc, new HashSet<>())) {
                        throw new AssertionError(node.name + " calls missing method "
                            + call.owner + "." + call.name + call.desc);
                    }
                    checkedReferences++;
                    if (call.owner.startsWith(ADDON_PREFIX)) checkedAddonHierarchyReferences++;
                } else if (instruction instanceof FieldInsnNode access && isAuditedOwner(access.owner)) {
                    if (!hasField(access.owner, access.name, access.desc, new HashSet<>())) {
                        throw new AssertionError(node.name + " accesses missing field "
                            + access.owner + "." + access.name + access.desc);
                    }
                    checkedReferences++;
                    if (access.owner.startsWith(ADDON_PREFIX)) checkedAddonHierarchyReferences++;
                }
            }
        }
    }

    private static boolean isAuditedOwner(String owner) {
        return owner.startsWith(ADDON_PREFIX)
            || owner.startsWith(BRIDGE_PREFIX)
            || owner.startsWith("it/hurts/sskirillss/relics/");
    }

    private static boolean hasMethod(
        String internalName, String name, String descriptor, Set<String> visited
    ) throws IOException {
        if (internalName == null || !visited.add(internalName)) return false;
        ClassNode type = readClass(internalName);
        if (findDeclaredMethod(type, name, descriptor) != null) return true;
        if (name.equals("<init>")) return false;
        if (internalName.equals(ADDON_RELIC_ITEM)
            && hasMethod(LEGACY_RELIC_ITEM, name, descriptor, visited)) return true;
        if (hasMethod(type.superName, name, descriptor, visited)) return true;
        for (String contract : type.interfaces) {
            if (hasMethod(contract, name, descriptor, visited)) return true;
        }
        return false;
    }

    private static boolean hasField(
        String internalName, String name, String descriptor, Set<String> visited
    ) throws IOException {
        if (internalName == null || !visited.add(internalName)) return false;
        ClassNode type = readClass(internalName);
        for (var field : type.fields) {
            if (field.name.equals(name) && field.desc.equals(descriptor)) return true;
        }
        if (hasField(type.superName, name, descriptor, visited)) return true;
        for (String contract : type.interfaces) {
            if (hasField(contract, name, descriptor, visited)) return true;
        }
        return false;
    }

    private static MethodNode findDeclaredMethod(ClassNode type, String name, String descriptor) {
        for (var method : type.methods) {
            if (method.name.equals(name) && method.desc.equals(descriptor)) return method;
        }
        return null;
    }

    private static ClassNode readClass(String internalName) throws IOException {
        ClassNode cached = CLASS_CACHE.get(internalName);
        if (cached != null) return cached;
        try (InputStream stream = BytecodeCompatibilityVerifier.class.getClassLoader()
            .getResourceAsStream(internalName + ".class")) {
            if (stream == null) throw new AssertionError("Mapped owner class is absent: " + internalName);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            CLASS_CACHE.put(internalName, node);
            return node;
        }
    }

    private static void verifyReferencedTypes(ClassNode node) throws IOException {
        recordTypeName(node.superName);
        for (String contract : node.interfaces) recordTypeName(contract);
        for (var field : node.fields) recordDescriptor(field.desc);
        for (var method : node.methods) {
            recordDescriptor(method.desc);
            for (var instruction : method.instructions) {
                if (instruction instanceof TypeInsnNode typeInstruction) {
                    if (typeInstruction.desc.startsWith("[")) recordDescriptor(typeInstruction.desc);
                    else recordTypeName(typeInstruction.desc);
                } else if (instruction instanceof FieldInsnNode fieldInstruction) {
                    recordTypeName(fieldInstruction.owner);
                    recordDescriptor(fieldInstruction.desc);
                } else if (instruction instanceof MethodInsnNode methodInstruction) {
                    recordTypeName(methodInstruction.owner);
                    recordDescriptor(methodInstruction.desc);
                } else if (instruction instanceof InvokeDynamicInsnNode dynamicInstruction) {
                    recordDescriptor(dynamicInstruction.desc);
                    recordHandle(dynamicInstruction.bsm);
                    for (Object argument : dynamicInstruction.bsmArgs) recordConstant(argument);
                } else if (instruction instanceof LdcInsnNode constantInstruction) {
                    recordConstant(constantInstruction.cst);
                } else if (instruction instanceof MultiANewArrayInsnNode arrayInstruction) {
                    recordDescriptor(arrayInstruction.desc);
                } else if (instruction instanceof FrameNode frame) {
                    recordFrame(frame.local);
                    recordFrame(frame.stack);
                }
            }
        }
    }

    private static void recordFrame(List<Object> entries) throws IOException {
        if (entries == null) return;
        for (Object entry : entries) if (entry instanceof String name) recordTypeName(name);
    }

    private static void recordConstant(Object value) throws IOException {
        if (value instanceof Type type) recordType(type);
        else if (value instanceof Handle handle) recordHandle(handle);
        else if (value instanceof ConstantDynamic dynamic) {
            recordDescriptor(dynamic.getDescriptor());
            recordHandle(dynamic.getBootstrapMethod());
            for (int index = 0; index < dynamic.getBootstrapMethodArgumentCount(); index++) {
                recordConstant(dynamic.getBootstrapMethodArgument(index));
            }
        }
    }

    private static void recordHandle(Handle handle) throws IOException {
        recordTypeName(handle.getOwner());
        recordDescriptor(handle.getDesc());
    }

    private static void recordDescriptor(String descriptor) throws IOException {
        if (descriptor != null) recordType(Type.getType(descriptor));
    }

    private static void recordType(Type type) throws IOException {
        if (type.getSort() == Type.METHOD) {
            recordType(type.getReturnType());
            for (Type argument : type.getArgumentTypes()) recordType(argument);
        } else if (type.getSort() == Type.ARRAY) {
            recordType(type.getElementType());
        } else if (type.getSort() == Type.OBJECT) {
            recordTypeName(type.getInternalName());
        }
    }

    private static void recordTypeName(String internalName) throws IOException {
        if (internalName == null || !isAuditedOwner(internalName)
            || !RESOLVED_API_TYPES.add(internalName)) return;
        readClass(internalName);
    }

    private static void verifyMixinBridge() throws IOException {
        ClassNode mixin = readClass("dev/gasharaujo/relicsofrainfix/mixin/RelicItemCompatMixin");
        if (!mixin.interfaces.contains(LEGACY_RELIC_ITEM)) {
            throw new AssertionError("RelicItem mixin does not add the legacy contract");
        }
        Set<String> targets = mixinTargets(mixin);
        if (!targets.equals(Set.of(ADDON_RELIC_ITEM))) {
            throw new AssertionError("Relics of Rain bridge must target only its add-on base: " + targets);
        }
        if (targets.contains(CURRENT_RELIC_ITEM)) {
            throw new AssertionError("Relics of Rain bridge leaked onto the global RelicItem base");
        }
        MethodNode template = findDeclaredMethod(
            readClass(LEGACY_RELIC_ITEM), "constructDefaultRelicTemplate",
            "()Lit/hurts/sskirillss/relics/api/relics/RelicTemplate;"
        );
        if (template == null || (template.access & Opcodes.ACC_ABSTRACT) != 0) {
            throw new AssertionError("Legacy relic template translator is not concrete");
        }
        MethodNode legacyDefinition = findDeclaredMethod(
            readClass(LEGACY_RELIC_ITEM), "constructDefaultRelicData",
            "()L" + LEGACY_RELIC_DATA + ";"
        );
        if (legacyDefinition == null || (legacyDefinition.access & Opcodes.ACC_ABSTRACT) == 0) {
            throw new AssertionError("Legacy relic definition is not a direct interface contract");
        }
        assertCalls(
            LEGACY_RELIC_ITEM, "constructLegacyRelicData",
            LEGACY_RELIC_ITEM, "constructDefaultRelicData"
        );
    }

    private static Set<String> mixinTargets(ClassNode mixin) {
        Set<String> targets = new HashSet<>();
        readMixinTargets(mixin.visibleAnnotations, targets);
        readMixinTargets(mixin.invisibleAnnotations, targets);
        return targets;
    }

    private static void readMixinTargets(List<AnnotationNode> annotations, Set<String> targets) {
        if (annotations == null) return;
        for (AnnotationNode annotation : annotations) {
            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")
                || annotation.values == null) continue;
            for (int index = 0; index < annotation.values.size(); index += 2) {
                String key = String.valueOf(annotation.values.get(index));
                if (!key.equals("value") && !key.equals("targets")) continue;
                if (annotation.values.get(index + 1) instanceof List<?> values) {
                    for (Object value : values) {
                        if (value instanceof Type type) targets.add(type.getInternalName());
                        else targets.add(String.valueOf(value).replace('.', '/'));
                    }
                }
            }
        }
    }

    private static void verifyItemDefinitions() throws IOException {
        String definitionDescriptor = "()L" + LEGACY_RELIC_DATA + ";";
        for (String itemName : RELIC_ITEMS) {
            ClassNode item = readClass(itemName);
            MethodNode definition = findDeclaredMethod(item, "constructDefaultRelicData", definitionDescriptor);
            if (definition == null || (definition.access & Opcodes.ACC_ABSTRACT) != 0) {
                throw new AssertionError("Legacy definition was not transformed for " + itemName);
            }
        }
        ClassNode crowbar = readClass(ADDON_PREFIX + "item/relic/CrowbarItem");
        if (!crowbar.interfaces.contains(LEGACY_RELIC_ITEM)) {
            throw new AssertionError("Crowbar no longer implements the remapped relic contract");
        }
        for (String renderer : List.of("FrostRelicItem", "PlatinumHorseshoeItem", "UkuleleItem")) {
            ClassNode item = readClass(ADDON_PREFIX + "item/relic/" + renderer);
            if (!item.interfaces.contains(LEGACY_RENDERABLE)) {
                throw new AssertionError(renderer + " no longer implements the renderer bridge");
            }
        }
    }

    private static void verifySpecialRewrites() throws IOException {
        assertCalls(
            ADDON_PREFIX + "item/AbstractRORItem", "onEntityItemUpdate",
            LEGACY_RUNTIME, "onEntityItemUpdate"
        );
        assertCalls(
            ADDON_PREFIX + "item/relic/BrokenMirrorItem$ServerEvents", "onEntityTick",
            LEGACY_RUNTIME, "isMagicMirror"
        );
        assertCalls(
            ADDON_PREFIX + "entity/projectile/LightningArc", "setTarget",
            "it/hurts/sskirillss/relics/network/packets/sync/S2CSyncEntityTargetPacket", "<init>"
        );
    }

    private static void assertCalls(
        String className, String methodName, String owner, String calledMethod
    ) throws IOException {
        ClassNode type = readClass(className);
        for (var method : type.methods) {
            if (!method.name.equals(methodName)) continue;
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(owner) && call.name.equals(calledMethod)) return;
            }
        }
        throw new AssertionError(className + "." + methodName + " lacks rewrite to " + owner + "." + calledMethod);
    }

    private static void verifyBridgeSemantics() throws IOException {
        assertBuilderCalls(
            BRIDGE_PREFIX + "data/leveling/LevelingData", "toTemplate",
            Set.of("initialCost", "step", "maxRank")
        );
        assertBuilderCalls(
            BRIDGE_PREFIX + "data/leveling/StatData", "toTemplate",
            Set.of("initialValue", "thresholdValue", "targetValue", "formatValue")
        );
        assertBuilderCalls(
            BRIDGE_PREFIX + "data/leveling/AbilityData", "toTemplate",
            Set.of("initialMaxLevel", "research", "experienceSources", "passive")
        );

        var sources = LevelingSourcesData.builder()
            .source(LevelingSourceData.abilityBuilder("first").initialValue(1).build())
            .source(LevelingSourceData.abilityBuilder("second").initialValue(2).build())
            .build();
        var abilities = AbilitiesData.builder()
            .ability(AbilityData.builder("first").build())
            .ability(AbilityData.builder("second").build())
            .build()
            .toTemplate(sources);
        if (!List.copyOf(abilities.getAbilities().keySet()).equals(List.of("first", "second"))) {
            throw new AssertionError("Legacy ability order was not preserved");
        }
        for (String ability : List.of("first", "second")) {
            var experienceSources = abilities.getAbilities().get(ability).getExperienceSources().getSources();
            if (!experienceSources.containsKey(ability)) {
                throw new AssertionError("Experience source was not attached to ability " + ability);
            }
        }

        var research = ResearchData.builder().star(0, 1, 2).star(1, 3, 4).link(0, 1).build().toTemplate();
        if (research.getStars().size() != 2 || research.getLinks().size() != 1) {
            throw new AssertionError("Legacy research graph was not preserved");
        }
    }

    private static void assertBuilderCalls(
        String className, String methodName, Set<String> requiredCalls
    ) throws IOException {
        ClassNode type = readClass(className);
        Set<String> calls = new HashSet<>();
        for (var method : type.methods) {
            if (!method.name.equals(methodName)) continue;
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.name);
            }
        }
        if (!calls.containsAll(requiredCalls)) {
            Set<String> missing = new HashSet<>(requiredCalls);
            missing.removeAll(calls);
            throw new AssertionError(className + "." + methodName + " drops conversions " + missing);
        }
    }

    private static void assertNoBannedReferences(String className, byte[] bytes) {
        String constants = new String(bytes, StandardCharsets.ISO_8859_1);
        for (String banned : BANNED) {
            if (constants.contains(banned)) {
                throw new AssertionError(className + " still references removed symbol " + banned);
            }
        }
    }

    private static int verifyCompatJar(Path compat) throws IOException {
        int bridgeClassCount = 0;
        try (ZipFile archive = new ZipFile(compat.toFile())) {
            requireEntry(archive, "META-INF/coremods.json");
            requireEntry(archive, "coremods/legacy_relics_api.js");
            requireEntry(archive, "META-INF/neoforge.mods.toml");
            requireEntry(archive, "relicsofrain_new_relics_fix.mixins.json");
            requireEntry(archive, "dev/gasharaujo/relicsofrainfix/legacy/LegacyRelicItem.class");
            requireEntry(archive, "dev/gasharaujo/relicsofrainfix/legacy/LegacyRuntime.class");
            requireEntry(archive, "dev/gasharaujo/relicsofrainfix/legacy/data/research/ResearchData.class");
            requireEntry(archive, "dev/gasharaujo/relicsofrainfix/mixin/RelicItemCompatMixin.class");
            var entries = archive.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith("it/hurts/sskirillss/relics/")) {
                    throw new AssertionError("Compatibility JAR creates a split Relics package: " + name);
                }
                if (!name.startsWith("dev/gasharaujo/relicsofrainfix/") || !name.endsWith(".class")) continue;
                bridgeClassCount++;
                ClassNode node = new ClassNode();
                new ClassReader(archive.getInputStream(entry)).accept(node, 0);
                CLASS_CACHE.put(node.name, node);
                verifyMemberReferences(node);
                verifyReferencedTypes(node);
            }
        }
        return bridgeClassCount;
    }

    private static void requireEntry(ZipFile archive, String name) {
        if (archive.getEntry(name) == null) throw new AssertionError("Missing JAR entry: " + name);
    }
}
