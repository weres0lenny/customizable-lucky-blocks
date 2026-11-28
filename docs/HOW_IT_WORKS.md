# Customizable Lucky Blocks — How It Works

This document explains the internal architecture of **Customizable Lucky Blocks** (`customizable_lucky_blocks`), how pools and outcomes are resolved whenever a Lucky Block triggers, and what safety limits protect servers and worlds.

---

## 1. Core Architecture

| Layer | Responsibility | Key Classes |
|---|---|---|
| **Static Registries** | Register extensible codec registries (`lucky_effect_type`, `lucky_condition_type`), `lucky_block`, `lucky_projectile`, data components | `ModRegistries`, `ModLuckyEffects`, `ModLuckyConditions` |
| **Reloadable Datapack Registries** | Hot-reloaded via `/reload` from `data/<ns>/customizable_lucky_blocks/{lucky_pool,lucky_outcome}/*.json` | `LuckyPool`, `LuckyOutcome` |
| **Block & Item Data** | Stores `{ "pool": "<ns>:<path>", "luck": -100..100 }` inside `customizable_lucky_blocks:lucky_data` data component & block entity | `LuckyData`, `LuckyBlockEntity` |
| **Triggers** | Invokes pools with rich context and `LuckyTriggerSource` | `LuckyBlock`, `LuckyProjectileEntity`, `LuckyBlockCommand` |
| **Selection & Events Engine** | Resolves pool inheritance, filters outcomes, runs addon event hooks, picks weighted winner, executes effect trees | `LuckySelector`, `LuckyEvents` |
| **Delayed Execution Scheduler** | Runs `delay` and spaced `repeat` tasks safely on `END_SERVER_TICK` (bounded queue & delay) | `DelayedEffectScheduler` |

---

## 2. Trigger Lifecycle (`LuckyBlock`, Redstone, Commands)

Every interaction builds a `LuckyContext`:
- **`level`**: current `ServerLevel`
- **`pos`**: anchor origin (`BlockPos`)
- **`brokenState`**: block state broken (or `minecraft:air` for commands/projectiles)
- **`player`**: nullable triggering `Player`
- **`tool`**: `ItemStack` used (for example, the breaking tool)
- **`random`**: `RandomSource`
- **`luck`**: starting luck integer (`blockData.luck() + player minecraft:luck attribute`)
- **`depth`**: recursion guard counter (`0` at root, incremented on `sequence`, `random_choice`, `trigger_pool`, `conditional`, `repeat`, `run_outcome`, `delay`, `area_effect`)
- **`targetEntity`**: nullable entity struck by a projectile or iterated by `area_effect`
- **`triggerSource`**: `BLOCK_BREAK`, `REDSTONE`, `PROJECTILE_IMPACT`, `COMMAND`, `NESTED_POOL`, or `CUSTOM`
- **`extras`**: immutable `Map<Identifier, Object>` for addon metadata propagation

---

## 3. Pool Inheritance & Outcome Resolution

When `LuckySelector.triggerPool(poolId, baseContext)` executes:

1. **Depth check**: aborts if `baseContext.depth() >= LuckyContext.MAX_DEPTH` (`8`).
2. **Lookup pool**: loads `LuckyPool` JSON for `poolId` (falls back to `LuckyPool.DEFAULT` if no file exists).
3. **Effective luck calculation**:
   ```text
   initialLuck   = blockLuck + round(player.attributes[minecraft:luck])
   effectiveLuck = LuckyEvents.MODIFY_LUCK(poolId, context, initialLuck + pool.default_luck)
   ```
4. **Pool inheritance graph (`include_pools`)**:
   - Performs a cycle-safe breadth-first walk starting from `poolId` across `include_pools` (up to `32` unique pools).
   - An outcome is eligible if it is **not** in the root pool's `exclude_outcomes`, **and**:
     - (`!pool.disable_attached_outcomes` AND `outcome.pools` intersects the resolved pool set), **or**
     - the outcome is explicitly listed in `include_outcomes` of the root or any inherited parent pool.
5. **Filtering**:
   - Skips `weight <= 0`.
   - Checks `min_luck <= effectiveLuck <= max_luck` (when specified).
   - Evaluates every entry in `outcome.conditions` against `selectionContext`.
6. **Exponential Luck Weighting**:
   ```text
   exponent       = clamp(effectiveLuck * pool.luck_influence * outcome.luck, -4.0, +4.0)
   adjustedWeight = outcome.weight * exp(exponent)
   ```
   - With default `pool.luck_influence = 0.02`:
     - At `effectiveLuck = +100` and `outcome.luck = +2`: `exponent = +4.0` -> `exp(4.0) ~= 54.6x` weight!
     - At `effectiveLuck = +100` and `outcome.luck = -2`: `exponent = -4.0` -> `exp(-4.0) ~= 0.0183x` weight!
     - `outcome.luck = 0` stays unchanged (`1.0x`) across all luck levels.
7. **Addon Filtering & Execution**:
   - Fires `LuckyEvents.FILTER_CANDIDATES` with the mutable list of `WeightedCandidate` entries.
   - Picks a weighted random winner (or uses `pool.fallback_outcome` if empty).
   - Fires `LuckyEvents.BEFORE_EXECUTE` (listeners may veto execution by returning `false`).
   - Executes `outcome.effect().execute(selectionContext)` inside a guarded block and fires `LuckyEvents.AFTER_EXECUTE`.

---

## 4. Safety & Anti-Grief / DoS Guards

To keep modded worlds and multiplayer servers responsive even under misconfigured datapacks:
- **Nesting cap**: `LuckyContext.MAX_DEPTH = 8` prevents infinite loops across `sequence`, `trigger_pool`, `run_outcome`, `delay`, `conditional`, `repeat`, and `area_effect`.
- **Scheduler caps**: `DelayedEffectScheduler` limits queue capacity to `2048` pending effects and delays to `24000` ticks (`20` minutes), clearing automatically on server shutdown.
- **Volume & count bounds**:
  - `fill_blocks`: capped at `4096` blocks per action; skips out-of-bounds coordinates.
  - `spawn_entity`: capped at `64` entities per roll.
  - `give_items`: capped at `512` items (and `64` launched item entities per entry).
  - `repeat`: capped at `64` repetitions and `1200` interval ticks.
  - `area_effect`: radius `0.5..32.0`, `max_targets` `1..32`, skips spectators.
  - `command` & `run_function`: always execute at gamemaster permission (`LEVEL_GAMEMASTERS` = 2), never server-owner level 4.
  - `teleport`: validates `isInWorldBounds` and `WorldBorder.isWithinBounds`.
