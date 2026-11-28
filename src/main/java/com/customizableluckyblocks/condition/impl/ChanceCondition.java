package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Random probability check optionally scaled linearly by {@code context.luck()}.
 */
public record ChanceCondition(double chance, double luckScale) implements LuckyCondition {
	public static final MapCodec<ChanceCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.doubleRange(0.0, 1.0).fieldOf("chance").forGetter(ChanceCondition::chance),
			Codec.doubleRange(-0.05, 0.05).optionalFieldOf("luck_scale", 0.0).forGetter(ChanceCondition::luckScale)
	).apply(instance, ChanceCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.CHANCE;
	}

	@Override
	public boolean test(LuckyContext context) {
		double effective = Math.clamp(chance + context.luck() * luckScale, 0.0, 1.0);
		if (effective <= 0.0) {
			return false;
		}
		if (effective >= 1.0) {
			return true;
		}
		return context.random().nextDouble() < effective;
	}
}
