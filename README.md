# Customizable Lucky Blocks (Fabric 26.3)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-brightgreen.svg)](https://fabricmc.net/)
[![Fabric API](https://img.shields.io/badge/Loader-Fabric-blue.svg)](https://fabricmc.net/)

This mod was created because I thought it would be cool to make lucky blocks easily customizable and data-driven

---

A standalone, **100% data-driven Fabric 26.3 Lucky Block mod** where outcome pools, pool inheritance, exponential luck scaling, conditions, and composable effects are configured via **datapacks** (`/reload`-friendly) or extended by Java addons via clean registry and event APIs.

Includes a complete **Classic Lucky Blocks** datapack ([datapacks/classic-lucky-blocks](datapacks/classic-lucky-blocks/pack.mcmeta))—bundled and **enabled by default** as a toggleable built-in datapack (`Classic Lucky Blocks`)—recreating the classic Lucky Block drops, structures, and surprises!

> **Looking for algorithm-driven procedural Lucky Blocks instead of fixed-outcome datapacks?** Check out the companion standalone mod [**Procedural Lucky Blocks**](https://github.com/weres0lenny/procedural-lucky-blocks).

---

## Features

- **Lucky Block (`customizable_lucky_blocks:lucky_block`)**:
  - Crafted with 8 Gold Ingots surrounding a Dropper.
  - Break in Survival without Silk Touch—or power with Redstone—to roll an outcome from its configured pool (`customizable_lucky_blocks:default` by default).
  - **Silk Touch** drops the block intact preserving its `customizable_lucky_blocks:lucky_data` (`pool` & `luck`) component.
  - Supports **Lucky** (`+80`), **Unlucky** (`-80`), and the player's `minecraft:luck` attribute.
- **Classic Lucky Blocks Built-in Datapack**:
  - **116 classic outcomes** (plus starter defaults when disabled): tool/armor kits, Hero Villagers, Bob, Ghostly Horseman, 8-pig Villager stack, wishing wells, giant lucky blocks, temples, bouncing castle, traps, and more.
- **Rich Datapack & Addon Flexibility**:
  - **Pool Inheritance** (`include_pools`) with transitive include/exclude merging and fallback outcomes.
  - **15 Built-in Outcome & Effect Conditions** (`all_of`, `any_of`, `not`, `chance`, `luck_range`, `dimension`, `biome`, `y_level`, `sky_visible`, `weather`, `time_of_day`, `has_player`, `trigger_source`, `block_matches`, and vanilla datapack `predicate`).
  - **29 Composable Effect Types** including `conditional`, `repeat`, `run_outcome`, `run_function`, `teleport`, `area_effect`, `delay`, `sequence`, `random_choice`, `trigger_pool`, `shoot_projectile`, and more.
  - **Java Addon Event Bus (`LuckyEvents`)**: `MODIFY_LUCK`, `FILTER_CANDIDATES`, `BEFORE_EXECUTE` (with veto), and `AFTER_EXECUTE`, plus extensible `LUCKY_EFFECT_TYPE` and `LUCKY_CONDITION_TYPE` registries.
- **`/luckyblock` Commands** (gamemaster/OP):
  - `/luckyblock list pools` & `/luckyblock list outcomes [pool]`
  - `/luckyblock trigger <pool> [luck]`
  - `/luckyblock run <outcome>`
  - `/luckyblock give <targets> [pool] [luck] [count]`

---

## Documentation Guides

- [**How It Works**](docs/HOW_IT_WORKS.md) — Selection lifecycle, pool inheritance resolution, exponential luck formula, trigger sources, and server safety limits.
- [**Datapack Authoring Guide**](docs/DATAPACK_GUIDE.md) — Directory structure, pool & outcome JSON schemas, all **15 condition types**, all **29 effect types**, and custom block pools.
- [**Java Addon Developer Guide**](docs/ADDON_API.md) — Gradle/MavenLocal setup, registering custom `LuckyEffect` / `LuckyCondition` codecs, `LuckyEvents` lifecycle hooks, and subclassing `LuckyBlock`.

---

## Using the Built-in Classic Lucky Blocks Datapack

- **Default enabled**: `Classic Lucky Blocks` (`customizable_lucky_blocks:classic_lucky_blocks`) activates automatically on new worlds.
- **Disable / customize**: Open **Data Packs** (or run `/datapack disable "customizable_lucky_blocks:classic_lucky_blocks"` + `/reload`) to revert to the built-in starter drops or your own custom datapack overrides. A standalone editable copy lives in [`datapacks/classic-lucky-blocks/`](datapacks/classic-lucky-blocks/).

---

## Building & Testing

Minecraft **26.3** targets **Java 25** with Fabric Loader `>=0.20.1` and Fabric API.

```bash
export JAVA_HOME=/path/to/java-25
export PATH="$JAVA_HOME/bin:$PATH"

# Run unit tests + Fabric GameTests + build JAR
./gradlew test runGametest build --no-daemon
```

Output JAR: `build/libs/customizable-lucky-blocks-0.1.0.jar`

---

## AI Assistance Disclosure

Virtually all of the Java source code, datapack JSON definitions, and documentation in this repository were written with AI assistance under human direction, design iteration, and hands-on playtesting. All mechanics and edge cases are verified by an automated JUnit unit test suite and Minecraft Fabric GameTests covering block triggers, Silk Touch component preservation, pool inheritance, conditions, effects, and commands.
