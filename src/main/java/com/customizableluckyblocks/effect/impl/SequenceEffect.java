package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

public record SequenceEffect(List<LuckyEffect> effects) implements LuckyEffect {
	public static final MapCodec<SequenceEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyEffect.CODEC.listOf().fieldOf("effects").forGetter(SequenceEffect::effects)
	).apply(instance, SequenceEffect::new));

	public SequenceEffect {
		effects = List.copyOf(effects);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SEQUENCE;
	}

	@Override
	public void execute(LuckyContext context) {
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted sequence effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}
		LuckyContext next = context.withIncrementedDepth();
		for (LuckyEffect effect : effects) {
			effect.execute(next);
		}
	}
}
