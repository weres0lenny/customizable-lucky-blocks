package com.customizableluckyblocks.block;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.block.entity.LuckyBlockEntity;
import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.LuckyContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

public class LuckyBlock extends Block implements EntityBlock {
	private final LuckyData defaultData;

	public LuckyBlock(BlockBehaviour.Properties properties) {
		this(properties, LuckyData.DEFAULT);
	}

	public LuckyBlock(BlockBehaviour.Properties properties, LuckyData defaultData) {
		super(properties);
		this.defaultData = defaultData == null ? LuckyData.DEFAULT : defaultData;
	}

	public LuckyData getDefaultLuckyData() {
		return this.defaultData;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LuckyBlockEntity(pos, state);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
		if (includeData && level.getBlockEntity(pos) instanceof LuckyBlockEntity lucky) {
			stack.set(ModDataComponents.LUCKY_DATA, lucky.getLuckyData());
		}
		return stack;
	}

	@Override
	protected void neighborChanged(
			BlockState state,
			Level level,
			BlockPos pos,
			Block neighborBlock,
			@Nullable Orientation orientation,
			boolean movedByPiston
	) {
		super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
		if (level instanceof ServerLevel serverLevel
				&& serverLevel.getBlockState(pos).is(this)
				&& serverLevel.hasNeighborSignal(pos)) {
			LuckyData data = serverLevel.getBlockEntity(pos) instanceof LuckyBlockEntity lucky
					? lucky.getLuckyData()
					: this.defaultData;
			if (!serverLevel.removeBlock(pos, false)) {
				return;
			}

			Player nearest = serverLevel.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16.0, false);
			LuckyContext context = createLuckyContext(serverLevel, pos, state, nearest, ItemStack.EMPTY, data, LuckyTriggerSource.REDSTONE);
			LuckySelector.triggerPool(data.pool(), context);
		}
	}

	@Override
	public void playerDestroy(
			ServerLevel level,
			ServerPlayer player,
			BlockPos pos,
			BlockState state,
			@Nullable BlockEntity blockEntity,
			ItemStack tool
	) {
		super.playerDestroy(level, player, pos, state, blockEntity, tool);

		boolean hasSilkTouch = level.registryAccess()
				.lookup(Registries.ENCHANTMENT)
				.flatMap(registry -> registry.get(Enchantments.SILK_TOUCH))
				.map(silkTouch -> EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) > 0)
				.orElse(false);
		if (hasSilkTouch) {
			return;
		}

		LuckyData data = blockEntity instanceof LuckyBlockEntity lucky ? lucky.getLuckyData() : this.defaultData;
		LuckyContext context = createLuckyContext(level, pos, state, player, tool, data, LuckyTriggerSource.BLOCK_BREAK);
		LuckySelector.triggerPool(data.pool(), context);
	}

	/**
	 * Builds the {@link LuckyContext} used when this block triggers. Subclasses may override to inject
	 * custom trigger metadata via {@link LuckyContext#withExtra(net.minecraft.resources.Identifier, Object)}.
	 */
	protected LuckyContext createLuckyContext(
			ServerLevel level,
			BlockPos pos,
			BlockState state,
			@Nullable Player player,
			ItemStack tool,
			LuckyData data,
			LuckyTriggerSource triggerSource
	) {
		int playerLuck = player != null ? (int) Math.round(player.getAttributeValue(Attributes.LUCK)) : 0;
		return new LuckyContext(
				level,
				pos.immutable(),
				state,
				player,
				tool,
				level.getRandom(),
				data.luck() + playerLuck,
				0,
				null,
				triggerSource
		);
	}
}
