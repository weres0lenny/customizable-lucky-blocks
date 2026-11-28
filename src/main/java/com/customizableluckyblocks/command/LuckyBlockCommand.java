package com.customizableluckyblocks.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.data.LuckyData;
import com.customizableluckyblocks.data.LuckyOutcome;
import com.customizableluckyblocks.data.LuckyPool;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.item.LuckyBlockItem;
import com.customizableluckyblocks.registry.ModRegistries;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class LuckyBlockCommand {
	private static final SuggestionProvider<CommandSourceStack> POOL_SUGGESTIONS = (context, builder) -> {
		HolderLookup.Provider registries = context.getSource().getServer().reloadableRegistries().lookup();
		Set<Identifier> poolIds = collectAllPoolIds(registries);
		return SharedSuggestionProvider.suggestResource(poolIds, builder);
	};

	private static final SuggestionProvider<CommandSourceStack> OUTCOME_SUGGESTIONS = (context, builder) -> {
		HolderLookup.Provider registries = context.getSource().getServer().reloadableRegistries().lookup();
		Set<Identifier> outcomeIds = new LinkedHashSet<>(LuckySelector.loadOutcomeMap(registries).keySet());
		return SharedSuggestionProvider.suggestResource(outcomeIds, builder);
	};

	private LuckyBlockCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
				dispatcher.register(literal("luckyblock")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(literal("list")
								.then(literal("pools")
										.executes(LuckyBlockCommand::listPools))
								.then(literal("outcomes")
										.executes(ctx -> listOutcomes(ctx, null))
										.then(argument("pool", IdentifierArgument.id())
												.suggests(POOL_SUGGESTIONS)
												.executes(ctx -> listOutcomes(ctx, IdentifierArgument.getId(ctx, "pool"))))))
						.then(literal("trigger")
								.then(argument("pool", IdentifierArgument.id())
										.suggests(POOL_SUGGESTIONS)
										.executes(ctx -> triggerPool(ctx, IdentifierArgument.getId(ctx, "pool"), 0))
										.then(argument("luck", IntegerArgumentType.integer(LuckyData.MIN_LUCK, LuckyData.MAX_LUCK))
												.executes(ctx -> triggerPool(
														ctx,
														IdentifierArgument.getId(ctx, "pool"),
														IntegerArgumentType.getInteger(ctx, "luck")
												)))))
						.then(literal("run")
								.then(argument("outcome", IdentifierArgument.id())
										.suggests(OUTCOME_SUGGESTIONS)
										.executes(ctx -> runOutcome(ctx, IdentifierArgument.getId(ctx, "outcome")))))
						.then(literal("give")
								.then(argument("targets", EntityArgument.players())
										.executes(ctx -> giveLuckyBlocks(ctx, LuckyData.DEFAULT_POOL, 0, 1))
										.then(argument("pool", IdentifierArgument.id())
												.suggests(POOL_SUGGESTIONS)
												.executes(ctx -> giveLuckyBlocks(ctx, IdentifierArgument.getId(ctx, "pool"), 0, 1))
												.then(argument("luck", IntegerArgumentType.integer(LuckyData.MIN_LUCK, LuckyData.MAX_LUCK))
														.executes(ctx -> giveLuckyBlocks(
																ctx,
																IdentifierArgument.getId(ctx, "pool"),
																IntegerArgumentType.getInteger(ctx, "luck"),
																1
														))
														.then(argument("count", IntegerArgumentType.integer(1, 64))
																.executes(ctx -> giveLuckyBlocks(
																		ctx,
																		IdentifierArgument.getId(ctx, "pool"),
																		IntegerArgumentType.getInteger(ctx, "luck"),
																		IntegerArgumentType.getInteger(ctx, "count")
																))))))))
		);
	}

	private static int listPools(CommandContext<CommandSourceStack> ctx) {
		HolderLookup.Provider registries = ctx.getSource().getServer().reloadableRegistries().lookup();
		List<Identifier> pools = collectAllPoolIds(registries).stream()
				.sorted(Comparator.comparing(Identifier::toString))
				.toList();
		ctx.getSource().sendSuccess(() -> Component.literal("Lucky pools (" + pools.size() + "): "
				+ String.join(", ", pools.stream().map(Identifier::toString).toList())), false);
		return pools.size();
	}

	private static int listOutcomes(CommandContext<CommandSourceStack> ctx, Identifier poolFilter) {
		HolderLookup.Provider registries = ctx.getSource().getServer().reloadableRegistries().lookup();
		Map<Identifier, LuckyOutcome> allOutcomes = LuckySelector.loadOutcomeMap(registries);

		List<String> matching;
		if (poolFilter == null) {
			matching = allOutcomes.keySet().stream()
					.map(Identifier::toString)
					.sorted()
					.toList();
			ctx.getSource().sendSuccess(() -> Component.literal("Lucky outcomes (" + matching.size() + "): "
					+ String.join(", ", matching)), false);
		} else {
			LuckyPool pool = registries.lookup(ModRegistries.LUCKY_POOL_KEY)
					.flatMap(lookup -> lookup.get(net.minecraft.resources.ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, poolFilter)))
					.map(net.minecraft.core.Holder::value)
					.orElse(LuckyPool.DEFAULT);
			List<LuckySelector.OutcomeEntry> entries = allOutcomes.entrySet().stream()
					.map(e -> new LuckySelector.OutcomeEntry(e.getKey(), e.getValue()))
					.toList();
			Set<Identifier> effectivePools = LuckySelector.resolveEffectivePoolIds(poolFilter, registries);
			Set<Identifier> inheritedIncludes = LuckySelector.collectInheritedIncludes(poolFilter, effectivePools, registries);
			matching = LuckySelector.collectCandidates(poolFilter, pool, entries, pool.defaultLuck(), null, effectivePools, inheritedIncludes).stream()
					.map(c -> c.id() + " (w=" + c.outcome().weight() + ", luck=" + c.outcome().luck() + ")")
					.sorted()
					.toList();
			ctx.getSource().sendSuccess(() -> Component.literal("Pool " + poolFilter + " outcomes (" + matching.size() + "): "
					+ String.join(", ", matching)), false);
		}
		return matching.size();
	}

	private static int triggerPool(CommandContext<CommandSourceStack> ctx, Identifier poolId, int luck) {
		CommandSourceStack source = ctx.getSource();
		ServerLevel level = source.getLevel();
		BlockPos pos = BlockPos.containing(source.getPosition());
		ServerPlayer player = source.getPlayer();

		LuckyContext luckyContext = new LuckyContext(
				level,
				pos,
				Blocks.AIR.defaultBlockState(),
				player,
				ItemStack.EMPTY,
				level.getRandom(),
				luck,
				0,
				null,
				LuckyTriggerSource.COMMAND
		);

		if (LuckySelector.triggerPool(poolId, luckyContext)) {
			source.sendSuccess(() -> Component.literal("Triggered lucky pool " + poolId + " (luck " + luck + ")"), true);
			return 1;
		}
		source.sendFailure(Component.literal("No eligible outcomes found in pool " + poolId));
		return 0;
	}

	private static int runOutcome(CommandContext<CommandSourceStack> ctx, Identifier outcomeId) {
		CommandSourceStack source = ctx.getSource();
		ServerLevel level = source.getLevel();
		BlockPos pos = BlockPos.containing(source.getPosition());
		ServerPlayer player = source.getPlayer();

		LuckyContext luckyContext = new LuckyContext(
				level,
				pos,
				Blocks.AIR.defaultBlockState(),
				player,
				ItemStack.EMPTY,
				level.getRandom(),
				0,
				0,
				null,
				LuckyTriggerSource.COMMAND
		);

		if (LuckySelector.triggerOutcome(outcomeId, luckyContext)) {
			source.sendSuccess(() -> Component.literal("Executed lucky outcome " + outcomeId), true);
			return 1;
		}
		source.sendFailure(Component.literal("Unknown lucky outcome: " + outcomeId));
		return 0;
	}

	private static int giveLuckyBlocks(
			CommandContext<CommandSourceStack> ctx,
			Identifier poolId,
			int luck,
			int count
	) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
		LuckyData data = new LuckyData(poolId, luck);
		for (ServerPlayer target : targets) {
			ItemStack template = LuckyBlockItem.createStack(data, 1);
			int maxStack = Math.max(1, template.getMaxStackSize());
			int remaining = count;
			while (remaining > 0) {
				int batch = Math.min(remaining, maxStack);
				ItemStack stack = template.copyWithCount(batch);
				if (!target.getInventory().add(stack)) {
					target.drop(stack, false, Prediction.SERVER_ONLY);
				}
				remaining -= batch;
			}
		}
		ctx.getSource().sendSuccess(() -> Component.literal(
				"Gave " + count + " lucky block(s) [pool=" + poolId + ", luck=" + luck + "] to " + targets.size() + " player(s)"
		), true);
		return targets.size();
	}

	private static Set<Identifier> collectAllPoolIds(HolderLookup.Provider registries) {
		Set<Identifier> poolIds = new LinkedHashSet<>();
		poolIds.add(LuckyData.DEFAULT_POOL);
		registries.lookup(ModRegistries.LUCKY_POOL_KEY).ifPresent(lookup ->
				lookup.listElements().forEach(holder -> poolIds.add(holder.key().identifier()))
		);
		LuckySelector.loadOutcomeMap(registries).values().forEach(outcome -> poolIds.addAll(outcome.pools()));
		return poolIds;
	}
}
