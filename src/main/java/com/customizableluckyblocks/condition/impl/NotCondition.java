package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Negates the wrapped condition.
 */
public record NotCondition(LuckyCondition condition) implements LuckyCondition {
	public static final MapCodec<NotCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyCondition.CODEC.fieldOf("condition").forGetter(NotCondition::condition)
	).apply(instance, NotCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.NOT;
	}

	@Override
	public boolean test(LuckyContext context) {
		return !condition.test(context);
	}
}
