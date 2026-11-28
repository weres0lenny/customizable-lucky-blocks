package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;

public record SpawnFallingBlockEffect(
		Block block,
		Anchor anchor,
		BlockPos offset,
		boolean hurtEntities
) implements LuckyEffect {
	public static final MapCodec<SpawnFallingBlockEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(SpawnFallingBlockEffect::block),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(SpawnFallingBlockEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(SpawnFallingBlockEffect::offset),
			Codec.BOOL.optionalFieldOf("hurt_entities", true).forGetter(SpawnFallingBlockEffect::hurtEntities)
	).apply(instance, SpawnFallingBlockEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SPAWN_FALLING_BLOCK;
	}

	@Override
	public void execute(LuckyContext context) {
		BlockPos target = anchor.resolve(context, offset);
		if (!context.level().isInWorldBounds(target)) {
			return;
		}
		FallingBlockEntity falling = FallingBlockEntity.fall(context.level(), target, block.defaultBlockState());
		if (hurtEntities) {
			falling.setHurtsEntities(2.0F, 40);
		}
	}
}
