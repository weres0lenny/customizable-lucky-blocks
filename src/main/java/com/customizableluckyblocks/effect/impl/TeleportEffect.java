package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Safely teleports the triggering player or target entity within world bounds and world border.
 */
public record TeleportEffect(
		String target,
		Anchor anchor,
		BlockPos offset,
		boolean relative,
		double safeSpread
) implements LuckyEffect {
	public static final MapCodec<TeleportEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("target", "player").forGetter(TeleportEffect::target),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(TeleportEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(TeleportEffect::offset),
			Codec.BOOL.optionalFieldOf("relative", false).forGetter(TeleportEffect::relative),
			Codec.doubleRange(0.0, 32.0).optionalFieldOf("safe_spread", 0.0).forGetter(TeleportEffect::safeSpread)
	).apply(instance, TeleportEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.TELEPORT;
	}

	@Override
	public void execute(LuckyContext context) {
		Entity subject = "target".equalsIgnoreCase(target) ? context.targetEntity() : context.player();
		if (subject == null || !subject.isAlive()) {
			return;
		}
		ServerLevel level = context.level();

		Vec3 destVec = relative
				? subject.position().add(offset.getX(), offset.getY(), offset.getZ())
				: Vec3.atBottomCenterOf(anchor.resolve(context, offset));

		if (safeSpread > 0.0) {
			Vec3 safe = findSafeSpot(level, destVec, safeSpread, context.random());
			if (safe == null) {
				return;
			}
			destVec = safe;
		}

		BlockPos checkPos = BlockPos.containing(destVec);
		if (!level.isInWorldBounds(checkPos) || !level.getWorldBorder().isWithinBounds(checkPos)) {
			return;
		}

		subject.teleportTo(level, destVec.x, destVec.y, destVec.z, Set.of(), subject.getYRot(), subject.getXRot(), false);
	}

	private static Vec3 findSafeSpot(ServerLevel level, Vec3 base, double spread, RandomSource random) {
		int range = Math.max(1, (int) Math.round(spread));
		BlockPos origin = BlockPos.containing(base);
		for (int attempt = 0; attempt < 16; attempt++) {
			int dx = attempt == 0 ? 0 : random.nextInt(range * 2 + 1) - range;
			int dz = attempt == 0 ? 0 : random.nextInt(range * 2 + 1) - range;
			for (int dy = 3; dy >= -3; dy--) {
				BlockPos candidate = origin.offset(dx, dy, dz);
				if (!level.isInWorldBounds(candidate) || !level.isInWorldBounds(candidate.above()) || !level.getWorldBorder().isWithinBounds(candidate)) {
					continue;
				}
				if (level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
						&& level.getBlockState(candidate.above()).getCollisionShape(level, candidate.above()).isEmpty()
						&& !level.getBlockState(candidate.below()).getCollisionShape(level, candidate.below()).isEmpty()) {
					return Vec3.atBottomCenterOf(candidate);
				}
			}
		}
		return null;
	}
}
