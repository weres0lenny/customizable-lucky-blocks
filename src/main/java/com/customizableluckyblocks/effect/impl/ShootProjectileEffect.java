package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LaunchConfig;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.customizableluckyblocks.entity.LuckyProjectileEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public record ShootProjectileEffect(
		Item item,
		float speed,
		float inaccuracy,
		float damage,
		IntProvider count,
		Optional<ParticleOptions> trailParticle,
		Optional<LuckyEffect> impact,
		Optional<Identifier> pool,
		boolean potionStyle,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<ShootProjectileEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(ShootProjectileEffect::item),
			Codec.FLOAT.optionalFieldOf("speed", 1.5F).forGetter(ShootProjectileEffect::speed),
			Codec.FLOAT.optionalFieldOf("inaccuracy", 2.0F).forGetter(ShootProjectileEffect::inaccuracy),
			Codec.FLOAT.optionalFieldOf("damage", 2.0F).forGetter(ShootProjectileEffect::damage),
			IntProviders.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(1)).forGetter(ShootProjectileEffect::count),
			ParticlesEffect.PARTICLE_CODEC.optionalFieldOf("trail_particle").forGetter(ShootProjectileEffect::trailParticle),
			LuckyEffect.CODEC.optionalFieldOf("impact").forGetter(ShootProjectileEffect::impact),
			Identifier.CODEC.optionalFieldOf("pool").forGetter(ShootProjectileEffect::pool),
			Codec.BOOL.optionalFieldOf("potion_style", false).forGetter(ShootProjectileEffect::potionStyle),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.PLAYER).forGetter(ShootProjectileEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(ShootProjectileEffect::offset)
	).apply(instance, ShootProjectileEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SHOOT_PROJECTILE;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		int rolls = Math.clamp(count.sample(context.random()), 0, 64);
		Player player = context.player();

		for (int i = 0; i < rolls; i++) {
			ItemStack stack = new ItemStack(item);
			LuckyProjectileEntity projectile;
			Vec3 velocity;
			if (player != null) {
				projectile = new LuckyProjectileEntity(player, level, stack);
				double yaw = player.getYRot() + LaunchConfig.sampleRange(context.random(), -inaccuracy, inaccuracy);
				double pitch = player.getXRot() + LaunchConfig.sampleRange(context.random(), -inaccuracy, inaccuracy);
				velocity = LaunchConfig.directionFromYawPitch(yaw, pitch).scale(speed);
			} else {
				BlockPos origin = anchor.resolve(context, offset);
				projectile = new LuckyProjectileEntity(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, level, stack);
				velocity = new Vec3(0.0, speed, 0.0);
			}

			LuckyData poolData = pool.map(id -> new LuckyData(id, context.luck())).orElse(null);
			projectile.configureImpact(impact.orElse(null), poolData, damage, trailParticle, potionStyle);
			projectile.setDeltaMovement(velocity);
			level.addFreshEntity(projectile);
		}
	}
}
