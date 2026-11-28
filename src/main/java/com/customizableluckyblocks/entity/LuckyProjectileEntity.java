package com.customizableluckyblocks.entity;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

public class LuckyProjectileEntity extends ThrowableItemProjectile {
	private LuckyData luckyData = LuckyData.DEFAULT;
	private boolean triggerPoolOnImpact = false;
	private boolean potionStyle = false;
	private float damage = 0.0F;
	private @Nullable LuckyEffect impactEffect;
	private Optional<ParticleOptions> trailParticle = Optional.empty();

	public LuckyProjectileEntity(EntityType<? extends LuckyProjectileEntity> type, Level level) {
		super(type, level);
	}

	public LuckyProjectileEntity(LivingEntity owner, Level level, ItemStack stack) {
		super(ModEntities.LUCKY_PROJECTILE, owner, level, stack);
	}

	public LuckyProjectileEntity(double x, double y, double z, Level level, ItemStack stack) {
		super(ModEntities.LUCKY_PROJECTILE, x, y, z, level, stack);
	}

	@Override
	protected Item getDefaultItem() {
		return Items.SNOWBALL;
	}

	public void configurePool(LuckyData luckyData, boolean potionStyle) {
		this.luckyData = luckyData == null ? LuckyData.DEFAULT : luckyData;
		this.triggerPoolOnImpact = true;
		this.potionStyle = potionStyle;
	}

	public void configureImpact(
			@Nullable LuckyEffect impactEffect,
			@Nullable LuckyData poolData,
			float damage,
			Optional<ParticleOptions> trailParticle,
			boolean potionStyle
	) {
		this.impactEffect = impactEffect;
		if (poolData != null) {
			this.luckyData = poolData;
			this.triggerPoolOnImpact = true;
		} else {
			this.triggerPoolOnImpact = false;
		}
		this.damage = damage;
		this.trailParticle = trailParticle;
		this.potionStyle = potionStyle;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel serverLevel && trailParticle.isPresent()) {
			serverLevel.sendParticles(trailParticle.get(), getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.01);
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		super.onHitEntity(hitResult);
		if (damage > 0.0F && level() instanceof ServerLevel serverLevel) {
			hitResult.getEntity().hurtServer(serverLevel, damageSources().thrown(this, getOwner()), damage);
		}
	}

	@Override
	protected void onHit(HitResult hitResult) {
		super.onHit(hitResult);
		if (!(level() instanceof ServerLevel serverLevel)) {
			return;
		}

		BlockPos hitPos = BlockPos.containing(hitResult.getLocation());
		if (potionStyle) {
			serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
			serverLevel.sendParticles(
					new ItemParticleOption(ParticleTypes.ITEM, getItem().getItem()),
					getX(), getY(), getZ(),
					16, 0.25, 0.25, 0.25, 0.1
			);
		}

		Entity target = hitResult instanceof EntityHitResult ehr ? ehr.getEntity() : null;
		Player ownerPlayer = getOwner() instanceof Player p ? p : null;
		LuckyContext context = new LuckyContext(
				serverLevel,
				hitPos,
				Blocks.AIR.defaultBlockState(),
				ownerPlayer,
				getItem(),
				serverLevel.getRandom(),
				luckyData.luck(),
				0,
				target,
				LuckyTriggerSource.PROJECTILE_IMPACT
		);

		if (impactEffect != null) {
			impactEffect.execute(context);
		}
		if (triggerPoolOnImpact) {
			LuckySelector.triggerPool(luckyData.pool(), context);
		}

		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("lucky_data", LuckyData.CODEC, luckyData);
		output.putBoolean("trigger_pool", triggerPoolOnImpact);
		output.putBoolean("potion_style", potionStyle);
		output.putFloat("damage", damage);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.luckyData = input.read("lucky_data", LuckyData.CODEC).orElse(LuckyData.DEFAULT);
		this.triggerPoolOnImpact = input.getBooleanOr("trigger_pool", false);
		this.potionStyle = input.getBooleanOr("potion_style", false);
		this.damage = input.getFloatOr("damage", 0.0F);
	}
}
