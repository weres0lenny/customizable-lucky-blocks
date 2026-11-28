package com.customizableluckyblocks.condition;

import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.registry.ModRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;

/**
 * Predicate evaluated against a {@link LuckyContext} to gate outcomes or {@code conditional} effects.
 */
public interface LuckyCondition {
	Codec<LuckyCondition> CODEC = Codec.lazyInitialized(() ->
			ModRegistries.LUCKY_CONDITION_TYPE.byNameCodec()
					.dispatch(LuckyCondition::codec, Function.identity())
	);

	MapCodec<? extends LuckyCondition> codec();

	boolean test(LuckyContext context);
}
