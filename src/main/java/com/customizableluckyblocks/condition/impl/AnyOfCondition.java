package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/**
 * Matches if at least one nested condition passes.
 */
public record AnyOfCondition(List<LuckyCondition> conditions) implements LuckyCondition {
	public static final MapCodec<AnyOfCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyCondition.CODEC.listOf().fieldOf("conditions").forGetter(AnyOfCondition::conditions)
	).apply(instance, AnyOfCondition::new));

	public AnyOfCondition {
		conditions = List.copyOf(conditions);
	}

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.ANY_OF;
	}

	@Override
	public boolean test(LuckyContext context) {
		for (LuckyCondition condition : conditions) {
			if (condition.test(context)) {
				return true;
			}
		}
		return false;
	}
}
