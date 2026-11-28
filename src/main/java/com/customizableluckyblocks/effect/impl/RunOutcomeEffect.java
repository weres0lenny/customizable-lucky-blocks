package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * Directly executes another registered {@link com.customizableluckyblocks.data.LuckyOutcome} by ID.
 */
public record RunOutcomeEffect(
		Identifier outcome,
		int luckBonus,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<RunOutcomeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("outcome").forGetter(RunOutcomeEffect::outcome),
			Codec.INT.optionalFieldOf("luck_bonus", 0).forGetter(RunOutcomeEffect::luckBonus),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(RunOutcomeEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(RunOutcomeEffect::offset)
	).apply(instance, RunOutcomeEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.RUN_OUTCOME;
	}

	@Override
	public void execute(LuckyContext context) {
		LuckyContext next = context
				.withPos(anchor.resolve(context, offset))
				.withLuck(context.luck() + luckBonus)
				.withIncrementedDepth()
				.withTriggerSource(LuckyTriggerSource.NESTED_POOL);
		LuckySelector.triggerOutcome(outcome, next);
	}
}
