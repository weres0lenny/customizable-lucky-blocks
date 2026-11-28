package com.customizableluckyblocks.block;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.item.LuckyBlockItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final BlockItemId LUCKY_BLOCK_ID = createId("lucky_block");

	public static final Block LUCKY_BLOCK = registerWithItem(
			LUCKY_BLOCK_ID,
			LuckyBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.GOLD)
					.strength(0.6F, 4.0F)
					.sound(SoundType.STONE),
			(block, props) -> new LuckyBlockItem(block, props.component(ModDataComponents.LUCKY_DATA, LuckyData.DEFAULT))
	);

	private ModBlocks() {
	}

	private static BlockItemId createId(String name) {
		Identifier id = CustomizableLuckyBlocks.id(name);
		return BlockItemId.create(id, id);
	}

	private static Block registerWithItem(
			BlockItemId id,
			Function<BlockBehaviour.Properties, Block> blockFactory,
			BlockBehaviour.Properties properties,
			ItemFactory itemFactory
	) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, id.block(), blockFactory.apply(properties.setId(id.block())));
		Item item = itemFactory.create(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}

	public static void initialize() {
	}

	@FunctionalInterface
	private interface ItemFactory {
		Item create(Block block, Item.Properties properties);
	}
}
