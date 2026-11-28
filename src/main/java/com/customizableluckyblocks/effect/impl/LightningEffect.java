package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

public record LightningEffect(
		boolean visualOnly,
		IntProvider count,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<LightningEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("visual_only", false).forGetter(LightningEffect::visualOnly),
			IntProviders.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(1)).forGetter(LightningEffect::count),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(LightningEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(LightningEffect::offset)
	).apply(instance, LightningEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.LIGHTNING;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		BlockPos target = anchor.resolve(context, offset);
		if (!level.isInWorldBounds(target)) {
			return;
		}
		int strikes = Math.clamp(count.sample(context.random()), 0, 32);

		for (int i = 0; i < strikes; i++) {
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setPos(Vec3.atBottomCenterOf(target));
				bolt.setVisualOnly(visualOnly);
				if (context.player() instanceof ServerPlayer serverPlayer) {
					bolt.setCause(serverPlayer);
				}
				level.addFreshEntity(bolt);
			}
		}
	}
}
