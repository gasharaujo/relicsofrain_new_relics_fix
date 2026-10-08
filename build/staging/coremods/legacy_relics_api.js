var ASMAPI = Java.type('net.neoforged.coremod.api.ASMAPI');
var AbstractInsnNode = Java.type('org.objectweb.asm.tree.AbstractInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var Handle = Java.type('org.objectweb.asm.Handle');
var Type = Java.type('org.objectweb.asm.Type');

var relicsPrefix = 'it/hurts/sskirillss/relics/';
var legacyMagicMirror = relicsPrefix + 'items/relics/MagicMirrorItem';
var currentRelicItem = relicsPrefix + 'items/relics/base/RelicItem';
var legacyRuntime = 'dev/gasharaujo/relicsofrainfix/legacy/LegacyRuntime';
var typeMap = {
    'client/models/items/CurioModel': 'dev/gasharaujo/relicsofrainfix/legacy/client/LegacyCurioModel',
    'init/CreativeTabRegistry': 'it/hurts/sskirillss/relics/init/RelicsCreativeTabs',
    'init/EffectRegistry': 'it/hurts/sskirillss/relics/init/RelicsMobEffects',
    'items/relics/base/IRelicItem': 'dev/gasharaujo/relicsofrainfix/legacy/LegacyRelicItem',
    'items/relics/base/IRenderableCurio': 'dev/gasharaujo/relicsofrainfix/legacy/client/LegacyRenderableCurio',
    'items/relics/base/data/RelicData': 'dev/gasharaujo/relicsofrainfix/legacy/data/RelicData',
    'items/relics/base/data/leveling/AbilitiesData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/AbilitiesData',
    'items/relics/base/data/leveling/AbilityData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/AbilityData',
    'items/relics/base/data/leveling/LevelingData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingData',
    'items/relics/base/data/leveling/LevelingSourceData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingSourceData',
    'items/relics/base/data/leveling/LevelingSourcesData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/LevelingSourcesData',
    'items/relics/base/data/leveling/StatData': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/StatData',
    'items/relics/base/data/leveling/misc/UpgradeOperation': 'dev/gasharaujo/relicsofrainfix/legacy/data/leveling/misc/UpgradeOperation',
    'items/relics/base/data/research/ResearchData': 'dev/gasharaujo/relicsofrainfix/legacy/data/research/ResearchData',
    'items/relics/base/data/style/BeamsData': 'dev/gasharaujo/relicsofrainfix/legacy/data/style/BeamsData',
    'items/relics/base/data/style/StyleData': 'dev/gasharaujo/relicsofrainfix/legacy/data/style/StyleData',
    'items/relics/base/data/style/TooltipData': 'dev/gasharaujo/relicsofrainfix/legacy/data/style/TooltipData',
    'network/packets/sync/S2CEntityTargetPacket': 'it/hurts/sskirillss/relics/network/packets/sync/S2CSyncEntityTargetPacket'
};

function mapText(value) {
    if (value === null || value === undefined) return value;
    var mapped = String(value);
    var suffixes = Object.keys(typeMap);
    for (var i = 0; i < suffixes.length; i++) {
        var oldName = relicsPrefix + suffixes[i];
        mapped = mapped.split(oldName).join(typeMap[suffixes[i]]);
    }
    return mapped;
}

function mapHandle(handle) {
    return new Handle(
        handle.getTag(),
        mapText(handle.getOwner()),
        handle.getName(),
        mapText(handle.getDesc()),
        handle.isInterface()
    );
}

function mapConstant(value) {
    if (value instanceof Type) return Type.getType(mapText(value.getDescriptor()));
    if (value instanceof Handle) return mapHandle(value);
    return value;
}

function mapStringList(list) {
    if (list === null || list === undefined) return;
    for (var i = 0; i < list.size(); i++) {
        list.set(i, mapText(list.get(i)));
    }
}

function mapFrameList(list) {
    if (list === null || list === undefined) return;
    for (var i = 0; i < list.size(); i++) {
        var value = list.get(i);
        if (typeof value === 'string' || (value !== null && typeof value.charAt === 'function')) {
            list.set(i, mapText(value));
        }
    }
}

function remapClass(classNode) {
    var replacements = 0;

    function mapped(value) {
        var result = mapText(value);
        if (value !== null && value !== undefined && String(value) !== String(result)) replacements++;
        return result;
    }

    classNode.superName = mapped(classNode.superName);
    mapStringList(classNode.interfaces);
    classNode.signature = mapped(classNode.signature);
    classNode.outerClass = mapped(classNode.outerClass);
    classNode.outerMethodDesc = mapped(classNode.outerMethodDesc);
    classNode.nestHostClass = mapped(classNode.nestHostClass);
    mapStringList(classNode.nestMembers);
    mapStringList(classNode.permittedSubclasses);

    if (classNode.innerClasses !== null) {
        for (var innerIndex = 0; innerIndex < classNode.innerClasses.size(); innerIndex++) {
            var inner = classNode.innerClasses.get(innerIndex);
            inner.name = mapped(inner.name);
            inner.outerName = mapped(inner.outerName);
        }
    }

    if (classNode.recordComponents !== null) {
        for (var recordIndex = 0; recordIndex < classNode.recordComponents.size(); recordIndex++) {
            var component = classNode.recordComponents.get(recordIndex);
            component.descriptor = mapped(component.descriptor);
            component.signature = mapped(component.signature);
        }
    }

    for (var fieldIndex = 0; fieldIndex < classNode.fields.size(); fieldIndex++) {
        var field = classNode.fields.get(fieldIndex);
        field.desc = mapped(field.desc);
        field.signature = mapped(field.signature);
        field.value = mapConstant(field.value);
    }

    for (var methodIndex = 0; methodIndex < classNode.methods.size(); methodIndex++) {
        var method = classNode.methods.get(methodIndex);
        method.desc = mapped(method.desc);
        method.signature = mapped(method.signature);
        mapStringList(method.exceptions);

        var instructions = method.instructions;
        for (var instructionIndex = 0; instructionIndex < instructions.size(); instructionIndex++) {
            var instruction = instructions.get(instructionIndex);
            switch (instruction.getType()) {
                case AbstractInsnNode.TYPE_INSN:
                    if (instruction.getOpcode() === Opcodes.INSTANCEOF
                        && String(instruction.desc) === legacyMagicMirror) {
                        instructions.set(instruction, new MethodInsnNode(
                            Opcodes.INVOKESTATIC, legacyRuntime, 'isMagicMirror',
                            '(Ljava/lang/Object;)Z', false
                        ));
                        replacements++;
                    } else {
                        instruction.desc = mapped(instruction.desc);
                    }
                    break;
                case AbstractInsnNode.FIELD_INSN:
                    instruction.owner = mapped(instruction.owner);
                    instruction.desc = mapped(instruction.desc);
                    break;
                case AbstractInsnNode.METHOD_INSN:
                    if (instruction.getOpcode() === Opcodes.INVOKESPECIAL
                        && String(instruction.owner) === currentRelicItem
                        && String(instruction.name) === 'onEntityItemUpdate'
                        && String(instruction.desc) === '(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;)Z') {
                        instruction.setOpcode(Opcodes.INVOKESTATIC);
                        instruction.owner = legacyRuntime;
                        instruction.name = 'onEntityItemUpdate';
                        instruction.desc = '(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;'
                            + 'Lnet/minecraft/world/entity/item/ItemEntity;)Z';
                        instruction.itf = false;
                        replacements++;
                    } else {
                        instruction.owner = mapped(instruction.owner);
                        instruction.desc = mapped(instruction.desc);
                    }
                    break;
                case AbstractInsnNode.INVOKE_DYNAMIC_INSN:
                    instruction.desc = mapped(instruction.desc);
                    instruction.bsm = mapHandle(instruction.bsm);
                    for (var argumentIndex = 0; argumentIndex < instruction.bsmArgs.length; argumentIndex++) {
                        instruction.bsmArgs[argumentIndex] = mapConstant(instruction.bsmArgs[argumentIndex]);
                    }
                    break;
                case AbstractInsnNode.LDC_INSN:
                    instruction.cst = mapConstant(instruction.cst);
                    break;
                case AbstractInsnNode.MULTIANEWARRAY_INSN:
                    instruction.desc = mapped(instruction.desc);
                    break;
                case AbstractInsnNode.FRAME:
                    mapFrameList(instruction.local);
                    mapFrameList(instruction.stack);
                    break;
            }
        }

        if (method.tryCatchBlocks !== null) {
            for (var catchIndex = 0; catchIndex < method.tryCatchBlocks.size(); catchIndex++) {
                var catchBlock = method.tryCatchBlocks.get(catchIndex);
                catchBlock.type = mapped(catchBlock.type);
            }
        }
        if (method.localVariables !== null) {
            for (var localIndex = 0; localIndex < method.localVariables.size(); localIndex++) {
                var local = method.localVariables.get(localIndex);
                local.desc = mapped(local.desc);
                local.signature = mapped(local.signature);
            }
        }
    }

    ASMAPI.log('INFO', 'Remapped {} legacy Relics references in {}', replacements, classNode.name);
    return classNode;
}

function initializeCoreMod() {
    return {
        'legacy_relics_api': {
            'target': {
                'type': 'CLASS',
                'names': function(listOfClasses) {
                    return [
                        'meow.binary.relicsofrain.RelicsOfRain$ClientModEvents',
                        'meow.binary.relicsofrain.RelicsOfRain',
                        'meow.binary.relicsofrain.api.IProcCoefficient',
                        'meow.binary.relicsofrain.api.ItemDamageSource',
                        'meow.binary.relicsofrain.api.effect.OnHitEffect',
                        'meow.binary.relicsofrain.api.effect.OnKillEffect',
                        'meow.binary.relicsofrain.client.model.ShroomModel',
                        'meow.binary.relicsofrain.client.trail.LightningTrail',
                        'meow.binary.relicsofrain.entity.projectile.LightningArc',
                        'meow.binary.relicsofrain.entity.MimicCoreEntity',
                        'meow.binary.relicsofrain.event.handler.OnHitEffectEventHandler$Listener',
                        'meow.binary.relicsofrain.event.handler.OnHitEffectEventHandler',
                        'meow.binary.relicsofrain.event.handler.OnKillEffectEventHandler$Listener',
                        'meow.binary.relicsofrain.event.handler.OnKillEffectEventHandler',
                        'meow.binary.relicsofrain.item.AbstractRORItem',
                        'meow.binary.relicsofrain.item.relic.BrokenMirrorItem$ServerEvents',
                        'meow.binary.relicsofrain.item.relic.BrokenMirrorItem',
                        'meow.binary.relicsofrain.item.relic.BustlingFungusItem$ClientEvents',
                        'meow.binary.relicsofrain.item.relic.BustlingFungusItem',
                        'meow.binary.relicsofrain.item.relic.CrowbarItem',
                        'meow.binary.relicsofrain.item.relic.EnergyDrinkItem',
                        'meow.binary.relicsofrain.item.relic.FrostRelicItem$ClientEvents',
                        'meow.binary.relicsofrain.item.relic.FrostRelicItem',
                        'meow.binary.relicsofrain.item.relic.IrradiantPearlItem',
                        'meow.binary.relicsofrain.item.relic.KatanaTrinketItem',
                        'meow.binary.relicsofrain.item.relic.MimicCoreItem',
                        'meow.binary.relicsofrain.item.relic.PlatinumHorseshoeItem',
                        'meow.binary.relicsofrain.item.relic.SoldierSyringeItem',
                        'meow.binary.relicsofrain.item.relic.UkuleleItem',
                        'meow.binary.relicsofrain.item.relic.UnlabeledSyringeItem$ClientEvents',
                        'meow.binary.relicsofrain.item.relic.UnlabeledSyringeItem',
                        'meow.binary.relicsofrain.item.relic.WaxQuailItem',
                        'meow.binary.relicsofrain.mixin.InputMixin',
                        'meow.binary.relicsofrain.mixin.ItemRendererMixin',
                        'meow.binary.relicsofrain.mixin.LivingEntityMixin',
                        'meow.binary.relicsofrain.mixin.LocalPlayerMixin',
                        'meow.binary.relicsofrain.mixin.MinecraftMixin',
                        'meow.binary.relicsofrain.mixin.PlayerMixin',
                        'meow.binary.relicsofrain.network.BustlingFungusUpdatePacket',
                        'meow.binary.relicsofrain.network.FrostRelicUpdatePacket',
                        'meow.binary.relicsofrain.registry.CodecRegistry',
                        'meow.binary.relicsofrain.registry.DamageTypeRegistry',
                        'meow.binary.relicsofrain.registry.DataComponentRegistry',
                        'meow.binary.relicsofrain.registry.EntityRegistry',
                        'meow.binary.relicsofrain.registry.ItemRegistry',
                        'meow.binary.relicsofrain.registry.KeyMappingRegistry',
                        'meow.binary.relicsofrain.registry.PacketRegistry',
                        'meow.binary.relicsofrain.registry.RarityRegistry',
                        'meow.binary.relicsofrain.util.DungeonFinder',
                        'meow.binary.relicsofrain.util.RenderData',
                        'meow.binary.relicsofrain.util.RenderUtils'
                    ];
                }
            },
            'transformer': remapClass
        }
    };
}
