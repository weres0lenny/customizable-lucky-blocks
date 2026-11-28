package com.customizableluckyblocks.gametest;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.api.LuckyEvents;
import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.block.ModBlocks;
import com.customizableluckyblocks.block.entity.LuckyBlockEntity;
import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.condition.impl.LuckRangeCondition;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.data.LuckyOutcome;
import com.customizableluckyblocks.data.LuckyPool;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.impl.AreaEffectAction;
import com.customizableluckyblocks.effect.impl.ConditionalEffect;
import com.customizableluckyblocks.effect.impl.DelayEffect;
import com.customizableluckyblocks.effect.impl.FillBlocksEffect;
import com.customizableluckyblocks.effect.impl.MobEffectAction;
import com.customizableluckyblocks.effect.impl.PlaceBlockEffect;
import com.customizableluckyblocks.effect.impl.RepeatEffect;
import com.customizableluckyblocks.effect.impl.RunOutcomeEffect;
import com.customizableluckyblocks.effect.impl.TeleportEffect;
import com.customizableluckyblocks.effect.impl.TriggerPoolEffect;
import com.customizableluckyblocks.entity.LuckyProjectileEntity;
import com.customizableluckyblocks.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

public class LuckyBlockGameTests {
	private static final List<String> BUILTIN_OUTCOMES = List.of(
			"diamond_jackpot",
			"treasure_chest_loot",
			"golden_feast",
			"friendly_companion",
			"lucky_pillar",
			"cake_party",
			"wandering_surprise",
			"speed_boost",
			"anvil_trap",
			"creeper_ambush",
			"tnt_surprise",
			"storm_strike"
	);

	private static final List<String> CLASSIC_KEY_OUTCOMES = List.of(
			"wooden_tools", "diamond_tools", "chest_dungeon", "romantic_rose", "random_jokes",
			"random_potions", "random_spawn_eggs", "enchanted_books", "mr_rainbow_sheep",
			"eggs_and_diamonds", "bob", "ghostly_horseman", "stacked_villager_pigs",
			"hero_villager_weaponsmith", "baby_player", "colorful_pole", "monster_apocalypse",
			"anvil_cage", "bedrock_problem", "lucky_choice", "wishing_well_treasure",
			"lucky_fort", "lucky_temple", "bouncing_castle", "giant_lucky_block_good",
			"heros_sword", "heros_potion", "evil_potion", "bow_and_arrows"
	);

	@GameTest
	public void datapackEntriesLoaded(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().getServer().reloadableRegistries().lookup();
		HolderLookup.RegistryLookup<LuckyPool> pools = registries.lookupOrThrow(ModRegistries.LUCKY_POOL_KEY);
		HolderLookup.RegistryLookup<LuckyOutcome> outcomes = registries.lookupOrThrow(ModRegistries.LUCKY_OUTCOME_KEY);

		helper.assertTrue(
				pools.get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, LuckyData.DEFAULT_POOL)).isPresent(),
				"Expected default lucky pool to be loaded"
		);

		for (String name : BUILTIN_OUTCOMES) {
			Identifier id = CustomizableLuckyBlocks.id(name);
			helper.assertTrue(
					outcomes.get(ResourceKey.create(ModRegistries.LUCKY_OUTCOME_KEY, id)).isPresent(),
					"Expected built-in outcome to be loaded: " + id
			);
		}
		helper.succeed();
	}

	@GameTest
	public void classicDatapackLoadedCleanly(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().getServer().reloadableRegistries().lookup();
		HolderLookup.RegistryLookup<LuckyPool> pools = registries.lookupOrThrow(ModRegistries.LUCKY_POOL_KEY);
		HolderLookup.RegistryLookup<LuckyOutcome> outcomes = registries.lookupOrThrow(ModRegistries.LUCKY_OUTCOME_KEY);

		for (String poolName : List.of("classic", "wish_treasure", "wish_potato", "wish_death", "giant_good", "giant_bad")) {
			Identifier poolId = Identifier.fromNamespaceAndPath("classic_lucky_blocks", poolName);
			helper.assertTrue(
					pools.get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, poolId)).isPresent(),
					"Expected classic pool to load: " + poolId
			);
		}

		helper.assertTrue(
				pools.get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, LuckyData.DEFAULT_POOL))
						.map(ref -> ref.value().excludeOutcomes().contains(CustomizableLuckyBlocks.id("diamond_jackpot")))
						.orElse(false),
				"Expected built-in classic_lucky_blocks override of default pool to be active by default"
		);

		long classicCount = outcomes.listElements()
				.filter(ref -> ref.key().identifier().getNamespace().equals("classic_lucky_blocks"))
				.count();
		helper.assertTrue(classicCount >= 110, "Expected at least 110 classic outcomes, found " + classicCount);

		for (String name : CLASSIC_KEY_OUTCOMES) {
			Identifier id = Identifier.fromNamespaceAndPath("classic_lucky_blocks", name);
			helper.assertTrue(
					outcomes.get(ResourceKey.create(ModRegistries.LUCKY_OUTCOME_KEY, id)).isPresent(),
					"Expected classic outcome to be loaded: " + id
			);
		}
		helper.succeed();
	}

	@GameTest
	public void cakePartyOutcomePlacesCake(GameTestHelper helper) {
		BlockPos relPos = new BlockPos(2, 2, 2);
		BlockPos absPos = helper.absolutePos(relPos);
		LuckyContext context = new LuckyContext(
				helper.getLevel(),
				absPos,
				Blocks.AIR.defaultBlockState(),
				null,
				ItemStack.EMPTY,
				helper.getLevel().getRandom(),
				0,
				0
		);

		boolean executed = LuckySelector.triggerOutcome(CustomizableLuckyBlocks.id("cake_party"), context);
		helper.assertTrue(executed, "Expected cake_party outcome to execute");
		helper.assertBlockPresent(Blocks.CAKE, relPos);
		helper.succeed();
	}

	@GameTest
	public void diamondJackpotOutcomeSpawnsDiamonds(GameTestHelper helper) {
		BlockPos relPos = new BlockPos(2, 2, 2);
		BlockPos absPos = helper.absolutePos(relPos);
		LuckyContext context = new LuckyContext(
				helper.getLevel(),
				absPos,
				Blocks.AIR.defaultBlockState(),
				null,
				ItemStack.EMPTY,
				helper.getLevel().getRandom(),
				0,
				0
		);

		boolean executed = LuckySelector.triggerOutcome(CustomizableLuckyBlocks.id("diamond_jackpot"), context);
		helper.assertTrue(executed, "Expected diamond_jackpot outcome to execute");

		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, relPos, 4.0);
		boolean hasDiamond = items.stream().anyMatch(entity -> entity.getItem().is(Items.DIAMOND));
		helper.assertTrue(hasDiamond, "Expected diamond_jackpot to spawn diamond item entities");
		helper.succeed();
	}

	@GameTest
	public void luckyBlockEntityPreservesDataAndTriggersOnBreak(GameTestHelper helper) {
		BlockPos relPos = new BlockPos(2, 2, 2);
		BlockPos absPos = helper.absolutePos(relPos);
		Identifier testPool = Identifier.fromNamespaceAndPath("customizable_lucky_blocks_test", "cake_test");
		LuckyData expectedData = new LuckyData(testPool, 25);

		helper.setBlock(relPos, ModBlocks.LUCKY_BLOCK);
		LuckyBlockEntity be = helper.getBlockEntity(relPos, LuckyBlockEntity.class);
		be.setLuckyData(expectedData);
		helper.assertTrue(expectedData.equals(be.getLuckyData()), "Expected LuckyBlockEntity to store LuckyData");

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.setPos(absPos.getX() + 0.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);

		boolean destroyed = player.gameMode.destroyBlock(absPos);
		helper.assertTrue(destroyed, "Expected survival mock player to destroy Lucky Block");
		helper.assertBlockPresent(Blocks.CAKE, relPos);
		helper.succeed();
	}

	@GameTest
	public void silkTouchDropsConfiguredLuckyBlockWithoutTriggering(GameTestHelper helper) {
		BlockPos relPos = new BlockPos(3, 2, 3);
		BlockPos absPos = helper.absolutePos(relPos);
		Identifier testPool = Identifier.fromNamespaceAndPath("customizable_lucky_blocks_test", "cake_test");
		LuckyData expectedData = new LuckyData(testPool, 42);

		helper.setBlock(relPos, ModBlocks.LUCKY_BLOCK);
		LuckyBlockEntity be = helper.getBlockEntity(relPos, LuckyBlockEntity.class);
		be.setLuckyData(expectedData);

		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		Holder<Enchantment> silkTouch = helper.getLevel().registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.SILK_TOUCH);
		pickaxe.enchant(silkTouch, 1);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
		player.setPos(absPos.getX() + 0.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);

		boolean destroyed = player.gameMode.destroyBlock(absPos);
		helper.assertTrue(destroyed, "Expected silk touch break to succeed");
		helper.assertBlockNotPresent(Blocks.CAKE, relPos);

		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, relPos, 4.0);
		boolean hasConfiguredDrop = drops.stream().anyMatch(entity -> {
			ItemStack stack = entity.getItem();
			return stack.is(ModBlocks.LUCKY_BLOCK.asItem())
					&& expectedData.equals(stack.get(ModDataComponents.LUCKY_DATA));
		});
		helper.assertTrue(hasConfiguredDrop, "Expected Silk Touch drop to preserve LuckyData component");
		helper.succeed();
	}

	@GameTest
	public void classicLootChestSignAndFallingBlockWork(GameTestHelper helper) {
		BlockPos chestRel = new BlockPos(1, 2, 1);
		BlockPos signRel = new BlockPos(4, 2, 1);
		BlockPos fallRel = new BlockPos(6, 2, 6);

		LuckyContext chestCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(chestRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "chest_dungeon"), chestCtx),
				"chest_dungeon should execute");
		helper.assertBlockPresent(Blocks.CHEST, chestRel);
		ChestBlockEntity chestBe = helper.getBlockEntity(chestRel, ChestBlockEntity.class);
		helper.assertTrue(chestBe.getLootTable() != null, "Chest should have dungeon loot table attached");

		LuckyContext bedrockCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(signRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "bedrock_problem"), bedrockCtx),
				"bedrock_problem should execute");
		helper.assertBlockPresent(Blocks.BEDROCK, signRel);
		helper.assertBlockPresent(Blocks.OAK_SIGN, signRel.above());
		SignBlockEntity signBe = helper.getBlockEntity(signRel.above(), SignBlockEntity.class);
		helper.assertTrue(
				signBe.getText(SignTextSlot.FRONT).getMessages(false).get(1).getString().contains("Well, there's"),
				"Sign should contain classic bedrock problem message"
		);

		LuckyContext fallCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(fallRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "falling_diamond_block"), fallCtx),
				"falling_diamond_block should execute");
		List<FallingBlockEntity> falling = helper.getEntities(EntityTypes.FALLING_BLOCK, fallRel.above(7), 3.0);
		helper.assertTrue(!falling.isEmpty(), "Expected FallingBlockEntity to spawn");

		helper.succeed();
	}

	@GameTest
	public void classicBobStackedPigsAndHeroVillagerWork(GameTestHelper helper) {
		BlockPos bobRel = new BlockPos(1, 2, 1);
		BlockPos stackRel = new BlockPos(4, 2, 1);
		BlockPos villagerRel = new BlockPos(6, 2, 4);

		LuckyContext bobCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(bobRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "bob"), bobCtx),
				"bob should execute");
		List<Zombie> zombies = helper.getEntities(EntityTypes.ZOMBIE, bobRel, 4.0);
		helper.assertTrue(zombies.stream().anyMatch(z ->
				z.getCustomName() != null && "Bob".equals(z.getCustomName().getString())
						&& z.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.DIAMOND_SWORD)
						&& z.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)
		), "Expected Bob zombie with enchanted diamond gear");

		LuckyContext stackCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(stackRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "stacked_villager_pigs"), stackCtx),
				"stacked_villager_pigs should execute");
		List<Pig> pigs = helper.getEntities(EntityTypes.PIG, stackRel, 10.0);
		List<Villager> nitwits = helper.getEntities(EntityTypes.VILLAGER, stackRel, 10.0);
		helper.assertTrue(pigs.size() >= 8 && !nitwits.isEmpty(), "Expected 8 stacked pigs and nitwit villager");

		LuckyContext heroCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(villagerRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		helper.assertTrue(LuckySelector.triggerOutcome(Identifier.fromNamespaceAndPath("classic_lucky_blocks", "hero_villager_weaponsmith"), heroCtx),
				"hero_villager_weaponsmith should execute");
		List<Villager> heroes = helper.getEntities(EntityTypes.VILLAGER, villagerRel, 3.0);
		helper.assertTrue(heroes.stream().anyMatch(v -> !v.getOffers().isEmpty()), "Expected Hero Villager with custom trades");

		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void redstoneTriggerAndDelayAndProjectileWork(GameTestHelper helper) {
		BlockPos luckyRel = new BlockPos(2, 2, 2);
		BlockPos redstoneRel = new BlockPos(3, 2, 2);
		Identifier testPool = Identifier.fromNamespaceAndPath("customizable_lucky_blocks_test", "cake_test");

		helper.setBlock(luckyRel, ModBlocks.LUCKY_BLOCK);
		helper.getBlockEntity(luckyRel, LuckyBlockEntity.class).setLuckyData(new LuckyData(testPool, 0));
		helper.setBlock(redstoneRel, Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.CAKE, luckyRel);

		BlockPos delayRel = new BlockPos(5, 2, 2);
		LuckyContext delayCtx = new LuckyContext(helper.getLevel(), helper.absolutePos(delayRel),
				Blocks.AIR.defaultBlockState(), null, ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0);
		new DelayEffect(ConstantInt.of(4), new PlaceBlockEffect(Blocks.EMERALD_BLOCK,
				com.customizableluckyblocks.effect.Anchor.BLOCK, BlockPos.ZERO, false)).execute(delayCtx);
		helper.assertBlockNotPresent(Blocks.EMERALD_BLOCK, delayRel);

		BlockPos hitRel = new BlockPos(4, 2, 5);
		helper.setBlock(hitRel, Blocks.STONE);
		BlockPos spawnRel = hitRel.above(2);
		BlockPos absSpawn = helper.absolutePos(spawnRel);
		LuckyProjectileEntity projectile = new LuckyProjectileEntity(
				absSpawn.getX() + 0.5, absSpawn.getY(), absSpawn.getZ() + 0.5,
				helper.getLevel(), new ItemStack(Items.SNOWBALL)
		);
		projectile.configurePool(new LuckyData(testPool, 0), true);
		projectile.setDeltaMovement(0.0, -0.8, 0.0);
		helper.getLevel().addFreshEntity(projectile);

		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.EMERALD_BLOCK, delayRel);
			helper.assertBlockPresent(Blocks.CAKE, hitRel.above());
		});
	}

	@GameTest
	public void flexibleEffectsEventsAndGiveCommandWork(GameTestHelper helper) throws Exception {
		BlockPos baseRel = new BlockPos(4, 2, 4);
		BlockPos baseAbs = helper.absolutePos(baseRel);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(baseAbs.getX() + 0.5, baseAbs.getY() + 0.2, baseAbs.getZ() + 0.5);

		LuckyContext ctx = new LuckyContext(
				helper.getLevel(), baseAbs, Blocks.AIR.defaultBlockState(), player, ItemStack.EMPTY,
				helper.getLevel().getRandom(), 30, 0, null, LuckyTriggerSource.COMMAND
		);

		// 1. ConditionalEffect branches to "then" when luck >= 20
		BlockPos condRel = new BlockPos(2, 2, 2);
		new ConditionalEffect(
				new LuckRangeCondition(Optional.of(20), Optional.empty()),
				new PlaceBlockEffect(Blocks.DIAMOND_BLOCK, Anchor.BLOCK, BlockPos.ZERO, false),
				Optional.of(new PlaceBlockEffect(Blocks.COAL_BLOCK, Anchor.BLOCK, BlockPos.ZERO, false))
		).execute(ctx.withPos(helper.absolutePos(condRel)));
		helper.assertBlockPresent(Blocks.DIAMOND_BLOCK, condRel);

		// 2. RepeatEffect + RunOutcomeEffect + TriggerPoolEffect target preservation
		BlockPos repeatRel = new BlockPos(3, 2, 2);
		new RepeatEffect(
				ConstantInt.of(2),
				ConstantInt.of(0),
				new PlaceBlockEffect(Blocks.GOLD_BLOCK, Anchor.BLOCK, BlockPos.ZERO, false)
		).execute(ctx.withPos(helper.absolutePos(repeatRel)));
		helper.assertBlockPresent(Blocks.GOLD_BLOCK, repeatRel);

		BlockPos runRel = new BlockPos(4, 2, 2);
		new RunOutcomeEffect(CustomizableLuckyBlocks.id("cake_party"), 0, Anchor.BLOCK, BlockPos.ZERO)
				.execute(ctx.withPos(helper.absolutePos(runRel)));
		helper.assertBlockPresent(Blocks.CAKE, runRel);

		// 3. AreaEffectAction applies effect to nearby pig as target
		Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(5, 2, 4));
		new AreaEffectAction(
				4.0, "nearby_living", true, 4, Anchor.BLOCK, BlockPos.ZERO,
				new MobEffectAction(MobEffects.GLOWING, 60, 0, false, false, 0.0, Anchor.TARGET, BlockPos.ZERO, Optional.empty(), false)
		).execute(ctx);
		helper.assertTrue(pig.hasEffect(MobEffects.GLOWING), "Expected AreaEffectAction to buff nearby pig via Anchor.TARGET");

		// 4. TeleportEffect moves player safely inside world bounds
		BlockPos tpRel = new BlockPos(6, 2, 6);
		BlockPos tpAbs = helper.absolutePos(tpRel);
		new TeleportEffect("player", Anchor.BLOCK, BlockPos.ZERO, false, 0.0)
				.execute(ctx.withPos(tpAbs));
		helper.assertTrue(player.blockPosition().distManhattan(tpAbs) <= 1, "Expected TeleportEffect to move player");

		// 5. TriggerPoolEffect preserves targetEntity
		BlockPos nestedRel = new BlockPos(2, 2, 5);
		new TriggerPoolEffect(Identifier.fromNamespaceAndPath("customizable_lucky_blocks_test", "cake_test"), 5, Anchor.BLOCK, BlockPos.ZERO)
				.execute(ctx.withTarget(pig).withPos(helper.absolutePos(nestedRel)));
		helper.assertBlockPresent(Blocks.CAKE, nestedRel);

		// 6. LuckyEvents lifecycle hooks: MODIFY_LUCK + BEFORE_EXECUTE + AFTER_EXECUTE (scoped strictly to cake_test)
		Identifier testPool = Identifier.fromNamespaceAndPath("customizable_lucky_blocks_test", "cake_test");
		AtomicBoolean sawAfter = new AtomicBoolean(false);
		AtomicInteger modifiedLuckSeen = new AtomicInteger(-999);
		LuckyEvents.MODIFY_LUCK.register((poolId, c, cur) -> testPool.equals(poolId) ? cur + 15 : cur);
		LuckyEvents.BEFORE_EXECUTE.register((poolId, outcomeId, outcome, c) -> {
			if (testPool.equals(poolId) && c.triggerSource() == LuckyTriggerSource.CUSTOM) {
				modifiedLuckSeen.set(c.luck());
				return true;
			}
			return true;
		});
		LuckyEvents.AFTER_EXECUTE.register((poolId, outcomeId, outcome, c, ok) -> {
			if (testPool.equals(poolId) && ok) {
				sawAfter.set(true);
			}
		});
		BlockPos evtRel = new BlockPos(7, 2, 5);
		helper.assertTrue(LuckySelector.triggerPool(testPool, new LuckyContext(
				helper.getLevel(), helper.absolutePos(evtRel), Blocks.AIR.defaultBlockState(), player,
				ItemStack.EMPTY, helper.getLevel().getRandom(), 10, 0
		)), "Expected test pool trigger with events to succeed");
		helper.assertTrue(modifiedLuckSeen.get() == 25, "Expected MODIFY_LUCK event to shift 10 -> 25, got " + modifiedLuckSeen.get());
		helper.assertTrue(sawAfter.get(), "Expected AFTER_EXECUTE event to fire");

		// 7. /luckyblock give gives configured Lucky Block
		var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
		var source = helper.getLevel().getServer().createCommandSourceStack()
				.withEntity(player)
				.withPosition(player.position());
		int given = dispatcher.execute("luckyblock give @s customizable_lucky_blocks:default 35 1", source);
		helper.assertTrue(given > 0, "Expected /luckyblock give to succeed");
		boolean hasLuckyBlock = false;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(ModBlocks.LUCKY_BLOCK.asItem())) {
				LuckyData d = stack.get(ModDataComponents.LUCKY_DATA);
				if (d != null && d.luck() == 35) {
					hasLuckyBlock = true;
					break;
				}
			}
		}
		helper.assertTrue(hasLuckyBlock, "Expected Lucky Block with luck +35 in inventory");
		helper.succeed();
	}

	@GameTest
	public void unbreakableBlocksAreProtectedFromPlaceAndFill(GameTestHelper helper) {
		BlockPos bedrockRel = new BlockPos(2, 2, 2);
		BlockPos stoneRel = new BlockPos(3, 2, 2);
		helper.setBlock(bedrockRel, Blocks.BEDROCK);
		helper.setBlock(stoneRel, Blocks.STONE);

		BlockPos bedrockAbs = helper.absolutePos(bedrockRel);
		BlockPos stoneAbs = helper.absolutePos(stoneRel);

		LuckyContext ctx = new LuckyContext(
				helper.getLevel(), bedrockAbs, Blocks.AIR.defaultBlockState(), null,
				ItemStack.EMPTY, helper.getLevel().getRandom(), 0, 0
		);

		// PlaceBlockEffect with replaceOnlyAir=false must still protect unbreakable blocks
		new PlaceBlockEffect(Blocks.GOLD_BLOCK, Anchor.BLOCK, BlockPos.ZERO, false).execute(ctx);
		helper.assertBlockPresent(Blocks.BEDROCK, bedrockRel);

		// FillBlocksEffect spanning both bedrock and stone must protect bedrock while replacing stone
		new FillBlocksEffect(Blocks.GOLD_BLOCK, BlockPos.ZERO, new BlockPos(1, 0, 0), Anchor.BLOCK, false, false)
				.execute(ctx);
		helper.assertBlockPresent(Blocks.BEDROCK, bedrockRel);
		helper.assertBlockPresent(Blocks.GOLD_BLOCK, stoneRel);
		helper.assertTrue(helper.getLevel().getBlockState(bedrockAbs).is(Blocks.BEDROCK), "Bedrock must remain intact");
		helper.assertTrue(helper.getLevel().getBlockState(stoneAbs).is(Blocks.GOLD_BLOCK), "Stone should be filled with Gold Block");
		helper.succeed();
	}
}
