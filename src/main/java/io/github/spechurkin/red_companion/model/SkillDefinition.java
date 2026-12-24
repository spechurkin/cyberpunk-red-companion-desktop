package io.github.spechurkin.red_companion.model;

public record SkillDefinition(
        String id,
        String name,
        String group,
        String stat,
        int multiplier,
        boolean basic
) {
}
