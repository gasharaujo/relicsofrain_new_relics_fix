package dev.gasharaujo.relicsofrainfix.legacy.data.leveling;

import dev.gasharaujo.relicsofrainfix.legacy.data.research.ResearchData;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AbilityData {
    private final String id;
    private final Map<String, StatData> stats;
    private final int maxLevel;
    private final ResearchData research;

    private AbilityData(String id, Map<String, StatData> stats, int maxLevel, ResearchData research) {
        this.id = id;
        this.stats = Collections.unmodifiableMap(new LinkedHashMap<>(stats));
        this.maxLevel = maxLevel;
        this.research = research;
    }

    public static AbilityDataBuilder builder(String id) {
        return new AbilityDataBuilder(id);
    }

    public String getId() {
        return id;
    }

    public Map<String, StatData> getStats() {
        return stats;
    }

    public AbilityTemplate toTemplate(List<LevelingSourceData> sources) {
        var builder = AbilityTemplate.builder(id)
            .initialMaxLevel(Math.max(0, maxLevel))
            .requiredPoints(1)
            .passive();
        for (StatData stat : stats.values()) builder.stat(stat.toTemplate(maxLevel));
        if (research != null) builder.research(research.toTemplate());
        if (!sources.isEmpty()) {
            var sourceBuilder = ExperienceSourcesTemplate.builder();
            for (LevelingSourceData source : sources) sourceBuilder.source(source.toTemplate());
            builder.experienceSources(sourceBuilder.build());
        }
        return builder.build();
    }

    public static final class AbilityDataBuilder {
        private final String id;
        private final Map<String, StatData> stats = new LinkedHashMap<>();
        private int maxLevel = 10;
        private ResearchData research;

        private AbilityDataBuilder(String id) {
            this.id = id;
        }

        public AbilityDataBuilder stat(StatData stat) {
            if (stat != null) stats.put(stat.getId(), stat);
            return this;
        }

        public AbilityDataBuilder maxLevel(int value) {
            this.maxLevel = value;
            return this;
        }

        public AbilityDataBuilder research(ResearchData value) {
            this.research = value;
            return this;
        }

        public AbilityData build() {
            return new AbilityData(id, stats, maxLevel, research);
        }
    }
}
