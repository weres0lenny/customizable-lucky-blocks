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

public record TriggerPoolEffect(
		Identifier pool,
		int luckBonus,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<TriggerPoolEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("pool").forGetter(TriggerPoolEffect::pool),
			Codec.INT.optionalFieldOf("luck_bonus", 0).forGetter(TriggerPoolEffect::luckBonus),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(TriggerPoolEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(TriggerPoolEffect::offset)
	).apply(instance, TriggerPoolEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.TRIGGER_POOL;
	}

	@Override
	public void execute(LuckyContext context) {
		LuckyContext next = context
				.withPos(anchor.resolve(context, offset))
				.withLuck(context.luck() + luckBonus)
				.withIncrementedDepth()
				.withTriggerSource(LuckyTriggerSource.NESTED_POOL);
		LuckySelector.triggerPool(pool, next);
	}
}
