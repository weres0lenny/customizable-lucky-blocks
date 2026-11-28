package com.customizableluckyblocks.data;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.api.LuckyEvents;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.registry.ModRegistries;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

public final class LuckySelector {
	private static final double MAX_LOG_SCALE = 4.0;
	private static final int MAX_INHERITED_POOLS = 32;

	public record OutcomeEntry(Identifier id, LuckyOutcome outcome) {
	}

	public record WeightedCandidate(Identifier id, LuckyOutcome outcome, double effectiveWeight) {
	}

	private LuckySelector() {
	}

	public static List<WeightedCandidate> collectCandidates(
			Identifier poolId,
			LuckyPool pool,
			Collection<OutcomeEntry> allOutcomes,
			int effectiveLuck
	) {
		return collectCandidates(poolId, pool, allOutcomes, effectiveLuck, null, Set.of(poolId), Set.of());
	}

	public static List<WeightedCandidate> collectCandidates(
			Identifier poolId,
			LuckyPool pool,
			Collection<OutcomeEntry> allOutcomes,
			int effectiveLuck,
			@Nullable LuckyContext context
	) {
		return collectCandidates(poolId, pool, allOutcomes, effectiveLuck, context, Set.of(poolId), Set.of());
	}

	public static List<WeightedCandidate> collectCandidates(
			Identifier poolId,
			LuckyPool pool,
			Collection<OutcomeEntry> allOutcomes,
			int effectiveLuck,
			@Nullable LuckyContext context,
			Set<Identifier> acceptedPoolIds,
			Set<Identifier> inheritedIncludes
	) {
		List<WeightedCandidate> candidates = new ArrayList<>();
		for (OutcomeEntry entry : allOutcomes) {
			Identifier outcomeId = entry.id();
			LuckyOutcome outcome = entry.outcome();

			if (pool.excludeOutcomes().contains(outcomeId)) {
				continue;
			}

			boolean attached = !pool.disableAttachedOutcomes() && matchesAnyPool(outcome.pools(), acceptedPoolIds);
			boolean explicitlyIncluded = pool.includeOutcomes().contains(outcomeId) || inheritedIncludes.contains(outcomeId);
			if (!attached && !explicitlyIncluded) {
				continue;
			}

			if (outcome.weight() <= 0 || !outcome.matchesLuck(effectiveLuck)) {
				continue;
			}
			if (context != null && !outcome.matchesConditions(context)) {
				continue;
			}

			double exponent = Math.clamp(effectiveLuck * pool.luckInfluence() * outcome.luck(), -MAX_LOG_SCALE, MAX_LOG_SCALE);
			double adjustedWeight = outcome.weight() * Math.exp(exponent);
			if (adjustedWeight > 0.0) {
				candidates.add(new WeightedCandidate(outcomeId, outcome, adjustedWeight));
			}
		}
		return candidates;
	}

	private static boolean matchesAnyPool(List<Identifier> outcomePools, Set<Identifier> acceptedPoolIds) {
		for (Identifier p : outcomePools) {
			if (acceptedPoolIds.contains(p)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Resolves transitive {@link LuckyPool#includePools()} references safely without infinite cycles.
	 */
	public static Set<Identifier> resolveEffectivePoolIds(Identifier rootPoolId, HolderLookup.Provider registries) {
		Set<Identifier> visited = new LinkedHashSet<>();
		Deque<Identifier> queue = new ArrayDeque<>();
		queue.add(rootPoolId);

		var poolLookup = registries.lookup(ModRegistries.LUCKY_POOL_KEY);
		while (!queue.isEmpty() && visited.size() < MAX_INHERITED_POOLS) {
			Identifier nextId = queue.poll();
			if (!visited.add(nextId)) {
				continue;
			}
			poolLookup.flatMap(lookup -> lookup.get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, nextId)))
					.map(Holder::value)
					.ifPresent(pool -> {
						for (Identifier parentId : pool.includePools()) {
							if (!visited.contains(parentId)) {
								queue.add(parentId);
							}
						}
					});
		}
		return Set.copyOf(visited);
	}

	/**
	 * Collects {@code include_outcomes} declared on transitive {@code include_pools} parents.
	 */
	public static Set<Identifier> collectInheritedIncludes(
			Identifier rootPoolId,
			Set<Identifier> effectivePoolIds,
			HolderLookup.Provider registries
	) {
		Set<Identifier> inherited = new LinkedHashSet<>();
		var poolLookup = registries.lookup(ModRegistries.LUCKY_POOL_KEY);
		if (poolLookup.isEmpty()) {
			return inherited;
		}
		for (Identifier id : effectivePoolIds) {
			if (id.equals(rootPoolId)) {
				continue;
			}
			poolLookup.get().get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, id))
					.map(Holder::value)
					.ifPresent(parent -> inherited.addAll(parent.includeOutcomes()));
		}
		return inherited;
	}

	public static Optional<OutcomeEntry> pick(List<WeightedCandidate> candidates, RandomSource random) {
		if (candidates.isEmpty()) {
			return Optional.empty();
		}

		double totalWeight = 0.0;
		for (WeightedCandidate candidate : candidates) {
			totalWeight += candidate.effectiveWeight();
		}
		if (totalWeight <= 0.0) {
			return Optional.empty();
		}

		double roll = random.nextDouble() * totalWeight;
		double running = 0.0;
		for (WeightedCandidate candidate : candidates) {
			running += candidate.effectiveWeight();
			if (roll < running) {
				return Optional.of(new OutcomeEntry(candidate.id(), candidate.outcome()));
			}
		}

		WeightedCandidate last = candidates.getLast();
		return Optional.of(new OutcomeEntry(last.id(), last.outcome()));
	}

	public static Optional<OutcomeEntry> select(
			Identifier poolId,
			LuckyPool pool,
			Map<Identifier, LuckyOutcome> allOutcomes,
			int effectiveLuck,
			RandomSource random
	) {
		List<OutcomeEntry> entries = new ArrayList<>(allOutcomes.size());
		for (Map.Entry<Identifier, LuckyOutcome> entry : allOutcomes.entrySet()) {
			entries.add(new OutcomeEntry(entry.getKey(), entry.getValue()));
		}

		List<WeightedCandidate> candidates = collectCandidates(poolId, pool, entries, effectiveLuck);
		Optional<OutcomeEntry> chosen = pick(candidates, random);
		if (chosen.isPresent()) {
			return chosen;
		}

		return resolveFallback(pool, allOutcomes);
	}

	private static Optional<OutcomeEntry> resolveFallback(LuckyPool pool, Map<Identifier, LuckyOutcome> allOutcomes) {
		if (pool.fallbackOutcome().isPresent()) {
			Identifier fallbackId = pool.fallbackOutcome().get();
			LuckyOutcome fallback = allOutcomes.get(fallbackId);
			if (fallback != null) {
				return Optional.of(new OutcomeEntry(fallbackId, fallback));
			}
		}
		return Optional.empty();
	}

	public static boolean triggerPool(Identifier poolId, LuckyContext baseContext) {
		if (baseContext.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted lucky pool {} at {}: exceeded max nesting depth {}",
					poolId, baseContext.pos(), LuckyContext.MAX_DEPTH);
			return false;
		}

		HolderLookup.Provider registries = baseContext.level().getServer().reloadableRegistries().lookup();
		LuckyPool pool = registries.lookup(ModRegistries.LUCKY_POOL_KEY)
				.flatMap(lookup -> lookup.get(ResourceKey.create(ModRegistries.LUCKY_POOL_KEY, poolId)))
				.map(Holder::value)
				.orElse(LuckyPool.DEFAULT);

		Map<Identifier, LuckyOutcome> allOutcomes = loadOutcomeMap(registries);
		int effectiveLuck = LuckyEvents.MODIFY_LUCK.invoker().modifyLuck(
				poolId, baseContext, baseContext.luck() + pool.defaultLuck()
		);
		LuckyContext selectionContext = baseContext.withLuck(effectiveLuck);

		Set<Identifier> effectivePools = resolveEffectivePoolIds(poolId, registries);
		Set<Identifier> inheritedIncludes = collectInheritedIncludes(poolId, effectivePools, registries);

		List<OutcomeEntry> entries = new ArrayList<>(allOutcomes.size());
		for (Map.Entry<Identifier, LuckyOutcome> entry : allOutcomes.entrySet()) {
			entries.add(new OutcomeEntry(entry.getKey(), entry.getValue()));
		}

		List<WeightedCandidate> candidates = collectCandidates(
				poolId, pool, entries, effectiveLuck, selectionContext, effectivePools, inheritedIncludes
		);
		LuckyEvents.FILTER_CANDIDATES.invoker().filterCandidates(poolId, pool, selectionContext, candidates);

		Optional<OutcomeEntry> selected = pick(candidates, selectionContext.random());
		if (selected.isEmpty()) {
			selected = resolveFallback(pool, allOutcomes);
		}
		if (selected.isEmpty()) {
			CustomizableLuckyBlocks.LOGGER.warn("No eligible outcomes found for lucky pool {} at luck {}", poolId, effectiveLuck);
			return false;
		}

		OutcomeEntry chosen = selected.get();
		if (!LuckyEvents.BEFORE_EXECUTE.invoker().beforeExecute(poolId, chosen.id(), chosen.outcome(), selectionContext)) {
			return false;
		}

		boolean succeeded = false;
		try {
			chosen.outcome().effect().execute(selectionContext);
			succeeded = true;
			return true;
		} catch (Exception e) {
			CustomizableLuckyBlocks.LOGGER.error("Failed executing lucky outcome {} from pool {} at {}",
					chosen.id(), poolId, baseContext.pos(), e);
			return false;
		} finally {
			LuckyEvents.AFTER_EXECUTE.invoker().afterExecute(poolId, chosen.id(), chosen.outcome(), selectionContext, succeeded);
		}
	}

	public static boolean triggerOutcome(Identifier outcomeId, LuckyContext context) {
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted lucky outcome {} at {}: exceeded max nesting depth {}",
					outcomeId, context.pos(), LuckyContext.MAX_DEPTH);
			return false;
		}

		HolderLookup.Provider registries = context.level().getServer().reloadableRegistries().lookup();
		Optional<Holder.Reference<LuckyOutcome>> holder = registries.lookup(ModRegistries.LUCKY_OUTCOME_KEY)
				.flatMap(lookup -> lookup.get(ResourceKey.create(ModRegistries.LUCKY_OUTCOME_KEY, outcomeId)));
		if (holder.isEmpty()) {
			return false;
		}

		LuckyOutcome outcome = holder.get().value();
		if (!LuckyEvents.BEFORE_EXECUTE.invoker().beforeExecute(null, outcomeId, outcome, context)) {
			return false;
		}

		boolean succeeded = false;
		try {
			outcome.effect().execute(context);
			succeeded = true;
			return true;
		} catch (Exception e) {
			CustomizableLuckyBlocks.LOGGER.error("Failed executing lucky outcome {} at {}", outcomeId, context.pos(), e);
			return false;
		} finally {
			LuckyEvents.AFTER_EXECUTE.invoker().afterExecute(null, outcomeId, outcome, context, succeeded);
		}
	}

	public static Map<Identifier, LuckyOutcome> loadOutcomeMap(HolderLookup.Provider registries) {
		Map<Identifier, LuckyOutcome> outcomes = new LinkedHashMap<>();
		registries.lookup(ModRegistries.LUCKY_OUTCOME_KEY).ifPresent(lookup ->
				lookup.listElements().forEach(holder -> outcomes.put(holder.key().identifier(), holder.value()))
		);
		return outcomes;
	}
}
