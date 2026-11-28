package com.customizableluckyblocks.item;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.block.ModBlocks;
import com.customizableluckyblocks.data.LuckyData;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;

public final class ModCreativeTabs {
	public static final ResourceKey<CreativeModeTab> MAIN_TAB_KEY = ResourceKey.create(
			Registries.CREATIVE_MODE_TAB,
			CustomizableLuckyBlocks.id("main")
	);

	public static final CreativeModeTab MAIN_TAB = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			MAIN_TAB_KEY,
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.customizable_lucky_blocks.main"))
					.icon(() -> LuckyBlockItem.createStack(LuckyData.DEFAULT))
					.displayItems((context, output) -> {
						output.accept(LuckyBlockItem.createStack(LuckyData.DEFAULT));
						output.accept(LuckyBlockItem.createStack(new LuckyData(LuckyData.DEFAULT_POOL, 80)));
						output.accept(LuckyBlockItem.createStack(new LuckyData(LuckyData.DEFAULT_POOL, -80)));
					})
					.build()
	);

	private ModCreativeTabs() {
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output ->
				output.accept(ModBlocks.LUCKY_BLOCK)
		);
	}
}
