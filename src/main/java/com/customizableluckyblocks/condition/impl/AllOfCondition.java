package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/**
 * Matches only if every nested condition passes.
 */
public record AllOfCondition(List<LuckyCondition> conditions) implements LuckyCondition {
	public static final MapCodec<AllOfCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyCondition.CODEC.listOf().fieldOf("conditions").forGetter(AllOfCondition::conditions)
	).apply(instance, AllOfCondition::new));

	public AllOfCondition {
		conditions = List.copyOf(conditions);
	}

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.ALL_OF;
	}

	@Override
	public boolean test(LuckyContext context) {
		for (LuckyCondition condition : conditions) {
			if (!condition.test(context)) {
				return false;
			}
		}
		return true;
	}
}
