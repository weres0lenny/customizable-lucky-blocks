package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/**
 * Matches when the resolved position has an unobstructed view of the sky.
 */
public record SkyVisibleCondition(Anchor anchor, BlockPos offset) implements LuckyCondition {
	public static final MapCodec<SkyVisibleCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(SkyVisibleCondition::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(SkyVisibleCondition::offset)
	).apply(instance, SkyVisibleCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.SKY_VISIBLE;
	}

	@Override
	public boolean test(LuckyContext context) {
		BlockPos target = anchor.resolve(context, offset);
		return context.level().isInWorldBounds(target) && context.level().canSeeSky(target);
	}
}
