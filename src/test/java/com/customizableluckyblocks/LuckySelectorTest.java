package com.customizableluckyblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.impl.AllOfCondition;
import com.customizableluckyblocks.condition.impl.AnyOfCondition;
import com.customizableluckyblocks.condition.impl.LuckRangeCondition;
import com.customizableluckyblocks.condition.impl.NotCondition;
import com.customizableluckyblocks.condition.impl.TriggerSourceCondition;
import com.customizableluckyblocks.data.LuckyOutcome;
import com.customizableluckyblocks.data.LuckyPool;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.LaunchConfig;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class LuckySelectorTest {
	private static final Identifier DEFAULT_POOL = Identifier.fromNamespaceAndPath("customizable_lucky_blocks", "default");
	private static final LuckyEffect NOOP_EFFECT = new LuckyEffect() {
		@Override
		public MapCodec<? extends LuckyEffect> codec() {
			throw new UnsupportedOperationException("Noop test effect");
		}

		@Override
		public void execute(LuckyContext context) {
		}
	};

	private static LuckyOutcome outcome(int weight, int luck, List<Identifier> pools) {
		return new LuckyOutcome(weight, luck, pools, Optional.empty(), Optional.empty(), NOOP_EFFECT);
	}

	@Test
	void positiveLuckBoostsLuckyWeightsAndSuppressesUnluckyWeights() {
		Identifier goodId = Identifier.fromNamespaceAndPath("test", "good");
		Identifier badId = Identifier.fromNamespaceAndPath("test", "bad");

		List<LuckySelector.OutcomeEntry> entries = List.of(
				new LuckySelector.OutcomeEntry(goodId, outcome(10, 2, List.of(DEFAULT_POOL))),
				new LuckySelector.OutcomeEntry(badId, outcome(10, -2, List.of(DEFAULT_POOL)))
		);

		List<LuckySelector.WeightedCandidate> neutral = LuckySelector.collectCandidates(DEFAULT_POOL, LuckyPool.DEFAULT, entries, 0);
		List<LuckySelector.WeightedCandidate> lucky = LuckySelector.collectCandidates(DEFAULT_POOL, LuckyPool.DEFAULT, entries, 50);
		List<LuckySelector.WeightedCandidate> unlucky = LuckySelector.collectCandidates(DEFAULT_POOL, LuckyPool.DEFAULT, entries, -50);

		assertEquals(10.0, neutral.get(0).effectiveWeight(), 1e-6);
		assertEquals(10.0, neutral.get(1).effectiveWeight(), 1e-6);

		assertTrue(lucky.get(0).effectiveWeight() > lucky.get(1).effectiveWeight());
		assertTrue(unlucky.get(1).effectiveWeight() > unlucky.get(0).effectiveWeight());
	}

	@Test
	void filtersZeroWeightMinMaxLuckAndPoolIncludeExcludeRules() {
		Identifier zeroId = Identifier.fromNamespaceAndPath("test", "zero");
		Identifier gatedId = Identifier.fromNamespaceAndPath("test", "gated");
		Identifier excludedId = Identifier.fromNamespaceAndPath("test", "excluded");
		Identifier includedId = Identifier.fromNamespaceAndPath("test", "included");
		Identifier otherPool = Identifier.fromNamespaceAndPath("test", "other");

		LuckyPool pool = new LuckyPool(
				0.02,
				0,
				false,
				List.of(includedId),
				List.of(excludedId),
				Optional.empty()
		);

		List<LuckySelector.OutcomeEntry> entries = List.of(
				new LuckySelector.OutcomeEntry(zeroId, outcome(0, 0, List.of(DEFAULT_POOL))),
				new LuckySelector.OutcomeEntry(gatedId, new LuckyOutcome(10, 1, List.of(DEFAULT_POOL), Optional.of(20), Optional.of(40), NOOP_EFFECT)),
				new LuckySelector.OutcomeEntry(excludedId, outcome(10, 0, List.of(DEFAULT_POOL))),
				new LuckySelector.OutcomeEntry(includedId, outcome(10, 0, List.of(otherPool)))
		);

		List<LuckySelector.WeightedCandidate> atTen = LuckySelector.collectCandidates(DEFAULT_POOL, pool, entries, 10);
		assertEquals(1, atTen.size());
		assertEquals(includedId, atTen.getFirst().id());

		List<LuckySelector.WeightedCandidate> atThirty = LuckySelector.collectCandidates(DEFAULT_POOL, pool, entries, 30);
		assertEquals(2, atThirty.size());
		assertTrue(atThirty.stream().anyMatch(c -> c.id().equals(gatedId)));
		assertFalse(atThirty.stream().anyMatch(c -> c.id().equals(zeroId) || c.id().equals(excludedId)));
	}

	@Test
	void disableAttachedOutcomesAndFallbackOutcomeWork() {
		Identifier attachedId = Identifier.fromNamespaceAndPath("test", "attached");
		Identifier fallbackId = Identifier.fromNamespaceAndPath("test", "fallback");

		LuckyPool pool = new LuckyPool(0.02, 0, true, List.of(), List.of(), Optional.of(fallbackId));
		Map<Identifier, LuckyOutcome> all = new LinkedHashMap<>();
		all.put(attachedId, outcome(10, 0, List.of(DEFAULT_POOL)));
		all.put(fallbackId, outcome(5, 0, List.of()));

		Optional<LuckySelector.OutcomeEntry> picked = LuckySelector.select(
				DEFAULT_POOL,
				pool,
				all,
				0,
				RandomSource.create(42L)
		);
		assertTrue(picked.isPresent());
		assertEquals(fallbackId, picked.get().id());
	}

	@Test
	void rotateOffsetAndLaunchVectorAndWeightedIndexWork() {
		BlockPos offset = new BlockPos(2, 3, -1);
		assertEquals(offset, LuckyContext.rotateOffset(offset, Rotation.NONE));
		assertEquals(new BlockPos(1, 3, 2), LuckyContext.rotateOffset(offset, Rotation.CLOCKWISE_90));
		assertEquals(new BlockPos(-2, 3, 1), LuckyContext.rotateOffset(offset, Rotation.CLOCKWISE_180));
		assertEquals(new BlockPos(-1, 3, -2), LuckyContext.rotateOffset(offset, Rotation.COUNTERCLOCKWISE_90));

		Vec3 straightUp = LaunchConfig.directionFromYawPitch(0.0, -90.0);
		assertEquals(1.0, straightUp.y, 1e-6);

		Vec3 forward = LaunchConfig.directionFromYawPitch(0.0, 0.0);
		assertEquals(1.0, forward.z, 1e-6);
		assertEquals(0.0, forward.y, 1e-6);
	}

	@Test
	void conditionsAndPoolInheritanceAndContextExtrasWork() {
		Identifier parentPool = Identifier.fromNamespaceAndPath("test", "parent");
		Identifier childPool = Identifier.fromNamespaceAndPath("test", "child");
		Identifier parentOutcome = Identifier.fromNamespaceAndPath("test", "parent_outcome");
		Identifier gatedOutcome = Identifier.fromNamespaceAndPath("test", "gated_outcome");

		LuckyCondition luckAtLeast20 = new LuckRangeCondition(Optional.of(20), Optional.empty());
		LuckyCondition onlyRedstone = new TriggerSourceCondition(List.of(LuckyTriggerSource.REDSTONE));
		LuckyCondition composed = new AllOfCondition(List.of(
				luckAtLeast20,
				new AnyOfCondition(List.of(onlyRedstone, new NotCondition(new TriggerSourceCondition(List.of(LuckyTriggerSource.BLOCK_BREAK)))))
		));

		LuckyOutcome parentEntry = new LuckyOutcome(10, 0, List.of(parentPool), Optional.empty(), Optional.empty(), List.of(), NOOP_EFFECT);
		LuckyOutcome gatedEntry = new LuckyOutcome(10, 0, List.of(childPool), Optional.empty(), Optional.empty(), List.of(composed), NOOP_EFFECT);

		LuckyContext ctxFail = new LuckyContext(null, BlockPos.ZERO, null, null, null, RandomSource.create(1L), 10, 0, null, LuckyTriggerSource.BLOCK_BREAK);
		LuckyContext ctxPass = ctxFail.withLuck(25).withTriggerSource(LuckyTriggerSource.REDSTONE);

		assertFalse(gatedEntry.matchesConditions(ctxFail));
		assertTrue(gatedEntry.matchesConditions(ctxPass));

		LuckyPool pool = new LuckyPool(0.02, 0, false, List.of(parentPool), List.of(), List.of(), Optional.empty());
		List<LuckySelector.OutcomeEntry> entries = List.of(
				new LuckySelector.OutcomeEntry(parentOutcome, parentEntry),
				new LuckySelector.OutcomeEntry(gatedOutcome, gatedEntry)
		);

		List<LuckySelector.WeightedCandidate> withFail = LuckySelector.collectCandidates(
				childPool, pool, entries, 10, ctxFail, Set.of(childPool, parentPool), Set.of()
		);
		assertEquals(1, withFail.size());
		assertEquals(parentOutcome, withFail.getFirst().id());

		List<LuckySelector.WeightedCandidate> withPass = LuckySelector.collectCandidates(
				childPool, pool, entries, 25, ctxPass, Set.of(childPool, parentPool), Set.of()
		);
		assertEquals(2, withPass.size());

		Identifier extraKey = Identifier.fromNamespaceAndPath("test", "tag");
		LuckyContext withExtra = ctxPass.withExtra(extraKey, "custom-metadata").withIncrementedDepth().withPos(new BlockPos(1, 2, 3));
		assertEquals(LuckyTriggerSource.REDSTONE, withExtra.triggerSource());
		assertEquals(Optional.of("custom-metadata"), withExtra.getExtra(extraKey, String.class));
		assertTrue(withExtra.getExtra(extraKey, Integer.class).isEmpty());
	}
}
