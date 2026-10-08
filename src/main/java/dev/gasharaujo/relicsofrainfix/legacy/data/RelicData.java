package dev.gasharaujo.relicsofrainfix.legacy.data;

import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.AbilitiesData;
import dev.gasharaujo.relicsofrainfix.legacy.data.leveling.LevelingData;
import dev.gasharaujo.relicsofrainfix.legacy.data.style.StyleData;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;

/** Immutable facade for the Relics 0.10 definition object. */
public final class RelicData {
    private final AbilitiesData abilities;
    private final LevelingData leveling;
    private final StyleData style;

    private RelicData(AbilitiesData abilities, LevelingData leveling, StyleData style) {
        this.abilities = abilities;
        this.leveling = leveling;
        this.style = style;
    }

    public static RelicDataBuilder builder() {
        return new RelicDataBuilder();
    }

    public AbilitiesData getAbilities() {
        return abilities;
    }

    public LevelingData getLeveling() {
        return leveling;
    }

    public StyleData getStyle() {
        return style;
    }

    public RelicTemplate toTemplate() {
        var builder = RelicTemplate.builder();
        if (abilities != null) {
            builder.abilities(abilities.toTemplate(leveling == null ? null : leveling.getSources()));
        }
        if (leveling != null) builder.leveling(leveling.toTemplate());
        return builder.build();
    }

    public static final class RelicDataBuilder {
        private AbilitiesData abilities;
        private LevelingData leveling;
        private StyleData style;

        public RelicDataBuilder abilities(AbilitiesData value) {
            this.abilities = value;
            return this;
        }

        public RelicDataBuilder leveling(LevelingData value) {
            this.leveling = value;
            return this;
        }

        public RelicDataBuilder style(StyleData value) {
            this.style = value;
            return this;
        }

        public RelicData build() {
            return new RelicData(abilities, leveling, style);
        }
    }
}
