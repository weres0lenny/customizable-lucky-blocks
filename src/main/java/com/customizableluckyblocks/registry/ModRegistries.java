package com.customizableluckyblocks.registry;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.data.LuckyOutcome;
import com.customizableluckyblocks.data.LuckyPool;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public final class ModRegistries {
	public static final ResourceKey<Registry<MapCodec<? extends LuckyEffect>>> LUCKY_EFFECT_TYPE_KEY =
			ResourceKey.createRegistryKey(CustomizableLuckyBlocks.id("lucky_effect_type"));

	public static final Registry<MapCodec<? extends LuckyEffect>> LUCKY_EFFECT_TYPE =
			FabricRegistryBuilder.create(LUCKY_EFFECT_TYPE_KEY).buildAndRegister();

	public static final ResourceKey<Registry<MapCodec<? extends LuckyCondition>>> LUCKY_CONDITION_TYPE_KEY =
			ResourceKey.createRegistryKey(CustomizableLuckyBlocks.id("lucky_condition_type"));

	public static final Registry<MapCodec<? extends LuckyCondition>> LUCKY_CONDITION_TYPE =
			FabricRegistryBuilder.create(LUCKY_CONDITION_TYPE_KEY).buildAndRegister();

	public static final ResourceKey<Registry<LuckyOutcome>> LUCKY_OUTCOME_KEY =
			ResourceKey.createRegistryKey(CustomizableLuckyBlocks.id("lucky_outcome"));

	public static final ResourceKey<Registry<LuckyPool>> LUCKY_POOL_KEY =
			ResourceKey.createRegistryKey(CustomizableLuckyBlocks.id("lucky_pool"));

	private ModRegistries() {
	}

	public static void initialize() {
		DynamicRegistries.registerReloadable(LUCKY_OUTCOME_KEY, LuckyOutcome.CODEC);
		DynamicRegistries.registerReloadable(LUCKY_POOL_KEY, LuckyPool.CODEC);
	}
}
