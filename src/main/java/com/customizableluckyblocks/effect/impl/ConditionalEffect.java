package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * Branches between {@code then} and optional {@code else} effects based on a {@link LuckyCondition}.
 */
public record ConditionalEffect(
		LuckyCondition condition,
		LuckyEffect thenEffect,
		Optional<LuckyEffect> elseEffect
) implements LuckyEffect {
	public static final MapCodec<ConditionalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyCondition.CODEC.fieldOf("condition").forGetter(ConditionalEffect::condition),
			LuckyEffect.CODEC.fieldOf("then").forGetter(ConditionalEffect::thenEffect),
			LuckyEffect.CODEC.optionalFieldOf("else").forGetter(ConditionalEffect::elseEffect)
	).apply(instance, ConditionalEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.CONDITIONAL;
	}

	@Override
	public void execute(LuckyContext context) {
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted conditional effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}
		LuckyContext next = context.withIncrementedDepth();
		if (condition.test(context)) {
			thenEffect.execute(next);
		} else {
			elseEffect.ifPresent(effect -> effect.execute(next));
		}
	}
}
