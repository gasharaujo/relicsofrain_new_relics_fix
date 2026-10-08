package dev.gasharaujo.relicsofrainfix.legacy.data.leveling;

import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.misc.UpgradeOperation;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.misc.GemColor;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.misc.GemShape;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class LevelingSourceData {
    private final String id;
    private final String ability;
    private final int initialValue;

    private LevelingSourceData(String id, String ability, int initialValue) {
        this.id = id;
        this.ability = ability;
        this.initialValue = initialValue;
    }

    public static LevelingSourceDataBuilder genericBuilder(String id) {
        return new LevelingSourceDataBuilder(id, null);
    }

    public static LevelingSourceDataBuilder abilityBuilder(String ability) {
        return new LevelingSourceDataBuilder(ability, ability);
    }

    public static LevelingSourceDataBuilder abilityBuilder(String id, String ability) {
        return new LevelingSourceDataBuilder(id, ability);
    }

    public String getId() {
        return id;
    }

    public String getAbility() {
        return ability;
    }

    public int getInitialValue() {
        return initialValue;
    }

    public ExperienceSourceTemplate toTemplate() {
        return ExperienceSourceTemplate.builder(id).build();
    }

    public static final class LevelingSourceDataBuilder {
        private final String id;
        private final String ability;
        private int initialValue;

        private LevelingSourceDataBuilder(String id, String ability) {
            this.id = id;
            this.ability = ability;
        }

        public LevelingSourceDataBuilder initialValue(int value) { this.initialValue = value; return this; }
        public LevelingSourceDataBuilder upgradeModifier(UpgradeOperation operation, int value) { return this; }
        public LevelingSourceDataBuilder maxLevel(int value) { return this; }
        public LevelingSourceDataBuilder cost(int value) { return this; }
        public LevelingSourceDataBuilder requiredLevel(int value) { return this; }
        public LevelingSourceDataBuilder requiredAbility(String value) { return this; }
        public LevelingSourceDataBuilder manualIcon(Function<ItemStack, ResourceLocation> value) { return this; }
        public LevelingSourceDataBuilder genericIcon(String value) { return this; }
        public LevelingSourceDataBuilder abilityIcon(String value) { return this; }
        public LevelingSourceDataBuilder gem(GemShape shape, GemColor color) { return this; }
        public LevelingSourceDataBuilder translationPath(Function<ItemStack, String> value) { return this; }
        public LevelingSourceDataBuilder shape(GemShape value) { return this; }
        public LevelingSourceDataBuilder color(GemColor value) { return this; }

        public LevelingSourceData build() {
            return new LevelingSourceData(id, ability, initialValue);
        }
    }
}
