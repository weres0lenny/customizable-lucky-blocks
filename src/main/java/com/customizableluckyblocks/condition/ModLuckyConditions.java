package com.customizableluckyblocks.condition;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.condition.impl.AllOfCondition;
import com.customizableluckyblocks.condition.impl.AnyOfCondition;
import com.customizableluckyblocks.condition.impl.BiomeCondition;
import com.customizableluckyblocks.condition.impl.BlockMatchesCondition;
import com.customizableluckyblocks.condition.impl.ChanceCondition;
import com.customizableluckyblocks.condition.impl.DimensionCondition;
import com.customizableluckyblocks.condition.impl.HasPlayerCondition;
import com.customizableluckyblocks.condition.impl.LuckRangeCondition;
import com.customizableluckyblocks.condition.impl.NotCondition;
import com.customizableluckyblocks.condition.impl.PredicateCondition;
import com.customizableluckyblocks.condition.impl.SkyVisibleCondition;
import com.customizableluckyblocks.condition.impl.TimeOfDayCondition;
import com.customizableluckyblocks.condition.impl.TriggerSourceCondition;
import com.customizableluckyblocks.condition.impl.WeatherCondition;
import com.customizableluckyblocks.condition.impl.YLevelCondition;
import com.customizableluckyblocks.registry.ModRegistries;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;

/**
 * Built-in {@link LuckyCondition} codecs registered under {@code customizable_lucky_blocks:*}.
 */
public final class ModLuckyConditions {
	public static final MapCodec<AllOfCondition> ALL_OF = register("all_of", AllOfCondition.CODEC);
	public static final MapCodec<AnyOfCondition> ANY_OF = register("any_of", AnyOfCondition.CODEC);
	public static final MapCodec<NotCondition> NOT = register("not", NotCondition.CODEC);
	public static final MapCodec<ChanceCondition> CHANCE = register("chance", ChanceCondition.CODEC);
	public static final MapCodec<LuckRangeCondition> LUCK_RANGE = register("luck_range", LuckRangeCondition.CODEC);
	public static final MapCodec<DimensionCondition> DIMENSION = register("dimension", DimensionCondition.CODEC);
	public static final MapCodec<BiomeCondition> BIOME = register("biome", BiomeCondition.CODEC);
	public static final MapCodec<YLevelCondition> Y_LEVEL = register("y_level", YLevelCondition.CODEC);
	public static final MapCodec<SkyVisibleCondition> SKY_VISIBLE = register("sky_visible", SkyVisibleCondition.CODEC);
	public static final MapCodec<WeatherCondition> WEATHER = register("weather", WeatherCondition.CODEC);
	public static final MapCodec<TimeOfDayCondition> TIME_OF_DAY = register("time_of_day", TimeOfDayCondition.CODEC);
	public static final MapCodec<HasPlayerCondition> HAS_PLAYER = register("has_player", HasPlayerCondition.CODEC);
	public static final MapCodec<TriggerSourceCondition> TRIGGER_SOURCE = register("trigger_source", TriggerSourceCondition.CODEC);
	public static final MapCodec<BlockMatchesCondition> BLOCK_MATCHES = register("block_matches", BlockMatchesCondition.CODEC);
	public static final MapCodec<PredicateCondition> PREDICATE = register("predicate", PredicateCondition.CODEC);

	private ModLuckyConditions() {
	}

	private static <T extends LuckyCondition> MapCodec<T> register(String name, MapCodec<T> codec) {
		return Registry.register(ModRegistries.LUCKY_CONDITION_TYPE, CustomizableLuckyBlocks.id(name), codec);
	}

	public static void initialize() {
	}
}
