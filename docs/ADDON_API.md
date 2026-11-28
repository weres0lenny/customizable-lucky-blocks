# Customizable Lucky Blocks — Java Addon Developer Guide

This guide shows how addon mods can extend **Customizable Lucky Blocks** with new effect types, conditions, lifecycle hooks, custom `LuckyBlock` subclasses, and context metadata.

---

## 1. Gradle Setup

Publish `customizable-lucky-blocks` to your local Maven repository first (or consume from your Maven repo):

```bash
cd customizable-lucky-blocks
./gradlew publishToMavenLocal --no-daemon
```

Then in your addon's `build.gradle`:

```groovy
repositories {
    mavenLocal()
}

dependencies {
    implementation "com.customizableluckyblocks:customizable-lucky-blocks:0.1.0"
}
```

And in `fabric.mod.json`:
```json
"depends": {
  "customizable_lucky_blocks": ">=0.1.0"
}
```

---

## 2. Registering Custom Effect Types (`LuckyEffect`)

Custom effects become first-class datapack primitives usable in any `lucky_outcome/*.json`:

```java
public record HealPlayerEffect(float amount) implements LuckyEffect {
    public static final MapCodec<HealPlayerEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.FLOAT.fieldOf("amount").forGetter(HealPlayerEffect::amount)
    ).apply(i, HealPlayerEffect::new));

    @Override
    public MapCodec<? extends LuckyEffect> codec() {
        return MyAddonEffects.HEAL_PLAYER;
    }

    @Override
    public void execute(LuckyContext context) {
        if (context.player() != null) {
            context.player().heal(amount);
        }
    }
}

// In mod initializer:
public static final MapCodec<HealPlayerEffect> HEAL_PLAYER = Registry.register(
    ModRegistries.LUCKY_EFFECT_TYPE,
    Identifier.fromNamespaceAndPath("my_addon", "heal_player"),
    HealPlayerEffect.CODEC
);
```

Datapacks can now write `"type": "my_addon:heal_player", "amount": 6.0` inside any outcome or `sequence`!

---

## 3. Registering Custom Conditions (`LuckyCondition`)

```java
public record PlayerHealthBelowCondition(float threshold) implements LuckyCondition {
    public static final MapCodec<PlayerHealthBelowCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.FLOAT.fieldOf("threshold").forGetter(PlayerHealthBelowCondition::threshold)
    ).apply(i, PlayerHealthBelowCondition::new));

    @Override
    public MapCodec<? extends LuckyCondition> codec() {
        return MyAddonConditions.HEALTH_BELOW;
    }

    @Override
    public boolean test(LuckyContext context) {
        return context.player() != null && context.player().getHealth() <= threshold;
    }
}

// Register into ModRegistries.LUCKY_CONDITION_TYPE:
Registry.register(
    ModRegistries.LUCKY_CONDITION_TYPE,
    Identifier.fromNamespaceAndPath("my_addon", "health_below"),
    PlayerHealthBelowCondition.CODEC
);
```

---

## 4. Subscribing to Lifecycle Events (`LuckyEvents`)

`LuckyEvents` exposes four Fabric events fired around every pool roll and outcome run:

| Event | Signature & Behavior |
|---|---|
| `LuckyEvents.MODIFY_LUCK` | `(poolId, context, currentLuck) -> int` — modify luck dynamically (e.g. biome curses, player stats, server events). |
| `LuckyEvents.FILTER_CANDIDATES` | `(poolId, pool, context, candidates) -> void` — mutate, re-weight, or prune eligible `WeightedCandidate` entries before picking. |
| `LuckyEvents.BEFORE_EXECUTE` | `(poolId, outcomeId, outcome, context) -> boolean` — inspect or veto (`return false`) an outcome right before `effect.execute(...)`. |
| `LuckyEvents.AFTER_EXECUTE` | `(poolId, outcomeId, outcome, context, succeeded) -> void` — observe completion, log stats, or grant combo rewards. |

```java
LuckyEvents.MODIFY_LUCK.register((poolId, ctx, luck) -> {
    if (ctx.level().isThundering() && ctx.triggerSource() == LuckyTriggerSource.BLOCK_BREAK) {
        return luck - 15;
    }
    return luck;
});

LuckyEvents.BEFORE_EXECUTE.register((poolId, outcomeId, outcome, ctx) -> {
    // Example: protect spawn region
    return ctx.pos().distSqr(BlockPos.ZERO) > 256 || ctx.triggerSource() == LuckyTriggerSource.COMMAND;
});
```

---

## 5. Subclassing `LuckyBlock` & Attaching Context Extras

Override `LuckyBlock#createLuckyContext` to attach structured metadata via `context.withExtra(key, value)` that your custom `LuckyEffect` / `LuckyCondition` codecs can read with `context.getExtra(key, MyType.class)`:

```java
public class CustomLuckyBlock extends LuckyBlock {
    public static final Identifier FACTION_KEY = Identifier.fromNamespaceAndPath("my_addon", "faction");

    public CustomLuckyBlock(Properties props) {
        super(props, new LuckyData(Identifier.fromNamespaceAndPath("my_addon", "faction_pool"), 0));
    }

    @Override
    protected LuckyContext createLuckyContext(
            ServerLevel level, BlockPos pos, BlockState state,
            @Nullable Player player, ItemStack tool, LuckyData data, LuckyTriggerSource source
    ) {
        return super.createLuckyContext(level, pos, state, player, tool, data, source)
                .withExtra(FACTION_KEY, "arcane");
    }
}
```
