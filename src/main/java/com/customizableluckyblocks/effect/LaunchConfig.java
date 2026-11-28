package com.customizableluckyblocks.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public record LaunchConfig(
		double minSpeed,
		double maxSpeed,
		double minPitchDeg,
		double maxPitchDeg,
		boolean aimFromPlayer,
		double inaccuracyDeg
) {
	public static final Codec<LaunchConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.DOUBLE.optionalFieldOf("min_speed", 0.35).forGetter(LaunchConfig::minSpeed),
			Codec.DOUBLE.optionalFieldOf("max_speed", 0.75).forGetter(LaunchConfig::maxSpeed),
			Codec.DOUBLE.optionalFieldOf("min_pitch_deg", 55.0).forGetter(LaunchConfig::minPitchDeg),
			Codec.DOUBLE.optionalFieldOf("max_pitch_deg", 85.0).forGetter(LaunchConfig::maxPitchDeg),
			Codec.BOOL.optionalFieldOf("aim_from_player", false).forGetter(LaunchConfig::aimFromPlayer),
			Codec.DOUBLE.optionalFieldOf("inaccuracy_deg", 0.0).forGetter(LaunchConfig::inaccuracyDeg)
	).apply(instance, LaunchConfig::new));

	public Vec3 sampleVelocity(LuckyContext context) {
		RandomSource random = context.random();
		double speed = sampleRange(random, minSpeed, maxSpeed);

		if (aimFromPlayer && context.player() != null) {
			double yawDeg = context.player().getYRot() + sampleRange(random, -inaccuracyDeg, inaccuracyDeg);
			double pitchDeg = context.player().getXRot() + sampleRange(random, -inaccuracyDeg, inaccuracyDeg);
			return directionFromYawPitch(yawDeg, pitchDeg).scale(speed);
		}

		double yawDeg = random.nextDouble() * 360.0;
		double pitchDeg = -sampleRange(random, minPitchDeg, maxPitchDeg);
		return directionFromYawPitch(yawDeg, pitchDeg).scale(speed);
	}

	public static Vec3 directionFromYawPitch(double yawDeg, double pitchDeg) {
		double yawRad = Math.toRadians(yawDeg);
		double pitchRad = Math.toRadians(pitchDeg);
		double cosPitch = Math.cos(pitchRad);
		double x = -Math.sin(yawRad) * cosPitch;
		double y = -Math.sin(pitchRad);
		double z = Math.cos(yawRad) * cosPitch;
		return new Vec3(x, y, z);
	}

	public static double sampleRange(RandomSource random, double min, double max) {
		if (max <= min) {
			return min;
		}
		return min + random.nextDouble() * (max - min);
	}
}
