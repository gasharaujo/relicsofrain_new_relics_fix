package dev.gasharaujo.relicsofrainfix.legacy.data.research;

import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ResearchData {
    private final Map<Integer, Star> stars;
    private final List<Link> links;

    private ResearchData(Map<Integer, Star> stars, List<Link> links) {
        this.stars = Map.copyOf(stars);
        this.links = List.copyOf(links);
    }

    public static ResearchDataBuilder builder() {
        return new ResearchDataBuilder();
    }

    public ResearchTemplate toTemplate() {
        var builder = ResearchTemplate.builder();
        for (Star star : stars.values()) builder.star(star.index(), star.x(), star.y());
        for (Link link : links) builder.link(link.from(), link.to());
        return builder.build();
    }

    private record Star(int index, int x, int y) {
    }

    private record Link(int from, int to) {
    }

    public static final class ResearchDataBuilder {
        private final Map<Integer, Star> stars = new LinkedHashMap<>();
        private final List<Link> links = new ArrayList<>();

        public ResearchDataBuilder star(int index, int x, int y) {
            stars.put(index, new Star(index, x, y));
            return this;
        }

        public ResearchDataBuilder link(int from, int to) {
            links.add(new Link(from, to));
            return this;
        }

        public ResearchData build() {
            return new ResearchData(stars, links);
        }
    }
}
