package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.block.entity.LuckyBlockEntity;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.loot.LootTable;

public record PlaceBlockEffect(
		Block block,
		Anchor anchor,
		BlockPos offset,
		boolean replaceOnlyAir,
		Map<String, String> properties,
		boolean rotateWithPlayer,
		Optional<ResourceKey<LootTable>> lootTable,
		Optional<List<Component>> signLines,
		Optional<LuckyData> luckyData,
		Optional<CompoundTag> blockEntityNbt
) implements LuckyEffect {
	public static final MapCodec<PlaceBlockEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(PlaceBlockEffect::block),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(PlaceBlockEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(PlaceBlockEffect::offset),
			Codec.BOOL.optionalFieldOf("replace_only_air", false).forGetter(PlaceBlockEffect::replaceOnlyAir),
			Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of())
					.forGetter(PlaceBlockEffect::properties),
			Codec.BOOL.optionalFieldOf("rotate_with_player", false).forGetter(PlaceBlockEffect::rotateWithPlayer),
			LootTable.KEY_CODEC.optionalFieldOf("loot_table").forGetter(PlaceBlockEffect::lootTable),
			ComponentSerialization.CODEC.listOf().optionalFieldOf("sign_lines").forGetter(PlaceBlockEffect::signLines),
			LuckyData.CODEC.optionalFieldOf("lucky_data").forGetter(PlaceBlockEffect::luckyData),
			CompoundTag.CODEC.optionalFieldOf("block_entity_nbt").forGetter(PlaceBlockEffect::blockEntityNbt)
	).apply(instance, PlaceBlockEffect::new));

	public PlaceBlockEffect(Block block, Anchor anchor, BlockPos offset, boolean replaceOnlyAir) {
		this(block, anchor, offset, replaceOnlyAir, Map.of(), false, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	}

	public PlaceBlockEffect {
		properties = Map.copyOf(properties);
		signLines = signLines.map(List::copyOf);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.PLACE_BLOCK;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		Rotation rotation = rotateWithPlayer ? context.horizontalRotation() : Rotation.NONE;
		BlockPos resolvedOffset = rotateWithPlayer ? LuckyContext.rotateOffset(offset, rotation) : offset;
		BlockPos target = context.anchorPos(anchor).offset(resolvedOffset);
		if (!level.isInWorldBounds(target) || !level.isLoaded(target)) {
			return;
		}

		BlockState existingState = level.getBlockState(target);
		if (replaceOnlyAir && !existingState.isAir()) {
			return;
		}
		// Never overwrite unbreakable blocks such as bedrock, end portal frames, or command blocks.
		if (!existingState.isAir() && existingState.getDestroySpeed(level, target) < 0.0F) {
			return;
		}

		BlockState state = applyProperties(block.defaultBlockState(), properties);
		if (rotateWithPlayer) {
			state = state.rotate(rotation);
		}
		level.setBlock(target, state, Block.UPDATE_ALL);

		BlockEntity be = level.getBlockEntity(target);
		if (be == null) {
			return;
		}

		if (blockEntityNbt.isPresent()) {
			be.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), blockEntityNbt.get().copy()));
			be.setChanged();
		}

		if (lootTable.isPresent() && be instanceof RandomizableContainerBlockEntity container) {
			container.setLootTable(lootTable.get(), context.random().nextLong());
			container.setChanged();
		}

		if (signLines.isPresent() && be instanceof SignBlockEntity sign) {
			List<Component> lines = signLines.get();
			sign.updateText(existing -> {
				SignText.Mutable mutable = existing.asMutable();
				for (int i = 0; i < Math.min(SignText.LINES, lines.size()); i++) {
					mutable.setLine(i, lines.get(i));
				}
				return mutable.asImmutable();
			}, SignTextSlot.FRONT);
		}

		if (luckyData.isPresent() && be instanceof LuckyBlockEntity lucky) {
			lucky.setLuckyData(luckyData.get());
		}
	}

	public static BlockState applyProperties(BlockState state, Map<String, String> props) {
		if (props.isEmpty()) {
			return state;
		}
		StateDefinition<Block, BlockState> definition = state.getBlock().getStateDefinition();
		BlockState current = state;
		for (Map.Entry<String, String> entry : props.entrySet()) {
			Property<?> property = definition.getProperty(entry.getKey());
			if (property == null) {
				CustomizableLuckyBlocks.LOGGER.warn("Unknown block property '{}' for {}", entry.getKey(), state.getBlock());
				continue;
			}
			current = setPropertyValue(current, property, entry.getValue());
		}
		return current;
	}

	private static <T extends Comparable<T>> BlockState setPropertyValue(BlockState state, Property<T> property, String rawValue) {
		return property.getValue(rawValue)
				.map(val -> state.setValue(property, val))
				.orElseGet(() -> {
					CustomizableLuckyBlocks.LOGGER.warn("Invalid value '{}' for property '{}'", rawValue, property.getName());
					return state;
				});
	}
}
