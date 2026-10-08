package dev.gasharaujo.relicsofrainfix.legacy;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import dev.gasharaujo.relicsofrainfix.legacy.data.RelicData;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicSlotModifier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Runtime surface of the Relics 0.10 IRelicItem API used by Relics of Rain. */
public interface LegacyRelicItem extends IRelicItem, ICurioItem {
    RelicData constructDefaultRelicData();

    default RelicData constructLegacyRelicData() {
        return constructDefaultRelicData();
    }

    @Override
    default RelicTemplate constructDefaultRelicTemplate() {
        return constructLegacyRelicData().toTemplate();
    }

    default RelicAttributeModifier getRelicAttributeModifiers(ItemStack stack) {
        return RelicAttributeModifier.builder().build();
    }

    default RelicSlotModifier getSlotModifiers(ItemStack stack) {
        return RelicSlotModifier.builder().build();
    }

    @Override
    default Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
        SlotContext slotContext, ResourceLocation id, ItemStack stack
    ) {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = LinkedHashMultimap.create();
        RelicAttributeModifier attributes = getRelicAttributeModifiers(stack);
        if (attributes != null) {
            attributes.getAttributes().forEach(attribute -> modifiers.put(
                attribute.getAttribute(),
                new AttributeModifier(
                    ResourceLocation.fromNamespaceAndPath(
                        "relicsofrain_new_relics_fix",
                        BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + "_"
                            + BuiltInRegistries.ATTRIBUTE.getKey(attribute.getAttribute().value()).getPath() + "_"
                            + slotContext.identifier() + "_" + slotContext.index()
                    ),
                    attribute.getMultiplier(), attribute.getOperation()
                )
            ));
        }
        RelicSlotModifier slots = getSlotModifiers(stack);
        if (slots != null) {
            slots.getModifiers().forEach((slot, count) ->
                CuriosApi.addSlotModifier(modifiers, slot, id, count, AttributeModifier.Operation.ADD_VALUE)
            );
        }
        return modifiers;
    }

    default it.hurts.sskirillss.relics.api.relics.data.RelicData current(ItemStack stack) {
        return getRelicData(null, stack);
    }

    default double getStatValue(ItemStack stack, String ability, String stat) {
        return current(stack).getAbilitiesData().getAbilityData(ability).getStatData(stat).getValue();
    }

    default void spreadRelicExperience(LivingEntity entity, ItemStack stack, int amount) {
        getRelicData(entity, stack).getLevelingData().addExperience(amount);
    }
}
