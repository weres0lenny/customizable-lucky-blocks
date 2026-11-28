package com.customizableluckyblocks.effect;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class DelayedEffectScheduler {
	private static final class PendingEffect {
		int remainingTicks;
		final LuckyEffect effect;
		final LuckyContext context;

		PendingEffect(int remainingTicks, LuckyEffect effect, LuckyContext context) {
			this.remainingTicks = remainingTicks;
			this.effect = effect;
			this.context = context;
		}
	}

	public static final int MAX_QUEUED_EFFECTS = 2048;
	public static final int MAX_DELAY_TICKS = 24000;
	private static final List<PendingEffect> QUEUE = new ArrayList<>();
	private static boolean registered = false;

	private DelayedEffectScheduler() {
	}

	public static void initialize() {
		if (registered) {
			return;
		}
		registered = true;
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> clear());
	}

	public static synchronized void schedule(int ticks, LuckyEffect effect, LuckyContext context) {
		if (context.level().getServer().isStopped()) {
			return;
		}
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Skipped delayed effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}
		int clampedTicks = Math.min(ticks, MAX_DELAY_TICKS);
		if (clampedTicks <= 0) {
			executeSafely(effect, context);
			return;
		}
		if (QUEUE.size() >= MAX_QUEUED_EFFECTS) {
			CustomizableLuckyBlocks.LOGGER.warn("Dropped delayed effect at {}: queue reached capacity {}",
					context.pos(), MAX_QUEUED_EFFECTS);
			return;
		}
		QUEUE.add(new PendingEffect(clampedTicks, effect, context));
	}

	public static synchronized void clear() {
		QUEUE.clear();
	}

	private static void tick() {
		List<PendingEffect> ready = new ArrayList<>();
		synchronized (DelayedEffectScheduler.class) {
			if (QUEUE.isEmpty()) {
				return;
			}
			Iterator<PendingEffect> it = QUEUE.iterator();
			while (it.hasNext()) {
				PendingEffect pending = it.next();
				pending.remainingTicks--;
				if (pending.remainingTicks <= 0) {
					ready.add(pending);
					it.remove();
				}
			}
		}

		for (PendingEffect pending : ready) {
			if (!pending.context.level().getServer().isStopped()) {
				executeSafely(pending.effect, pending.context);
			}
		}
	}

	private static void executeSafely(LuckyEffect effect, LuckyContext context) {
		try {
			effect.execute(context);
		} catch (Exception e) {
			CustomizableLuckyBlocks.LOGGER.error("Failed executing delayed lucky effect at {}", context.pos(), e);
		}
	}
}
