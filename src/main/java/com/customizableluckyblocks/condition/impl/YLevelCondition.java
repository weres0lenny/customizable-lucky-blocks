package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * Passes when the resolved Y coordinate lies within optional inclusive {@code min}/{@code max} bounds.
 */
public record YLevelCondition(
		Optional<Integer> min,
		Optional<Integer> max,
		Anchor anchor,
		BlockPos offset
) implements LuckyCondition {
	public static final MapCodec<YLevelCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.INT.optionalFieldOf("min").forGetter(YLevelCondition::min),
			Codec.INT.optionalFieldOf("max").forGetter(YLevelCondition::max),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(YLevelCondition::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(YLevelCondition::offset)
	).apply(instance, YLevelCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.Y_LEVEL;
	}

	@Override
	public boolean test(LuckyContext context) {
		int y = anchor.resolve(context, offset).getY();
		if (min.isPresent() && y < min.get()) {
			return false;
		}
		return max.isEmpty() || y <= max.get();
	}
}
