package com.customizableluckyblocks;

import com.customizableluckyblocks.block.ModBlocks;
import com.customizableluckyblocks.block.entity.ModBlockEntities;
import com.customizableluckyblocks.command.LuckyBlockCommand;
import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.DelayedEffectScheduler;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.customizableluckyblocks.entity.ModEntities;
import com.customizableluckyblocks.item.ModCreativeTabs;
import com.customizableluckyblocks.registry.ModRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CustomizableLuckyBlocks implements ModInitializer {
	public static final String MOD_ID = "customizable_lucky_blocks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModRegistries.initialize();
		ModLuckyConditions.initialize();
		ModLuckyEffects.initialize();
		ModDataComponents.initialize();
		ModBlocks.initialize();
		ModBlockEntities.initialize();
		ModEntities.initialize();
		ModCreativeTabs.initialize();
		DelayedEffectScheduler.initialize();
		LuckyBlockCommand.register();

		FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container -> {
			boolean registered = ResourceLoader.registerBuiltinPack(
					id("classic_lucky_blocks"),
					container,
					Component.literal("Classic Lucky Blocks"),
					PackActivationType.DEFAULT_ENABLED
			);
			if (!registered) {
				LOGGER.warn("Could not register built-in Classic Lucky Blocks datapack");
			}
		});

		LOGGER.info("Customizable Lucky Blocks initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
