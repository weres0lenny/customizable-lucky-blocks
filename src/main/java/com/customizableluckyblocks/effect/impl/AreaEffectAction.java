package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Applies any nested {@link LuckyEffect} to each nearby player or living entity within {@code radius},
 * setting {@code context.targetEntity()} and {@code context.pos()} per target.
 */
public record AreaEffectAction(
		double radius,
		String target,
		boolean excludePlayer,
		int maxTargets,
		Anchor anchor,
		BlockPos offset,
		LuckyEffect effect
) implements LuckyEffect {
	public static final MapCodec<AreaEffectAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.doubleRange(0.5, 32.0).optionalFieldOf("radius", 6.0).forGetter(AreaEffectAction::radius),
			Codec.STRING.optionalFieldOf("target", "nearby_living").forGetter(AreaEffectAction::target),
			Codec.BOOL.optionalFieldOf("exclude_player", true).forGetter(AreaEffectAction::excludePlayer),
			Codec.intRange(1, 32).optionalFieldOf("max_targets", 16).forGetter(AreaEffectAction::maxTargets),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(AreaEffectAction::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(AreaEffectAction::offset),
			LuckyEffect.CODEC.fieldOf("effect").forGetter(AreaEffectAction::effect)
	).apply(instance, AreaEffectAction::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.AREA_EFFECT;
	}

	@Override
	public void execute(LuckyContext context) {
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted area_effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}
		Vec3 center = Vec3.atCenterOf(anchor.resolve(context, offset));
		double rSq = radius * radius;
		AABB box = AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0);
		boolean playersOnly = "nearby_players".equalsIgnoreCase(target);
		Class<? extends LivingEntity> queryClass = playersOnly ? ServerPlayer.class : LivingEntity.class;

		List<? extends LivingEntity> targets = context.level().getEntitiesOfClass(queryClass, box, entity ->
				entity.isAlive()
						&& !entity.isSpectator()
						&& (!excludePlayer || entity != context.player())
						&& entity.distanceToSqr(center) <= rSq
		);

		LuckyContext base = context.withIncrementedDepth();
		int limit = Math.min(maxTargets, targets.size());
		for (int i = 0; i < limit; i++) {
			LivingEntity living = targets.get(i);
			effect.execute(base.withTarget(living).withPos(living.blockPosition()));
		}
	}
}
