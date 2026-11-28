package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Matches when the block at {@code anchor + offset} matches an explicit block ID or block tag.
 */
public record BlockMatchesCondition(
		Optional<Block> block,
		Optional<TagKey<Block>> tag,
		Anchor anchor,
		BlockPos offset
) implements LuckyCondition {
	public static final MapCodec<BlockMatchesCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("block").forGetter(BlockMatchesCondition::block),
			TagKey.codec(Registries.BLOCK).optionalFieldOf("tag").forGetter(BlockMatchesCondition::tag),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(BlockMatchesCondition::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(BlockMatchesCondition::offset)
	).apply(instance, BlockMatchesCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.BLOCK_MATCHES;
	}

	@Override
	public boolean test(LuckyContext context) {
		BlockPos target = anchor.resolve(context, offset);
		if (!context.level().isInWorldBounds(target)) {
			return false;
		}
		BlockState state = context.level().getBlockState(target);
		if (block.isPresent() && state.is(block.get())) {
			return true;
		}
		if (tag.isPresent() && state.is(tag.get())) {
			return true;
		}
		return block.isEmpty() && tag.isEmpty();
	}
}
