package com.customizableluckyblocks.component;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.data.LuckyData;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModDataComponents {
	public static final DataComponentType<LuckyData> LUCKY_DATA = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			CustomizableLuckyBlocks.id("lucky_data"),
			DataComponentType.<LuckyData>builder()
					.persistent(LuckyData.CODEC)
					.networkSynchronized(LuckyData.STREAM_CODEC)
					.build()
	);

	private ModDataComponents() {
	}

	public static void initialize() {
	}
}
