package dev.gasharaujo.relicsofrainfix.core;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TargetType;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Rewrites every Relics of Rain class before Mixin or FML resolves its Relics 0.10 symbols. */
public final class LegacyRelicsApiTransformer implements ITransformer<ClassNode> {
    private static final String LEGACY_MAGIC_MIRROR =
        "it/hurts/sskirillss/relics/items/relics/MagicMirrorItem";
    private static final String CURRENT_RELIC_ITEM =
        "it/hurts/sskirillss/relics/items/relics/base/RelicItem";
    private static final String LEGACY_RUNTIME =
        "dev/gasharaujo/relicsofrainfix/legacy/LegacyRuntime";

    private static final String PREFIX = "meow.binary.relicsofrain.";

    private static final Set<String> TARGET_CLASSES = Set.of(
        PREFIX + "RelicsOfRain$ClientModEvents",
        PREFIX + "RelicsOfRain",
        PREFIX + "api.IProcCoefficient",
        PREFIX + "api.ItemDamageSource",
        PREFIX + "api.effect.OnHitEffect",
        PREFIX + "api.effect.OnKillEffect",
        PREFIX + "client.model.ShroomModel",
        PREFIX + "client.trail.LightningTrail",
        PREFIX + "entity.projectile.LightningArc",
        PREFIX + "entity.MimicCoreEntity",
        PREFIX + "event.handler.OnHitEffectEventHandler$Listener",
        PREFIX + "event.handler.OnHitEffectEventHandler",
        PREFIX + "event.handler.OnKillEffectEventHandler$Listener",
        PREFIX + "event.handler.OnKillEffectEventHandler",
        PREFIX + "item.AbstractRORItem",
        PREFIX + "item.relic.BrokenMirrorItem$ServerEvents",
        PREFIX + "item.relic.BrokenMirrorItem",
        PREFIX + "item.relic.BustlingFungusItem$ClientEvents",
        PREFIX + "item.relic.BustlingFungusItem",
        PREFIX + "item.relic.CrowbarItem",
        PREFIX + "item.relic.EnergyDrinkItem",
        PREFIX + "item.relic.FrostRelicItem$ClientEvents",
        PREFIX + "item.relic.FrostRelicItem",
        PREFIX + "item.relic.IrradiantPearlItem",
        PREFIX + "item.relic.KatanaTrinketItem",
        PREFIX + "item.relic.MimicCoreItem",
        PREFIX + "item.relic.PlatinumHorseshoeItem",
        PREFIX + "item.relic.SoldierSyringeItem",
        PREFIX + "item.relic.UkuleleItem",
        PREFIX + "item.relic.UnlabeledSyringeItem$ClientEvents",
        PREFIX + "item.relic.UnlabeledSyringeItem",
        PREFIX + "item.relic.WaxQuailItem",
        PREFIX + "mixin.InputMixin",
        PREFIX + "mixin.ItemRendererMixin",
        PREFIX + "mixin.LivingEntityMixin",
        PREFIX + "mixin.LocalPlayerMixin",
        PREFIX + "mixin.MinecraftMixin",
        PREFIX + "mixin.PlayerMixin",
        PREFIX + "network.BustlingFungusUpdatePacket",
        PREFIX + "network.FrostRelicUpdatePacket",
        PREFIX + "registry.CodecRegistry",
        PREFIX + "registry.DamageTypeRegistry",
        PREFIX + "registry.DataComponentRegistry",
        PREFIX + "registry.EntityRegistry",
        PREFIX + "registry.ItemRegistry",
        PREFIX + "registry.KeyMappingRegistry",
        PREFIX + "registry.PacketRegistry",
        PREFIX + "registry.RarityRegistry",
        PREFIX + "util.DungeonFinder",
        PREFIX + "util.RenderData",
        PREFIX + "util.RenderUtils"
    );

    private static final Map<String, String> TYPE_MAP = Map.ofEntries(
        entry("client/models/items/CurioModel", "dev/gasharaujo/relicsofrainfix/legacy/client/LegacyCurioModel"),
        entry("init/CreativeTabRegistry", "it/hurts/sskirillss/relics/init/RelicsCreativeTabs"),
        entry("init/EffectRegistry", "it/hurts/sskirillss/relics/init/RelicsMobEffects"),
        entry("items/relics/base/IRelicItem", "dev/gasharaujo/relicsofrainfix/legacy/LegacyRelicItem"),
        entry("items/relics/base/IRenderableCurio", "dev/gasharaujo/relicsofrainfix/legacy/client/LegacyRenderableCurio"),
        entry("items/relics/base/data/RelicData", "dev/gasharaujo/relicsofrainfix/legacy/data/RelicData"),
        entry("items/relics/base/data/leveling/AbilitiesData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/AbilitiesData"),
        entry("items/relics/base/data/leveling/AbilityData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/AbilityData"),
        entry("items/relics/base/data/leveling/LevelingData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingData"),
        entry("items/relics/base/data/leveling/LevelingSourceData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingSourceData"),
        entry("items/relics/base/data/leveling/LevelingSourcesData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingSourcesData"),
        entry("items/relics/base/data/leveling/StatData", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/StatData"),
        entry("items/relics/base/data/leveling/misc/UpgradeOperation", "dev/gasharaujo/relicsofrainfix/legacy/data/leveling/misc/UpgradeOperation"),
        entry("items/relics/base/data/research/ResearchData", "dev/gasharaujo/relicsofrainfix/legacy/data/research/ResearchData"),
        entry("items/relics/base/data/style/BeamsData", "dev/gasharaujo/relicsofrainfix/legacy/data/style/BeamsData"),
        entry("items/relics/base/data/style/StyleData", "dev/gasharaujo/relicsofrainfix/legacy/data/style/StyleData"),
        entry("items/relics/base/data/style/TooltipData", "dev/gasharaujo/relicsofrainfix/legacy/data/style/TooltipData"),
        entry("network/packets/sync/S2CEntityTargetPacket", "it/hurts/sskirillss/relics/network/packets/sync/S2CSyncEntityTargetPacket")
    );

    private static Map.Entry<String, String> entry(String legacySuffix, String current) {
        return Map.entry("it/hurts/sskirillss/relics/" + legacySuffix, current);
    }

    @Override
    public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
        remapClass(input);
        return input;
    }

    @Override
    public TransformerVoteResult castVote(ITransformerVotingContext context) {
        return TransformerVoteResult.YES;
    }

    @Override
    public Set<Target<ClassNode>> targets() {
        return TARGET_CLASSES.stream()
            .map(Target::targetClass)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    public TargetType<ClassNode> getTargetType() {
        return TargetType.CLASS;
    }

    private static void remapClass(ClassNode classNode) {
        classNode.superName = mapInternalName(classNode.superName);
        classNode.interfaces.replaceAll(LegacyRelicsApiTransformer::mapInternalName);
        classNode.signature = mapSignature(classNode.signature);
        classNode.outerClass = mapInternalName(classNode.outerClass);
        classNode.outerMethodDesc = mapDescriptor(classNode.outerMethodDesc);
        classNode.nestHostClass = mapInternalName(classNode.nestHostClass);
        if (classNode.nestMembers != null) {
            classNode.nestMembers.replaceAll(LegacyRelicsApiTransformer::mapInternalName);
        }
        if (classNode.permittedSubclasses != null) {
            classNode.permittedSubclasses.replaceAll(LegacyRelicsApiTransformer::mapInternalName);
        }
        if (classNode.innerClasses != null) {
            for (var inner : classNode.innerClasses) {
                inner.name = mapInternalName(inner.name);
                inner.outerName = mapInternalName(inner.outerName);
            }
        }
        if (classNode.recordComponents != null) {
            for (var component : classNode.recordComponents) {
                component.descriptor = mapDescriptor(component.descriptor);
                component.signature = mapSignature(component.signature);
            }
        }

        for (var field : classNode.fields) {
            field.desc = mapDescriptor(field.desc);
            field.signature = mapSignature(field.signature);
            field.value = mapConstant(field.value);
        }

        for (var method : classNode.methods) {
            method.desc = mapDescriptor(method.desc);
            method.signature = mapSignature(method.signature);
            if (method.exceptions != null) {
                method.exceptions.replaceAll(LegacyRelicsApiTransformer::mapInternalName);
            }

            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof TypeInsnNode node) {
                    if (node.getOpcode() == Opcodes.INSTANCEOF && node.desc.equals(LEGACY_MAGIC_MIRROR)) {
                        method.instructions.set(node, new MethodInsnNode(
                            Opcodes.INVOKESTATIC, LEGACY_RUNTIME, "isMagicMirror",
                            "(Ljava/lang/Object;)Z", false
                        ));
                    } else {
                        node.desc = node.desc.startsWith("[") ? mapDescriptor(node.desc) : mapInternalName(node.desc);
                    }
                } else if (instruction instanceof FieldInsnNode node) {
                    node.owner = mapInternalName(node.owner);
                    node.desc = mapDescriptor(node.desc);
                } else if (instruction instanceof MethodInsnNode node) {
                    if (node.getOpcode() == Opcodes.INVOKESPECIAL
                        && node.owner.equals(CURRENT_RELIC_ITEM)
                        && node.name.equals("onEntityItemUpdate")
                        && node.desc.equals("(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;)Z")) {
                        node.setOpcode(Opcodes.INVOKESTATIC);
                        node.owner = LEGACY_RUNTIME;
                        node.name = "onEntityItemUpdate";
                        node.desc = "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/entity/item/ItemEntity;)Z";
                        node.itf = false;
                    } else {
                        node.owner = mapInternalName(node.owner);
                        node.desc = mapDescriptor(node.desc);
                    }
                } else if (instruction instanceof InvokeDynamicInsnNode node) {
                    node.desc = mapDescriptor(node.desc);
                    node.bsm = mapHandle(node.bsm);
                    for (int i = 0; i < node.bsmArgs.length; i++) {
                        node.bsmArgs[i] = mapConstant(node.bsmArgs[i]);
                    }
                } else if (instruction instanceof LdcInsnNode node) {
                    node.cst = mapConstant(node.cst);
                } else if (instruction instanceof MultiANewArrayInsnNode node) {
                    node.desc = mapDescriptor(node.desc);
                } else if (instruction instanceof FrameNode node) {
                    remapFrameEntries(node.local);
                    remapFrameEntries(node.stack);
                }
            }

            if (method.tryCatchBlocks != null) {
                for (var block : method.tryCatchBlocks) {
                    block.type = mapInternalName(block.type);
                }
            }
            if (method.localVariables != null) {
                for (var local : method.localVariables) {
                    local.desc = mapDescriptor(local.desc);
                    local.signature = mapSignature(local.signature);
                }
            }
        }
    }

    private static void remapFrameEntries(List<Object> entries) {
        if (entries == null) return;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) instanceof String name) {
                entries.set(i, mapInternalName(name));
            }
        }
    }

    private static Object mapConstant(Object value) {
        if (value instanceof Type type) return mapType(type);
        if (value instanceof Handle handle) return mapHandle(handle);
        if (value instanceof ConstantDynamic dynamic) {
            Object[] arguments = new Object[dynamic.getBootstrapMethodArgumentCount()];
            for (int i = 0; i < arguments.length; i++) {
                arguments[i] = mapConstant(dynamic.getBootstrapMethodArgument(i));
            }
            return new ConstantDynamic(
                dynamic.getName(), mapDescriptor(dynamic.getDescriptor()),
                mapHandle(dynamic.getBootstrapMethod()), arguments
            );
        }
        return value;
    }

    private static Handle mapHandle(Handle handle) {
        return new Handle(
            handle.getTag(), mapInternalName(handle.getOwner()), handle.getName(),
            mapDescriptor(handle.getDesc()), handle.isInterface()
        );
    }

    private static String mapDescriptor(String descriptor) {
        return descriptor == null ? null : mapType(Type.getType(descriptor)).getDescriptor();
    }

    private static Type mapType(Type type) {
        return switch (type.getSort()) {
            case Type.OBJECT -> Type.getObjectType(mapInternalName(type.getInternalName()));
            case Type.ARRAY -> Type.getType("[".repeat(type.getDimensions()) + mapType(type.getElementType()).getDescriptor());
            case Type.METHOD -> Type.getMethodType(
                mapType(type.getReturnType()),
                Arrays.stream(type.getArgumentTypes()).map(LegacyRelicsApiTransformer::mapType).toArray(Type[]::new)
            );
            default -> type;
        };
    }

    private static String mapSignature(String signature) {
        if (signature == null) return null;
        String mapped = signature;
        for (var entry : TYPE_MAP.entrySet()) {
            mapped = mapped.replace(entry.getKey(), entry.getValue());
        }
        return mapped;
    }

    private static String mapInternalName(String internalName) {
        if (internalName == null) return null;
        for (var entry : TYPE_MAP.entrySet()) {
            String legacy = entry.getKey();
            if (legacy.equals(internalName)) return entry.getValue();
            if (internalName.startsWith(legacy + "$")) {
                return entry.getValue() + internalName.substring(legacy.length());
            }
        }
        return internalName;
    }
}
