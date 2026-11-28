package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record IgniteEffect(
		float seconds,
		double radius,
		KnockbackEffect.TargetMode target,
		boolean excludePlayer,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<IgniteEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.floatRange(0.0F, 600.0F).optionalFieldOf("seconds", 5.0F).forGetter(IgniteEffect::seconds),
			Codec.doubleRange(0.0, 64.0).optionalFieldOf("radius", 4.0).forGetter(IgniteEffect::radius),
			KnockbackEffect.TargetMode.CODEC.optionalFieldOf("target", KnockbackEffect.TargetMode.NEARBY_LIVING).forGetter(IgniteEffect::target),
			Codec.BOOL.optionalFieldOf("exclude_player", true).forGetter(IgniteEffect::excludePlayer),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(IgniteEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(IgniteEffect::offset)
	).apply(instance, IgniteEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.IGNITE;
	}

	@Override
	public void execute(LuckyContext context) {
		Vec3 origin = Vec3.atCenterOf(anchor.resolve(context, offset));
		switch (target) {
			case PLAYER -> {
				if (context.player() != null) {
					context.player().igniteForSeconds(seconds);
				}
			}
			case TARGET -> {
				if (context.targetEntity() != null) {
					context.targetEntity().igniteForSeconds(seconds);
				}
			}
			case NEARBY_PLAYERS -> {
				for (LivingEntity e : findLiving(context, origin, true)) {
					e.igniteForSeconds(seconds);
				}
			}
			case NEARBY_LIVING -> {
				for (LivingEntity e : findLiving(context, origin, false)) {
					e.igniteForSeconds(seconds);
				}
			}
		}
	}

	private List<LivingEntity> findLiving(LuckyContext context, Vec3 origin, boolean playersOnly) {
		double rSq = radius * radius;
		AABB box = AABB.ofSize(origin, radius * 2.0, radius * 2.0, radius * 2.0);
		return context.level().getEntitiesOfClass(LivingEntity.class, box, entity ->
				!entity.isSpectator()
						&& (!playersOnly || entity instanceof net.minecraft.world.entity.player.Player)
						&& (!excludePlayer || entity != context.player())
						&& entity.distanceToSqr(origin) <= rSq
		);
	}
}
