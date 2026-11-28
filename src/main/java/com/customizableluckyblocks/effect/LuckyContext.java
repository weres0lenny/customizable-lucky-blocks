package com.customizableluckyblocks.effect;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Execution context passed to every {@link LuckyEffect} and {@link com.customizableluckyblocks.condition.LuckyCondition}.
 */
public record LuckyContext(
		ServerLevel level,
		BlockPos pos,
		BlockState brokenState,
		@Nullable Player player,
		ItemStack tool,
		RandomSource random,
		int luck,
		int depth,
		@Nullable Entity targetEntity,
		LuckyTriggerSource triggerSource,
		Map<Identifier, Object> extras
) {
	public static final int MAX_DEPTH = 8;

	public LuckyContext {
		triggerSource = triggerSource == null ? LuckyTriggerSource.CUSTOM : triggerSource;
		extras = extras == null ? Map.of() : Map.copyOf(extras);
	}

	public LuckyContext(
			ServerLevel level,
			BlockPos pos,
			BlockState brokenState,
			@Nullable Player player,
			ItemStack tool,
			RandomSource random,
			int luck,
			int depth
	) {
		this(level, pos, brokenState, player, tool, random, luck, depth, null, LuckyTriggerSource.CUSTOM, Map.of());
	}

	public LuckyContext(
			ServerLevel level,
			BlockPos pos,
			BlockState brokenState,
			@Nullable Player player,
			ItemStack tool,
			RandomSource random,
			int luck,
			int depth,
			@Nullable Entity targetEntity
	) {
		this(level, pos, brokenState, player, tool, random, luck, depth, targetEntity, LuckyTriggerSource.CUSTOM, Map.of());
	}

	public LuckyContext(
			ServerLevel level,
			BlockPos pos,
			BlockState brokenState,
			@Nullable Player player,
			ItemStack tool,
			RandomSource random,
			int luck,
			int depth,
			@Nullable Entity targetEntity,
			LuckyTriggerSource triggerSource
	) {
		this(level, pos, brokenState, player, tool, random, luck, depth, targetEntity, triggerSource, Map.of());
	}

	public LuckyContext withIncrementedDepth() {
		return new LuckyContext(level, pos, brokenState, player, tool, random, luck, depth + 1, targetEntity, triggerSource, extras);
	}

	public LuckyContext withLuck(int newLuck) {
		return new LuckyContext(level, pos, brokenState, player, tool, random, newLuck, depth, targetEntity, triggerSource, extras);
	}

	public LuckyContext withTarget(@Nullable Entity newTarget) {
		return new LuckyContext(level, pos, brokenState, player, tool, random, luck, depth, newTarget, triggerSource, extras);
	}

	public LuckyContext withPos(BlockPos newPos) {
		return new LuckyContext(level, newPos, brokenState, player, tool, random, luck, depth, targetEntity, triggerSource, extras);
	}

	public LuckyContext withTriggerSource(LuckyTriggerSource newSource) {
		return new LuckyContext(level, pos, brokenState, player, tool, random, luck, depth, targetEntity, newSource, extras);
	}

	/**
	 * Returns a copy of this context with an attached addon metadata value keyed by {@code key}.
	 */
	public LuckyContext withExtra(Identifier key, Object value) {
		if (key == null || value == null) {
			return this;
		}
		Map<Identifier, Object> updated = new LinkedHashMap<>(extras);
		updated.put(key, value);
		return new LuckyContext(level, pos, brokenState, player, tool, random, luck, depth, targetEntity, triggerSource, updated);
	}

	/**
	 * Reads an attached metadata value if present and assignable to {@code type}.
	 */
	public <T> Optional<T> getExtra(Identifier key, Class<T> type) {
		Object raw = extras.get(key);
		if (type.isInstance(raw)) {
			return Optional.of(type.cast(raw));
		}
		return Optional.empty();
	}

	public BlockPos anchorPos(Anchor anchor) {
		return switch (anchor) {
			case PLAYER -> player != null ? player.blockPosition() : pos;
			case TARGET -> targetEntity != null ? targetEntity.blockPosition() : pos;
			case BLOCK -> pos;
		};
	}

	public Rotation horizontalRotation() {
		if (player == null) {
			return Rotation.NONE;
		}
		return switch (player.getDirection()) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	public static BlockPos rotateOffset(BlockPos offset, Rotation rotation) {
		return switch (rotation) {
			case NONE -> offset;
			case CLOCKWISE_90 -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
			case CLOCKWISE_180 -> new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
			case COUNTERCLOCKWISE_90 -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
		};
	}
}
