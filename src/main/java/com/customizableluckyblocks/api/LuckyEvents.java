package com.customizableluckyblocks.api;

import com.customizableluckyblocks.data.LuckyOutcome;
import com.customizableluckyblocks.data.LuckyPool;
import com.customizableluckyblocks.data.LuckySelector;
import com.customizableluckyblocks.effect.LuckyContext;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Lifecycle events fired during lucky outcome selection and execution so addon mods can customize luck,
 * candidate pools, and execution behavior without mixins.
 */
public final class LuckyEvents {
	/**
	 * Adjusts effective luck after adding {@code blockLuck + playerLuck + pool.defaultLuck()}.
	 */
	public static final Event<ModifyLuck> MODIFY_LUCK = EventFactory.createArrayBacked(
			ModifyLuck.class,
			listeners -> (poolId, context, currentLuck) -> {
				int luck = currentLuck;
				for (ModifyLuck listener : listeners) {
					luck = listener.modifyLuck(poolId, context, luck);
				}
				return luck;
			}
	);

	/**
	 * Filters, adds, or re-weights candidates inside the mutable list prior to weighted selection.
	 */
	public static final Event<FilterCandidates> FILTER_CANDIDATES = EventFactory.createArrayBacked(
			FilterCandidates.class,
			listeners -> (poolId, pool, context, candidates) -> {
				for (FilterCandidates listener : listeners) {
					listener.filterCandidates(poolId, pool, context, candidates);
				}
			}
	);

	/**
	 * Fired right before an outcome executes. Returning {@code false} vetoes execution.
	 */
	public static final Event<BeforeExecute> BEFORE_EXECUTE = EventFactory.createArrayBacked(
			BeforeExecute.class,
			listeners -> (poolId, outcomeId, outcome, context) -> {
				for (BeforeExecute listener : listeners) {
					if (!listener.beforeExecute(poolId, outcomeId, outcome, context)) {
						return false;
					}
				}
				return true;
			}
	);

	/**
	 * Fired after an outcome executes (only if not vetoed by {@link #BEFORE_EXECUTE}).
	 */
	public static final Event<AfterExecute> AFTER_EXECUTE = EventFactory.createArrayBacked(
			AfterExecute.class,
			listeners -> (poolId, outcomeId, outcome, context, succeeded) -> {
				for (AfterExecute listener : listeners) {
					listener.afterExecute(poolId, outcomeId, outcome, context, succeeded);
				}
			}
	);

	private LuckyEvents() {
	}

	@FunctionalInterface
	public interface ModifyLuck {
		int modifyLuck(Identifier poolId, LuckyContext context, int currentLuck);
	}

	@FunctionalInterface
	public interface FilterCandidates {
		void filterCandidates(Identifier poolId, LuckyPool pool, LuckyContext context, List<LuckySelector.WeightedCandidate> candidates);
	}

	@FunctionalInterface
	public interface BeforeExecute {
		boolean beforeExecute(@Nullable Identifier poolId, Identifier outcomeId, LuckyOutcome outcome, LuckyContext context);
	}

	@FunctionalInterface
	public interface AfterExecute {
		void afterExecute(@Nullable Identifier poolId, Identifier outcomeId, LuckyOutcome outcome, LuckyContext context, boolean succeeded);
	}
}
