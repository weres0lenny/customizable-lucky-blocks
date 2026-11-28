package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * Passes when {@code context.luck()} falls within optional inclusive {@code min}/{@code max} bounds.
 */
public record LuckRangeCondition(Optional<Integer> min, Optional<Integer> max) implements LuckyCondition {
	public static final MapCodec<LuckRangeCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.INT.optionalFieldOf("min").forGetter(LuckRangeCondition::min),
			Codec.INT.optionalFieldOf("max").forGetter(LuckRangeCondition::max)
	).apply(instance, LuckRangeCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.LUCK_RANGE;
	}

	@Override
	public boolean test(LuckyContext context) {
		int luck = context.luck();
		if (min.isPresent() && luck < min.get()) {
			return false;
		}
		return max.isEmpty() || luck <= max.get();
	}
}
