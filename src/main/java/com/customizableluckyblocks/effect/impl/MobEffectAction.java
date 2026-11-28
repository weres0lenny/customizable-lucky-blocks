package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record MobEffectAction(
		Holder<MobEffect> mobEffect,
		int duration,
		int amplifier,
		boolean ambient,
		boolean showParticles,
		double radius,
		Anchor anchor,
		BlockPos offset,
		Optional<KnockbackEffect.TargetMode> target,
		boolean excludePlayer
) implements LuckyEffect {
	public static final MapCodec<MobEffectAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("mob_effect").forGetter(MobEffectAction::mobEffect),
			ExtraCodecs.NON_NEGATIVE_INT.fieldOf("duration").forGetter(MobEffectAction::duration),
			Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(MobEffectAction::amplifier),
			Codec.BOOL.optionalFieldOf("ambient", false).forGetter(MobEffectAction::ambient),
			Codec.BOOL.optionalFieldOf("show_particles", true).forGetter(MobEffectAction::showParticles),
			Codec.doubleRange(0.0, 64.0).optionalFieldOf("radius", 0.0).forGetter(MobEffectAction::radius),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.PLAYER).forGetter(MobEffectAction::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(MobEffectAction::offset),
			KnockbackEffect.TargetMode.CODEC.optionalFieldOf("target").forGetter(MobEffectAction::target),
			Codec.BOOL.optionalFieldOf("exclude_player", false).forGetter(MobEffectAction::excludePlayer)
	).apply(instance, MobEffectAction::new));

	public MobEffectAction(
			Holder<MobEffect> mobEffect,
			int duration,
			int amplifier,
			boolean ambient,
			boolean showParticles,
			double radius,
			Anchor anchor,
			BlockPos offset
	) {
		this(mobEffect, duration, amplifier, ambient, showParticles, radius, anchor, offset, Optional.empty(), false);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.MOB_EFFECT;
	}

	@Override
	public void execute(LuckyContext context) {
		KnockbackEffect.TargetMode defaultMode = radius <= 0.0
				? (anchor == Anchor.TARGET ? KnockbackEffect.TargetMode.TARGET : KnockbackEffect.TargetMode.PLAYER)
				: KnockbackEffect.TargetMode.NEARBY_PLAYERS;
		KnockbackEffect.TargetMode mode = target.orElse(defaultMode);
		switch (mode) {
			case PLAYER -> {
				if (context.player() != null) {
					context.player().addEffect(createInstance());
				}
			}
			case TARGET -> {
				if (context.targetEntity() instanceof LivingEntity living) {
					living.addEffect(createInstance());
				}
			}
			case NEARBY_PLAYERS -> applyNearby(context, ServerPlayer.class);
			case NEARBY_LIVING -> applyNearby(context, LivingEntity.class);
		}
	}

	private <T extends LivingEntity> void applyNearby(LuckyContext context, Class<T> entityClass) {
		double effectiveRadius = Math.max(radius, 0.5);
		Vec3 center = Vec3.atCenterOf(anchor.resolve(context, offset));
		double radiusSq = effectiveRadius * effectiveRadius;
		AABB box = AABB.ofSize(center, effectiveRadius * 2.0, effectiveRadius * 2.0, effectiveRadius * 2.0);
		List<T> targets = context.level().getEntitiesOfClass(entityClass, box, entity ->
				!entity.isSpectator()
						&& (!excludePlayer || entity != context.player())
						&& entity.distanceToSqr(center) <= radiusSq
		);
		for (T living : targets) {
			living.addEffect(createInstance());
		}
	}

	private MobEffectInstance createInstance() {
		return new MobEffectInstance(mobEffect, duration, amplifier, ambient, showParticles);
	}
}
