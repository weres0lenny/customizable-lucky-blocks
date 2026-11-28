package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public record FillBlocksEffect(
		Block block,
		BlockPos from,
		BlockPos to,
		Anchor anchor,
		boolean hollow,
		boolean replaceOnlyAir,
		boolean rotateWithPlayer,
		Map<String, String> properties
) implements LuckyEffect {
	private static final long MAX_FILL_VOLUME = 4096L;

	public static final MapCodec<FillBlocksEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(FillBlocksEffect::block),
			BlockPos.CODEC.fieldOf("from").forGetter(FillBlocksEffect::from),
			BlockPos.CODEC.fieldOf("to").forGetter(FillBlocksEffect::to),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(FillBlocksEffect::anchor),
			Codec.BOOL.optionalFieldOf("hollow", false).forGetter(FillBlocksEffect::hollow),
			Codec.BOOL.optionalFieldOf("replace_only_air", false).forGetter(FillBlocksEffect::replaceOnlyAir),
			Codec.BOOL.optionalFieldOf("rotate_with_player", false).forGetter(FillBlocksEffect::rotateWithPlayer),
			Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of())
					.forGetter(FillBlocksEffect::properties)
	).apply(instance, FillBlocksEffect::new));

	public FillBlocksEffect(Block block, BlockPos from, BlockPos to, Anchor anchor, boolean hollow, boolean replaceOnlyAir) {
		this(block, from, to, anchor, hollow, replaceOnlyAir, false, Map.of());
	}

	public FillBlocksEffect {
		properties = Map.copyOf(properties);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.FILL_BLOCKS;
	}

	@Override
	public void execute(LuckyContext context) {
		Rotation rotation = rotateWithPlayer ? context.horizontalRotation() : Rotation.NONE;
		BlockPos origin = context.anchorPos(anchor);
		BlockPos a = origin.offset(rotateWithPlayer ? LuckyContext.rotateOffset(from, rotation) : from);
		BlockPos b = origin.offset(rotateWithPlayer ? LuckyContext.rotateOffset(to, rotation) : to);

		int minX = Math.min(a.getX(), b.getX());
		int minY = Math.min(a.getY(), b.getY());
		int minZ = Math.min(a.getZ(), b.getZ());
		int maxX = Math.max(a.getX(), b.getX());
		int maxY = Math.max(a.getY(), b.getY());
		int maxZ = Math.max(a.getZ(), b.getZ());

		long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
		if (volume > MAX_FILL_VOLUME) {
			CustomizableLuckyBlocks.LOGGER.warn("Skipped fill_blocks effect with volume {} exceeding safety limit {}",
					volume, MAX_FILL_VOLUME);
			return;
		}

		BlockState state = PlaceBlockEffect.applyProperties(block.defaultBlockState(), properties);
		if (rotateWithPlayer) {
			state = state.rotate(rotation);
		}

		ServerLevel level = context.level();
		for (BlockPos cursor : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
			if (!level.isInWorldBounds(cursor) || !level.isLoaded(cursor)) {
				continue;
			}
			if (hollow
					&& cursor.getX() != minX && cursor.getX() != maxX
					&& cursor.getY() != minY && cursor.getY() != maxY
					&& cursor.getZ() != minZ && cursor.getZ() != maxZ) {
				continue;
			}
			BlockState existing = level.getBlockState(cursor);
			if (replaceOnlyAir && !existing.isAir()) {
				continue;
			}
			// Never overwrite unbreakable blocks such as bedrock, end portal frames, or command blocks.
			if (!existing.isAir() && existing.getDestroySpeed(level, cursor) < 0.0F) {
				continue;
			}
			level.setBlock(cursor, state, Block.UPDATE_ALL);
		}
	}
}
