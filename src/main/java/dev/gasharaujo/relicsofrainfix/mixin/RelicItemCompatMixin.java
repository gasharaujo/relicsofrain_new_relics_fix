package dev.gasharaujo.relicsofrainfix.mixin;

import dev.gasharaujo.relicsofrainfix.legacy.LegacyRelicItem;
import org.spongepowered.asm.mixin.Mixin;

/** Adds the legacy surface only to Relics of Rain's own item hierarchy. */
@Mixin(targets = "meow.binary.relicsofrain.item.AbstractRORItem", remap = false)
public abstract class RelicItemCompatMixin implements LegacyRelicItem {
}
