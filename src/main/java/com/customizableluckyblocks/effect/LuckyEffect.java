package com.customizableluckyblocks.effect;

import com.customizableluckyblocks.registry.ModRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;

public interface LuckyEffect {
	Codec<LuckyEffect> CODEC = Codec.lazyInitialized(() ->
			ModRegistries.LUCKY_EFFECT_TYPE.byNameCodec()
					.dispatch(LuckyEffect::codec, Function.identity())
	);

	MapCodec<? extends LuckyEffect> codec();

	void execute(LuckyContext context);
}
