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
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record KnockbackEffect(
		double power,
		double upward,
		double radius,
		TargetMode target,
		boolean excludePlayer,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public enum TargetMode implements StringRepresentable {
		PLAYER("player"),
		TARGET("target"),
		NEARBY_LIVING("nearby_living"),
		NEARBY_PLAYERS("nearby_players");

		public static final Codec<TargetMode> CODEC = StringRepresentable.fromEnum(TargetMode::values);
		private final String name;

		TargetMode(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	public static final MapCodec<KnockbackEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.DOUBLE.optionalFieldOf("power", 2.0).forGetter(KnockbackEffect::power),
			Codec.DOUBLE.optionalFieldOf("upward", 0.45).forGetter(KnockbackEffect::upward),
			Codec.doubleRange(0.0, 64.0).optionalFieldOf("radius", 4.0).forGetter(KnockbackEffect::radius),
			TargetMode.CODEC.optionalFieldOf("target", TargetMode.NEARBY_LIVING).forGetter(KnockbackEffect::target),
			Codec.BOOL.optionalFieldOf("exclude_player", true).forGetter(KnockbackEffect::excludePlayer),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(KnockbackEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(KnockbackEffect::offset)
	).apply(instance, KnockbackEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.KNOCKBACK;
	}

	@Override
	public void execute(LuckyContext context) {
		Vec3 origin = Vec3.atCenterOf(anchor.resolve(context, offset));
		switch (target) {
			case PLAYER -> {
				if (context.player() != null) {
					applyPush(origin, context.player());
				}
			}
			case TARGET -> {
				if (context.targetEntity() != null) {
					applyPush(origin, context.targetEntity());
				}
			}
			case NEARBY_PLAYERS -> {
				for (Player p : findEntities(context, Player.class, origin)) {
					applyPush(origin, p);
				}
			}
			case NEARBY_LIVING -> {
				for (LivingEntity living : findEntities(context, LivingEntity.class, origin)) {
					applyPush(origin, living);
				}
			}
		}
	}

	private <T extends Entity> List<T> findEntities(LuckyContext context, Class<T> type, Vec3 origin) {
		double rSq = radius * radius;
		AABB box = AABB.ofSize(origin, radius * 2.0, radius * 2.0, radius * 2.0);
		return context.level().getEntitiesOfClass(type, box, entity ->
				!entity.isSpectator()
						&& (!excludePlayer || entity != context.player())
						&& entity.distanceToSqr(origin) <= rSq
		);
	}

	private void applyPush(Vec3 origin, Entity entity) {
		Vec3 delta = entity.position().subtract(origin);
		Vec3 horiz = new Vec3(delta.x, 0.0, delta.z);
		if (horiz.lengthSqr() < 1e-6) {
			horiz = new Vec3(0.0, 0.0, 0.0);
		} else {
			horiz = horiz.normalize().scale(power);
		}
		entity.setDeltaMovement(entity.getDeltaMovement().add(horiz.x, upward * Math.max(0.5, power * 0.5), horiz.z));
		entity.syncVelocity = true;
	}
}
