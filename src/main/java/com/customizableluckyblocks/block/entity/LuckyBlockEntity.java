package com.customizableluckyblocks.block.entity;

import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.data.LuckyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class LuckyBlockEntity extends BlockEntity {
	private static final String TAG_LUCKY_DATA = "lucky_data";
	protected final LuckyData defaultData;
	private LuckyData luckyData;

	public LuckyBlockEntity(BlockPos pos, BlockState state) {
		this(ModBlockEntities.LUCKY_BLOCK, pos, state, LuckyData.DEFAULT);
	}

	protected LuckyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, LuckyData defaultData) {
		super(type, pos, state);
		this.defaultData = defaultData == null ? LuckyData.DEFAULT : defaultData;
		this.luckyData = this.defaultData;
	}

	public LuckyData getLuckyData() {
		return this.luckyData;
	}

	public void setLuckyData(LuckyData luckyData) {
		this.luckyData = luckyData == null ? this.defaultData : luckyData;
		this.setChanged();
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(TAG_LUCKY_DATA, LuckyData.CODEC, this.luckyData);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.luckyData = input.read(TAG_LUCKY_DATA, LuckyData.CODEC).orElse(this.defaultData);
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter getter) {
		super.applyImplicitComponents(getter);
		this.luckyData = getter.getOrDefault(ModDataComponents.LUCKY_DATA, this.defaultData);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		builder.set(ModDataComponents.LUCKY_DATA, this.luckyData);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard(TAG_LUCKY_DATA);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registryLookup) {
		return this.saveWithoutMetadata(registryLookup);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
