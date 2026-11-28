package com.customizableluckyblocks.block.entity;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.block.ModBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<LuckyBlockEntity> LUCKY_BLOCK = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			CustomizableLuckyBlocks.id("lucky_block"),
			FabricBlockEntityTypeBuilder.create(LuckyBlockEntity::new, ModBlocks.LUCKY_BLOCK).build()
	);

	private ModBlockEntities() {
	}

	public static void initialize() {
	}
}
