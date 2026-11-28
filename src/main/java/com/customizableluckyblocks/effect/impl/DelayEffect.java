package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.DelayedEffectScheduler;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;

public record DelayEffect(
		IntProvider ticks,
		LuckyEffect effect
) implements LuckyEffect {
	public static final MapCodec<DelayEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			IntProviders.NON_NEGATIVE_CODEC.fieldOf("ticks").forGetter(DelayEffect::ticks),
			LuckyEffect.CODEC.fieldOf("effect").forGetter(DelayEffect::effect)
	).apply(instance, DelayEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.DELAY;
	}

	@Override
	public void execute(LuckyContext context) {
		int delayTicks = ticks.sample(context.random());
		DelayedEffectScheduler.schedule(delayTicks, effect, context.withIncrementedDepth());
	}
}
