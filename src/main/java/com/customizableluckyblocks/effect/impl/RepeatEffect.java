package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.DelayedEffectScheduler;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;

/**
 * Executes a nested effect {@code count} times, optionally spaced apart by {@code interval_ticks}.
 */
public record RepeatEffect(
		IntProvider count,
		IntProvider intervalTicks,
		LuckyEffect effect
) implements LuckyEffect {
	private static final int MAX_REPEATS = 64;
	private static final int MAX_INTERVAL_TICKS = 1200;

	public static final MapCodec<RepeatEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			IntProviders.POSITIVE_CODEC.fieldOf("count").forGetter(RepeatEffect::count),
			IntProviders.NON_NEGATIVE_CODEC.optionalFieldOf("interval_ticks", ConstantInt.of(0)).forGetter(RepeatEffect::intervalTicks),
			LuckyEffect.CODEC.fieldOf("effect").forGetter(RepeatEffect::effect)
	).apply(instance, RepeatEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.REPEAT;
	}

	@Override
	public void execute(LuckyContext context) {
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted repeat effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}

		int iterations = Math.clamp(count.sample(context.random()), 1, MAX_REPEATS);
		int step = Math.clamp(intervalTicks.sample(context.random()), 0, MAX_INTERVAL_TICKS);
		LuckyContext next = context.withIncrementedDepth();

		if (step == 0) {
			for (int i = 0; i < iterations; i++) {
				effect.execute(next);
			}
			return;
		}

		for (int i = 0; i < iterations; i++) {
			int delay = i * step;
			if (delay == 0) {
				effect.execute(next);
			} else {
				DelayedEffectScheduler.schedule(delay, effect, next);
			}
		}
	}
}
