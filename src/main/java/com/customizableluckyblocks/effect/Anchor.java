package com.customizableluckyblocks.effect;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;

public enum Anchor implements StringRepresentable {
	BLOCK("block"),
	PLAYER("player"),
	TARGET("target");

	public static final Codec<Anchor> CODEC = StringRepresentable.fromEnum(Anchor::values);
	private final String serializedName;

	Anchor(String serializedName) {
		this.serializedName = serializedName;
	}

	@Override
	public String getSerializedName() {
		return this.serializedName;
	}

	public BlockPos resolve(LuckyContext context, BlockPos offset) {
		return context.anchorPos(this).offset(offset);
	}
}
