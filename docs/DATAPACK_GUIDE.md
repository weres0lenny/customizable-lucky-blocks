# Customizable Lucky Blocks — Datapack Authoring Guide

Every Lucky Pool, Lucky Outcome, Condition, and Effect in **Customizable Lucky Blocks** is data-driven and supports hot-reloading with `/reload`.

---

## 1. Folder Structure Inside a Datapack

```text
<datapack_name>/
├── pack.mcmeta
└── data/
    └── <namespace>/
        └── customizable_lucky_blocks/
            ├── lucky_pool/
            │   └── <pool_name>.json
            └── lucky_outcome/
                └── <outcome_name>.json
```

> **Tip:** An outcome can attach itself to ANY pool ID in `"pools"` without requiring a `lucky_pool` file. If no `lucky_pool` file exists, `default` settings (`luck_influence: 0.02`, `default_luck: 0`) are used automatically.

---

## 2. Lucky Pool Schema (`lucky_pool/<id>.json`)

```json
{
  "luck_influence": 0.02,
  "default_luck": 0,
  "disable_attached_outcomes": false,
  "include_pools": [
    "customizable_lucky_blocks:default"
  ],
  "include_outcomes": [
    "my_pack:guaranteed_special"
  ],
  "exclude_outcomes": [
    "classic_lucky_blocks:bedrock_problem"
  ],
  "fallback_outcome": "customizable_lucky_blocks:cake_party"
}
```

- **`include_pools`**: Inherits all outcomes attached to (or `include_outcomes`-listed in) parent pools, while still letting your pool override `luck_influence`, `default_luck`, and `exclude_outcomes`. Cycles are safely ignored.
- **`disable_attached_outcomes`**: When `true`, ignores outcomes referencing this pool in `"pools"` and only uses `include_outcomes` and inherited `include_pools`.

---

## 3. Lucky Outcome Schema (`lucky_outcome/<id>.json`)

```json
{
  "weight": 15,
  "luck": 2,
  "pools": ["customizable_lucky_blocks:default"],
  "min_luck": -50,
  "max_luck": 100,
  "conditions": [
    {
      "type": "customizable_lucky_blocks:dimension",
      "dimensions": ["minecraft:overworld"]
    },
    {
      "type": "customizable_lucky_blocks:sky_visible"
    }
  ],
  "effect": {
    "type": "customizable_lucky_blocks:lightning",
    "count": 3
  }
}
```

- **`weight`**: Non-negative integer base weight (`0` disables the outcome cleanly).
- **`luck`**: Integer bias (`+` = favored at high luck, `-` = favored at negative luck, `0` = neutral).
- **`min_luck` / `max_luck`**: Optional inclusive luck gates.
- **`conditions`**: Optional list of `LuckyCondition` objects — ALL must pass for the outcome to enter the weighted pool.

---

## 4. All 15 Built-in Conditions (`customizable_lucky_blocks:*`)

Use inside an outcome's `"conditions": [...]` array OR inside a `customizable_lucky_blocks:conditional` effect!

| Condition `type` | Fields | Description |
|---|---|---|
| `all_of` | `conditions`: `[...]` | Logical AND across nested conditions |
| `any_of` | `conditions`: `[...]` | Logical OR across nested conditions |
| `not` | `condition`: `{...}` | Logical NOT |
| `chance` | `chance`: `0..1`, `luck_scale` (`0.0`, `-0.05..0.05`) | Random probability (`clamp(chance + luck * luck_scale, 0, 1)`) |
| `luck_range` | `min` (opt int), `max` (opt int) | Inclusive effective luck check |
| `dimension` | `dimensions`: `["minecraft:overworld", ...]` | Matches dimension ID |
| `biome` | `biomes` (opt `[id]`), `tag` (opt `"#ns:tag"`), `anchor`, `offset` | Matches biome ID or `#minecraft:is_ocean` tag |
| `y_level` | `min` (opt int), `max` (opt int), `anchor`, `offset` | Matches Y coordinate range |
| `sky_visible` | `anchor` (`block`), `offset` | True if open sky above resolved pos |
| `weather` | `raining` (opt bool), `thundering` (opt bool) | Matches current world weather |
| `time_of_day` | `min` (`0..24000`), `max` (`0..24000`) | Matches day tick (`min > max` wraps midnight, e.g. night `13000..1000`) |
| `has_player` | `require_survival` (opt bool), `sneaking` (opt bool) | Player presence, Survival mode, crouching filter |
| `trigger_source` | `sources`: `["block_break","redstone","projectile_impact","command","nested_pool","custom"]` | Filters by how the pool was invoked |
| `block_matches` | `block` (opt id), `tag` (opt `"#tag"`), `anchor`, `offset` | Inspects nearby/underneath block (`offset: [0,-1,0]`) |
| `predicate` | `predicate`: `"namespace:path"` | Evaluates any vanilla datapack `data/<ns>/predicate/*.json` |

---

## 5. Common Anchor & Position Fields

Most spatial effects accept:
- `"anchor"`: `"block"` (default for world effects), `"player"` (default for player/inventory effects), or `"target"` (entity struck by a projectile or iterated by `area_effect`).
- `"offset"`: `[dx, dy, dz]` integer offset relative to the resolved anchor.

Many numeric fields (counts, ticks, rolls) accept vanilla `IntProvider` objects too:
- constant: `5`
- uniform range: `{ "type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 6 }`
- weighted list: `{ "type": "minecraft:weighted_list", "distribution": [...] }`

---

## 6. All 29 Built-in Effect Types (`customizable_lucky_blocks:*`)

### Flow Control & Scripting
1. **`sequence`**: `{ "effects": [ { ... }, { ... } ] }`
2. **`random_choice`**: `{ "rolls": 1, "unique": false, "choices": [{ "weight": 2, "effect": { ... } }] }`
3. **`conditional`**: `{ "condition": { ... }, "then": { ... }, "else": { ... } }` (`else` is optional)
4. **`repeat`**: `{ "count": 4, "interval_ticks": 10, "effect": { ... } }` (`count` `1..64`, `interval_ticks` `0..1200`)
5. **`delay`**: `{ "ticks": 20, "effect": { ... } }`
6. **`trigger_pool`**: `{ "pool": "my_pack:bonus_pool", "luck_bonus": 15, "anchor": "block", "offset": [0,0,0] }`
7. **`run_outcome`**: `{ "outcome": "my_pack:specific_drop", "luck_bonus": 0, "anchor": "block", "offset": [0,0,0] }`
8. **`run_function`**: `{ "function": "my_pack:special_event", "tag": false, "anchor": "block", "offset": [0,0,0] }` (runs vanilla `.mcfunction` at gamemaster level)
9. **`command`**: `{ "command": "say Lucky!", "anchor": "block", "offset": [0,0,0], "silent": true }`

### Entities, Areas & Movement
10. **`area_effect`**: `{ "radius": 6.0, "target": "nearby_living", "exclude_player": true, "max_targets": 16, "anchor": "block", "offset": [0,0,0], "effect": { ... } }` (`target`: `"nearby_living"` or `"nearby_players"`; sets `targetEntity` for child `TARGET` effects!)
11. **`teleport`**: `{ "target": "player", "anchor": "block", "offset": [0, 12, 0], "relative": true, "safe_spread": 4.0 }`
12. **`spawn_entity`**: `{ "entity": "minecraft:wolf", "count": 1, "anchor": "block", "offset": [0,0,0], "spread": 0.5, "circle_radius_min": 0.0, "circle_radius_max": 0.0, "launch": {...}, "rotate_with_player": false, "face_player": false, "custom_name": "Buddy {player}", "custom_name_visible": false, "glowing": false, "nbt": {...}, "tame_to_player": false, "sitting": false, "random_sheep_color": false, "random_collar_color": false, "slime_size": 4, "fuse": 40, "random_firework": false, "equipment": {...}, "drop_chance": 0.35, "villager_setup": {...} }`
13. **`mob_effect`**: `{ "mob_effect": "minecraft:speed", "duration": 400, "amplifier": 1, "ambient": false, "show_particles": true, "radius": 0.0, "target": "player|target|nearby_living|nearby_players", "exclude_player": false, "anchor": "player", "offset": [0,0,0] }`
14. **`knockback`**: `{ "power": 2.0, "upward": 0.45, "radius": 4.0, "target": "nearby_living", "exclude_player": true, "anchor": "block", "offset": [0,0,0] }`
15. **`ignite`**: `{ "seconds": 5.0, "radius": 4.0, "target": "nearby_living", "exclude_player": true, "anchor": "block", "offset": [0,0,0] }`
16. **`shoot_projectile`**: `{ "item": "minecraft:arrow", "speed": 1.5, "inaccuracy": 2.0, "damage": 2.0, "count": 1, "trail_particle": "minecraft:flame", "impact": {...}, "pool": "my_pack:arrow_hit", "potion_style": false, "anchor": "player", "offset": [0,0,0] }`

### Loot & Items
17. **`drop_loot`**: `{ "loot_table": "minecraft:chests/simple_dungeon", "rolls": 1, "anchor": "block", "offset": [0,0,0] }`
18. **`give_items`**: `{ "items": [{ "item": "minecraft:diamond", "count": 3, "components": {...}, "random_potion": false, "random_enchantments": { "count": 3, "stored": false, "include_curses": false, "max_level_only": false }, "random_spawn_egg": false, "random_dyed_color": false, "player_head": false, "split_rolls": false }], "circle_radius_min": 0.0, "circle_radius_max": 0.0, "launch": {...}, "split_rolls": false }`

### World, Blocks & Structures
19. **`place_block`**: `{ "block": "minecraft:chest", "anchor": "block", "offset": [0,0,0], "replace_only_air": false, "properties": {"facing":"north"}, "rotate_with_player": true, "loot_table": "minecraft:chests/end_city_treasure", "sign_lines": [...], "lucky_data": {"pool":"customizable_lucky_blocks:default","luck":80}, "block_entity_nbt": {...} }`
20. **`fill_blocks`**: `{ "block": "minecraft:gold_block", "from": [-1,0,-1], "to": [1,2,1], "anchor": "block", "hollow": false, "replace_only_air": false, "rotate_with_player": false, "properties": {...} }`
21. **`spawn_falling_block`**: `{ "block": "minecraft:anvil", "anchor": "player", "offset": [0, 8, 0], "hurt_entities": true }`
22. **`place_structure`**: `{ "structure": "my_pack:shrine", "anchor": "block", "offset": [-2, 0, -2], "rotate_with_player": true, "ignore_air": false }`
23. **`explode`**: `{ "power": 3.0, "fire": false, "block_interaction": "tnt|block|mob|none|trigger", "anchor": "block", "offset": [0,0,0] }`
24. **`lightning`**: `{ "visual_only": false, "count": 1, "anchor": "block", "offset": [0,0,0] }`
25. **`set_time`**: `{ "time": 18000 }`
26. **`set_difficulty`**: `{ "difficulty": "hard", "only_raise": true }`

### Feedback (Messages, Sounds, Particles)
27. **`message`**: `{ "text": { "text": "Jackpot!", "color": "gold" }, "overlay": false, "broadcast": false }`
28. **`sound`**: `{ "sound": "minecraft:entity.player.levelup", "volume": 1.0, "pitch": 1.0, "anchor": "block", "offset": [0,0,0] }`
29. **`particles`**: `{ "particle": "minecraft:happy_villager", "count": 12, "spread": 0.5, "speed": 0.05, "anchor": "block", "offset": [0,0,0] }`

---

## 7. Giving & Placing Custom-Pool Lucky Blocks

Any pool ID you invent in a datapack can be bound directly to a Lucky Block without extra Java code:

```mcfunction
/luckyblock give @p my_pack:nether_pool 50 1
/luckyblock give @p my_pack:unlucky_challenge_pool -80 4
```

You can also place pre-configured Lucky Blocks from inside outcomes via `place_block`:
```json
{
  "type": "customizable_lucky_blocks:place_block",
  "block": "customizable_lucky_blocks:lucky_block",
  "lucky_data": { "pool": "my_pack:bonus_pool", "luck": 75 }
}
```
