package com.customizableluckyblocks.api;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Identifies what invoked a {@link com.customizableluckyblocks.effect.LuckyContext}.
 */
public enum LuckyTriggerSource implements StringRepresentable {
	BLOCK_BREAK("block_break"),
	REDSTONE("redstone"),
	PROJECTILE_IMPACT("projectile_impact"),
	COMMAND("command"),
	NESTED_POOL("nested_pool"),
	CUSTOM("custom");

	public static final Codec<LuckyTriggerSource> CODEC = StringRepresentable.fromEnum(LuckyTriggerSource::values);

	private final String serializedName;

	LuckyTriggerSource(String serializedName) {
		this.serializedName = serializedName;
	}

	@Override
	public String getSerializedName() {
		return serializedName;
	}
}
