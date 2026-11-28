package com.customizableluckyblocks.entity;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final ResourceKey<EntityType<?>> LUCKY_PROJECTILE_KEY = ResourceKey.create(
			Registries.ENTITY_TYPE,
			CustomizableLuckyBlocks.id("lucky_projectile")
	);

	public static final EntityType<LuckyProjectileEntity> LUCKY_PROJECTILE = register(
			LUCKY_PROJECTILE_KEY,
			EntityType.Builder.<LuckyProjectileEntity>of(LuckyProjectileEntity::new, MobCategory.MISC)
					.sized(0.25F, 0.25F)
					.clientTrackingRange(4)
					.updateInterval(10)
	);

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void initialize() {
	}
}
