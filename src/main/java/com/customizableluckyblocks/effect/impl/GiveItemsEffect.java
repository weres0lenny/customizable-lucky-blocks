package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LaunchConfig;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;

public record GiveItemsEffect(
		List<ItemEntry> items,
		Anchor anchor,
		BlockPos offset,
		double circleRadiusMin,
		double circleRadiusMax,
		Optional<LaunchConfig> launch,
		boolean splitRolls
) implements LuckyEffect {
	public record RandomEnchantments(
			IntProvider count,
			boolean stored,
			boolean includeCurses,
			boolean maxLevelOnly
	) {
		public static final Codec<RandomEnchantments> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				IntProviders.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(3)).forGetter(RandomEnchantments::count),
				Codec.BOOL.optionalFieldOf("stored", false).forGetter(RandomEnchantments::stored),
				Codec.BOOL.optionalFieldOf("include_curses", false).forGetter(RandomEnchantments::includeCurses),
				Codec.BOOL.optionalFieldOf("max_level_only", false).forGetter(RandomEnchantments::maxLevelOnly)
		).apply(instance, RandomEnchantments::new));
	}

	public record ItemEntry(
			Optional<Item> item,
			IntProvider count,
			Optional<DataComponentPatch> components,
			boolean randomPotion,
			Optional<RandomEnchantments> randomEnchantments,
			boolean randomSpawnEgg,
			boolean randomDyedColor,
			boolean playerHead,
			boolean splitRolls
	) {
		public static final Codec<ItemEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(ItemEntry::item),
				IntProviders.POSITIVE_CODEC.optionalFieldOf("count", ConstantInt.of(1)).forGetter(ItemEntry::count),
				DataComponentPatch.CODEC.optionalFieldOf("components").forGetter(ItemEntry::components),
				Codec.BOOL.optionalFieldOf("random_potion", false).forGetter(ItemEntry::randomPotion),
				RandomEnchantments.CODEC.optionalFieldOf("random_enchantments").forGetter(ItemEntry::randomEnchantments),
				Codec.BOOL.optionalFieldOf("random_spawn_egg", false).forGetter(ItemEntry::randomSpawnEgg),
				Codec.BOOL.optionalFieldOf("random_dyed_color", false).forGetter(ItemEntry::randomDyedColor),
				Codec.BOOL.optionalFieldOf("player_head", false).forGetter(ItemEntry::playerHead),
				Codec.BOOL.optionalFieldOf("split_rolls", false).forGetter(ItemEntry::splitRolls)
		).apply(instance, ItemEntry::new));

		public ItemEntry(Item item, IntProvider count) {
			this(Optional.of(item), count, Optional.empty(), false, Optional.empty(), false, false, false, false);
		}

		public ItemStack createSingleStack(LuckyContext context) {
			RandomSource random = context.random();
			Item resolvedItem = item.orElse(Items.AIR);
			if (randomSpawnEgg) {
				List<Item> eggs = BuiltInRegistries.ITEM.stream()
						.filter(it -> it instanceof SpawnEggItem)
						.toList();
				if (!eggs.isEmpty()) {
					resolvedItem = eggs.get(random.nextInt(eggs.size()));
				}
			}

			if (resolvedItem == Items.AIR) {
				CustomizableLuckyBlocks.LOGGER.warn("GiveItemsEffect item entry resolved to AIR without random_spawn_egg");
				return ItemStack.EMPTY;
			}

			ItemStack stack = new ItemStack(resolvedItem, 1);
			components.ifPresent(stack::applyComponentsAndValidate);

			if (randomPotion) {
				List<Holder.Reference<Potion>> usefulPotions = BuiltInRegistries.POTION.listElements()
						.filter(holder -> !holder.value().getEffects().isEmpty())
						.toList();
				if (!usefulPotions.isEmpty()) {
					Holder<Potion> picked = usefulPotions.get(random.nextInt(usefulPotions.size()));
					stack.set(DataComponents.POTION_CONTENTS, new PotionContents(picked));
				}
			}

			if (randomDyedColor) {
				stack.set(DataComponents.DYED_COLOR, new DyedItemColor(random.nextInt(0x1000000)));
			}

			if (playerHead && context.player() != null) {
				stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(context.player().getGameProfile()));
			}

			randomEnchantments.ifPresent(cfg -> applyRandomEnchantments(stack, cfg, context));
			return stack;
		}

		private static void applyRandomEnchantments(ItemStack stack, RandomEnchantments cfg, LuckyContext context) {
			RandomSource random = context.random();
			Registry<Enchantment> registry = context.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

			List<Holder.Reference<Enchantment>> candidates = new ArrayList<>();
			for (Holder.Reference<Enchantment> holder : registry.listElements().toList()) {
				if (!cfg.includeCurses() && holder.is(EnchantmentTags.CURSE)) {
					continue;
				}
				if (cfg.stored() || holder.value().canEnchant(stack)) {
					candidates.add(holder);
				}
			}
			if (candidates.isEmpty()) {
				return;
			}

			for (int i = candidates.size() - 1; i > 0; i--) {
				int j = random.nextInt(i + 1);
				Collections.swap(candidates, i, j);
			}

			int targetCount = Math.min(cfg.count().sample(random), candidates.size());
			List<Holder<Enchantment>> chosen = new ArrayList<>();
			ItemEnchantments.Mutable mutable = cfg.stored()
					? new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY))
					: null;

			for (Holder.Reference<Enchantment> candidate : candidates) {
				if (chosen.size() >= targetCount) {
					break;
				}
				boolean compatible = true;
				for (Holder<Enchantment> existing : chosen) {
					if (!Enchantment.areCompatible(existing, candidate)) {
						compatible = false;
						break;
					}
				}
				if (!compatible) {
					continue;
				}
				int maxLevel = Math.max(1, candidate.value().getMaxLevel());
				int level = cfg.maxLevelOnly() ? maxLevel : 1 + random.nextInt(maxLevel);
				if (mutable != null) {
					mutable.upgrade(candidate, level);
				} else {
					stack.enchant(candidate, level);
				}
				chosen.add(candidate);
			}

			if (mutable != null) {
				stack.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
			}
		}

		public boolean shouldSplitRolls() {
			return splitRolls || randomPotion || randomSpawnEgg || randomEnchantments.isPresent() || randomDyedColor;
		}
	}

	public static final MapCodec<GiveItemsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ItemEntry.CODEC.listOf().fieldOf("items").forGetter(GiveItemsEffect::items),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(GiveItemsEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(GiveItemsEffect::offset),
			Codec.doubleRange(0.0, 64.0).optionalFieldOf("circle_radius_min", 0.0).forGetter(GiveItemsEffect::circleRadiusMin),
			Codec.doubleRange(0.0, 64.0).optionalFieldOf("circle_radius_max", 0.0).forGetter(GiveItemsEffect::circleRadiusMax),
			LaunchConfig.CODEC.optionalFieldOf("launch").forGetter(GiveItemsEffect::launch),
			Codec.BOOL.optionalFieldOf("split_rolls", false).forGetter(GiveItemsEffect::splitRolls)
	).apply(instance, GiveItemsEffect::new));

	public GiveItemsEffect(List<ItemEntry> items, Anchor anchor, BlockPos offset) {
		this(items, anchor, offset, 0.0, 0.0, Optional.empty(), false);
	}

	public GiveItemsEffect {
		items = List.copyOf(items);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.GIVE_ITEMS;
	}

	@Override
	public void execute(LuckyContext context) {
		BlockPos targetPos = anchor.resolve(context, offset);
		RandomSource random = context.random();
		boolean customSpawn = launch.isPresent() || circleRadiusMax > 0.0 || circleRadiusMin > 0.0;

		for (ItemEntry entry : items) {
			int total = Math.clamp(entry.count().sample(random), 0, 512);
			if (total <= 0) {
				continue;
			}

			if (splitRolls || entry.shouldSplitRolls() || customSpawn) {
				int entityTotal = Math.min(total, 64);
				for (int i = 0; i < entityTotal; i++) {
					ItemStack stack = entry.createSingleStack(context);
					if (stack.isEmpty()) {
						continue;
					}
					spawnItemStack(context, targetPos, stack, customSpawn);
				}
			} else {
				ItemStack template = entry.createSingleStack(context);
				if (template.isEmpty()) {
					continue;
				}
				int maxStack = Math.max(1, template.getMaxStackSize());
				int remaining = total;
				while (remaining > 0) {
					int batch = Math.min(remaining, maxStack);
					Block.popResource(context.level(), targetPos, template.copyWithCount(batch));
					remaining -= batch;
				}
			}
		}
	}

	private void spawnItemStack(LuckyContext context, BlockPos targetPos, ItemStack stack, boolean customSpawn) {
		if (!customSpawn) {
			Block.popResource(context.level(), targetPos, stack);
			return;
		}
		RandomSource random = context.random();
		double r = LaunchConfig.sampleRange(random, circleRadiusMin, circleRadiusMax);
		double angle = random.nextDouble() * Math.PI * 2.0;
		double x = targetPos.getX() + 0.5 + Math.cos(angle) * r;
		double y = targetPos.getY() + 0.5;
		double z = targetPos.getZ() + 0.5 + Math.sin(angle) * r;

		ItemEntity entity = new ItemEntity(context.level(), x, y, z, stack);
		entity.setDefaultPickUpDelay();
		launch.ifPresent(cfg -> entity.setDeltaMovement(cfg.sampleVelocity(context)));
		context.level().addFreshEntity(entity);
	}
}
