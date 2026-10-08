package dev.gasharaujo.relicsofrainfix.legacy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Small runtime replacements for members removed from Relics 0.12. */
public final class LegacyRuntime {
    private LegacyRuntime() {
    }

    public static boolean onEntityItemUpdate(Item item, ItemStack stack, ItemEntity entity) {
        return false;
    }

    public static boolean isMagicMirror(Object value) {
        if (!(value instanceof Item item)) return false;
        var id = BuiltInRegistries.ITEM.getKey(item);
        return id != null && id.getNamespace().equals("relics") && id.getPath().equals("magic_mirror");
    }
}
