package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LaunchConfig;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;

public record SpawnEntityEffect(
		EntityType<?> entity,
		IntProvider count,
		PlacementOptions placement,
		EntityTraits traits
) implements LuckyEffect {
	public record VillagerTradeEntry(
			Item buyItem,
			IntProvider buyCount,
			GiveItemsEffect.ItemEntry sell,
			int maxUses
	) {
		public static final Codec<VillagerTradeEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BuiltInRegistries.ITEM.byNameCodec().fieldOf("buy_item").forGetter(VillagerTradeEntry::buyItem),
				IntProviders.POSITIVE_CODEC.optionalFieldOf("buy_count", ConstantInt.of(1)).forGetter(VillagerTradeEntry::buyCount),
				GiveItemsEffect.ItemEntry.CODEC.fieldOf("sell").forGetter(VillagerTradeEntry::sell),
				Codec.INT.optionalFieldOf("max_uses", 1).forGetter(VillagerTradeEntry::maxUses)
		).apply(instance, VillagerTradeEntry::new));
	}

	public record VillagerSetup(
			Identifier profession,
			Identifier villagerType,
			int level,
			List<VillagerTradeEntry> trades
	) {
		public static final Codec<VillagerSetup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Identifier.CODEC.fieldOf("profession").forGetter(VillagerSetup::profession),
				Identifier.CODEC.optionalFieldOf("villager_type", Identifier.withDefaultNamespace("jungle"))
						.forGetter(VillagerSetup::villagerType),
				Codec.intRange(1, 5).optionalFieldOf("level", 3).forGetter(VillagerSetup::level),
				VillagerTradeEntry.CODEC.listOf().optionalFieldOf("trades", List.of()).forGetter(VillagerSetup::trades)
		).apply(instance, VillagerSetup::new));
	}

	public record PlacementOptions(
			Anchor anchor,
			BlockPos offset,
			double spread,
			double circleRadiusMin,
			double circleRadiusMax,
			Optional<LaunchConfig> launch,
			boolean rotateWithPlayer,
			boolean facePlayer
	) {
		public static final MapCodec<PlacementOptions> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(PlacementOptions::anchor),
				BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(PlacementOptions::offset),
				Codec.doubleRange(0.0, 32.0).optionalFieldOf("spread", 0.5).forGetter(PlacementOptions::spread),
				Codec.doubleRange(0.0, 64.0).optionalFieldOf("circle_radius_min", 0.0).forGetter(PlacementOptions::circleRadiusMin),
				Codec.doubleRange(0.0, 64.0).optionalFieldOf("circle_radius_max", 0.0).forGetter(PlacementOptions::circleRadiusMax),
				LaunchConfig.CODEC.optionalFieldOf("launch").forGetter(PlacementOptions::launch),
				Codec.BOOL.optionalFieldOf("rotate_with_player", false).forGetter(PlacementOptions::rotateWithPlayer),
				Codec.BOOL.optionalFieldOf("face_player", false).forGetter(PlacementOptions::facePlayer)
		).apply(instance, PlacementOptions::new));
	}

	public record EntityTraits(
			Optional<Component> customName,
			boolean glowing,
			boolean customNameVisible,
			Optional<CompoundTag> nbt,
			boolean tameToPlayer,
			boolean sitting,
			boolean randomSheepColor,
			boolean randomCollarColor,
			Optional<Integer> slimeSize,
			Optional<Integer> fuse,
			boolean randomFirework,
			Map<EquipmentSlot, GiveItemsEffect.ItemEntry> equipment,
			Optional<Float> dropChance,
			Optional<VillagerSetup> villagerSetup
	) {
		public static final MapCodec<EntityTraits> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				ComponentSerialization.CODEC.optionalFieldOf("custom_name").forGetter(EntityTraits::customName),
				Codec.BOOL.optionalFieldOf("glowing", false).forGetter(EntityTraits::glowing),
				Codec.BOOL.optionalFieldOf("custom_name_visible", false).forGetter(EntityTraits::customNameVisible),
				CompoundTag.CODEC.optionalFieldOf("nbt").forGetter(EntityTraits::nbt),
				Codec.BOOL.optionalFieldOf("tame_to_player", false).forGetter(EntityTraits::tameToPlayer),
				Codec.BOOL.optionalFieldOf("sitting", false).forGetter(EntityTraits::sitting),
				Codec.BOOL.optionalFieldOf("random_sheep_color", false).forGetter(EntityTraits::randomSheepColor),
				Codec.BOOL.optionalFieldOf("random_collar_color", false).forGetter(EntityTraits::randomCollarColor),
				Codec.intRange(1, 100).optionalFieldOf("slime_size").forGetter(EntityTraits::slimeSize),
				Codec.intRange(0, 1200).optionalFieldOf("fuse").forGetter(EntityTraits::fuse),
				Codec.BOOL.optionalFieldOf("random_firework", false).forGetter(EntityTraits::randomFirework),
				Codec.unboundedMap(EquipmentSlot.CODEC, GiveItemsEffect.ItemEntry.CODEC)
						.optionalFieldOf("equipment", Map.of())
						.forGetter(EntityTraits::equipment),
				Codec.floatRange(0.0F, 2.0F).optionalFieldOf("drop_chance").forGetter(EntityTraits::dropChance),
				VillagerSetup.CODEC.optionalFieldOf("villager_setup").forGetter(EntityTraits::villagerSetup)
		).apply(instance, EntityTraits::new));

		public EntityTraits {
			equipment = Map.copyOf(equipment);
		}
	}

	public static final MapCodec<SpawnEntityEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(SpawnEntityEffect::entity),
			IntProviders.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(1)).forGetter(SpawnEntityEffect::count),
			PlacementOptions.MAP_CODEC.forGetter(SpawnEntityEffect::placement),
			EntityTraits.MAP_CODEC.forGetter(SpawnEntityEffect::traits)
	).apply(instance, SpawnEntityEffect::new));

	public SpawnEntityEffect(
			EntityType<?> entity,
			IntProvider count,
			Anchor anchor,
			BlockPos offset,
			double spread,
			Optional<Component> customName,
			boolean glowing
	) {
		this(
				entity,
				count,
				new PlacementOptions(anchor, offset, spread, 0.0, 0.0, Optional.empty(), false, false),
				new EntityTraits(customName, glowing, false, Optional.empty(), false, false, false, false,
						Optional.empty(), Optional.empty(), false, Map.of(), Optional.empty(), Optional.empty())
		);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SPAWN_ENTITY;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		RandomSource random = context.random();
		Rotation rotation = placement.rotateWithPlayer() ? context.horizontalRotation() : Rotation.NONE;
		BlockPos resolvedOffset = placement.rotateWithPlayer()
				? LuckyContext.rotateOffset(placement.offset(), rotation)
				: placement.offset();
		BlockPos basePos = context.anchorPos(placement.anchor()).offset(resolvedOffset);

		int spawnCount = Math.clamp(count.sample(random), 0, 64);
		float yaw = placement.facePlayer() && context.player() != null ? context.player().getYRot() + 180.0F : 0.0F;

		for (int i = 0; i < spawnCount; i++) {
			double x;
			double y = basePos.getY();
			double z;
			if (placement.circleRadiusMax() > 0.0 || placement.circleRadiusMin() > 0.0) {
				double radius = LaunchConfig.sampleRange(random, placement.circleRadiusMin(), placement.circleRadiusMax());
				double angle = random.nextDouble() * Math.PI * 2.0;
				x = basePos.getX() + 0.5 + Math.cos(angle) * radius;
				z = basePos.getZ() + 0.5 + Math.sin(angle) * radius;
			} else {
				double dx = placement.spread() > 0.0 ? (random.nextDouble() - 0.5) * 2.0 * placement.spread() : 0.0;
				double dz = placement.spread() > 0.0 ? (random.nextDouble() - 0.5) * 2.0 * placement.spread() : 0.0;
				x = basePos.getX() + 0.5 + dx;
				z = basePos.getZ() + 0.5 + dz;
			}

			if (traits.randomFirework() || (entity == EntityTypes.FIREWORK_ROCKET && traits.nbt().isEmpty())) {
				ItemStack fwStack = createRandomFireworkStack(random);
				FireworkRocketEntity rocket = new FireworkRocketEntity(level, x, y + 0.5, z, fwStack);
				configureCommon(rocket, context, x, y + 0.5, z, yaw);
				level.addFreshEntity(rocket);
				continue;
			}

			if (traits.nbt().isPresent()) {
				CompoundTag tag = traits.nbt().get().copy();
				Entity loaded = EntityType.loadEntityRecursive(
						entity,
						TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag),
						level,
						EntitySpawnReason.TRIGGERED,
						e -> e
				);
				if (loaded != null) {
					snapHierarchy(loaded, x, y, z, yaw);
					configureCommon(loaded, context, x, y, z, yaw);
					level.addFreshEntityWithPassengers(loaded);
				}
				continue;
			}

			if (traits.villagerSetup().isPresent() || !traits.equipment().isEmpty()) {
				Entity created = entity.create(level, EntitySpawnReason.TRIGGERED);
				if (created != null) {
					configureCommon(created, context, x, y, z, yaw);
					level.addFreshEntityWithPassengers(created);
				}
				continue;
			}

			entity.spawn(level, spawned -> configureCommon(spawned, context, x, y, z, yaw),
					basePos, EntitySpawnReason.TRIGGERED, false, false);
		}
	}

	private static void snapHierarchy(Entity entity, double x, double y, double z, float yaw) {
		entity.snapTo(x, y, z, yaw, 0.0F);
		for (Entity passenger : entity.getPassengers()) {
			snapHierarchy(passenger, x, y, z, yaw);
		}
	}

	private void configureCommon(Entity spawned, LuckyContext context, double x, double y, double z, float yaw) {
		RandomSource random = context.random();
		spawned.snapTo(x, y, z, yaw, 0.0F);
		if (placement.facePlayer() && spawned instanceof LivingEntity living) {
			living.setYHeadRot(yaw);
			living.setYBodyRot(yaw);
		}

		traits.customName().ifPresent(name -> spawned.setCustomName(resolvePlayerPlaceholder(name, context)));
		if (traits.customNameVisible()) {
			spawned.setCustomNameVisible(true);
		}
		if (traits.glowing()) {
			spawned.setGlowingTag(true);
		}

		placement.launch().ifPresent(cfg -> spawned.setDeltaMovement(cfg.sampleVelocity(context)));

		if (traits.tameToPlayer() && context.player() != null) {
			if (spawned instanceof TamableAnimal tamable) {
				tamable.tame(context.player());
				if (traits.sitting()) {
					tamable.setOrderedToSit(true);
				}
			} else if (spawned instanceof AbstractHorse horse) {
				horse.tameWithName(context.player());
			}
		}

		if (traits.randomSheepColor() && spawned instanceof Sheep sheep) {
			DyeColor[] colors = DyeColor.values();
			sheep.setColor(colors[random.nextInt(colors.length)]);
		}

		if (traits.randomCollarColor()) {
			DyeColor[] colors = DyeColor.values();
			DyeColor color = colors[random.nextInt(colors.length)];
			if (spawned instanceof Wolf) {
				spawned.setComponent(DataComponents.WOLF_COLLAR, color);
			} else if (spawned instanceof Cat) {
				spawned.setComponent(DataComponents.CAT_COLLAR, color);
			}
		}

		if (traits.slimeSize().isPresent() && spawned instanceof Slime slime) {
			slime.setSize(traits.slimeSize().get(), true);
		}

		if (traits.fuse().isPresent() && spawned instanceof PrimedTnt tnt) {
			tnt.setFuse(traits.fuse().get());
		}

		if (!traits.equipment().isEmpty() && spawned instanceof LivingEntity living) {
			for (Map.Entry<EquipmentSlot, GiveItemsEffect.ItemEntry> entry : traits.equipment().entrySet()) {
				ItemStack stack = entry.getValue().createSingleStack(context);
				if (!stack.isEmpty()) {
					living.setItemSlot(entry.getKey(), stack);
					if (traits.dropChance().isPresent() && living instanceof Mob mob) {
						mob.setDropChance(entry.getKey(), traits.dropChance().get());
					}
				}
			}
		}

		traits.villagerSetup().ifPresent(setup -> {
			if (spawned instanceof Villager villager) {
				applyVillagerSetup(villager, setup, context);
			}
		});

		if (spawned instanceof Rabbit && traits.nbt().isPresent() && traits.nbt().get().contains("RabbitType")) {
			int rabbitId = traits.nbt().get().getIntOr("RabbitType", 0);
			spawned.setComponent(DataComponents.RABBIT_VARIANT, Rabbit.Variant.byId(rabbitId));
		}
	}

	private static Component resolvePlayerPlaceholder(Component component, LuckyContext context) {
		String playerName = context.player() != null ? context.player().getName().getString() : "Player";
		String raw = component.getString();
		if (raw.contains("{player}")) {
			return Component.literal(raw.replace("{player}", playerName)).withStyle(component.getStyle());
		}
		return component;
	}

	private static void applyVillagerSetup(Villager villager, VillagerSetup setup, LuckyContext context) {
		var access = context.level().registryAccess();
		Holder.Reference<VillagerProfession> profession = access.lookupOrThrow(Registries.VILLAGER_PROFESSION)
				.getOrThrow(ResourceKey.create(Registries.VILLAGER_PROFESSION, setup.profession()));
		Holder.Reference<VillagerType> type = access.lookupOrThrow(Registries.VILLAGER_TYPE)
				.getOrThrow(ResourceKey.create(Registries.VILLAGER_TYPE, setup.villagerType()));

		villager.setVillagerData(villager.getVillagerData()
				.withType(type)
				.withProfession(profession)
				.withLevel(setup.level()));
		villager.setVillagerDataFinalized(true);

		MerchantOffers offers = new MerchantOffers();
		for (VillagerTradeEntry trade : setup.trades()) {
			int buyCount = trade.buyCount().sample(context.random());
			ItemStack sellStack = trade.sell().createSingleStack(context);
			if (!sellStack.isEmpty()) {
				offers.add(new MerchantOffer(
						new ItemCost(trade.buyItem(), buyCount),
						sellStack,
						trade.maxUses(),
						1,
						0.05F
				));
			}
		}
		villager.setOffers(offers);
	}

	private static ItemStack createRandomFireworkStack(RandomSource random) {
		FireworkExplosion.Shape[] shapes = FireworkExplosion.Shape.values();
		FireworkExplosion.Shape shape = shapes[random.nextInt(shapes.length)];
		DyeColor[] colors = DyeColor.values();
		int c1 = colors[random.nextInt(colors.length)].getFireworkColor();
		int c2 = colors[random.nextInt(colors.length)].getFireworkColor();
		FireworkExplosion explosion = new FireworkExplosion(
				shape,
				IntList.of(c1, c2),
				IntList.of(colors[random.nextInt(colors.length)].getFireworkColor()),
				random.nextBoolean(),
				random.nextBoolean()
		);
		ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
		stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));
		return stack;
	}
}
