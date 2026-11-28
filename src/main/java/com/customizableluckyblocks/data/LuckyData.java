package com.customizableluckyblocks.data;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record LuckyData(Identifier pool, int luck) {
	public static final int MIN_LUCK = -100;
	public static final int MAX_LUCK = 100;
	public static final Identifier DEFAULT_POOL = CustomizableLuckyBlocks.id("default");
	public static final LuckyData DEFAULT = new LuckyData(DEFAULT_POOL, 0);

	public static final Codec<LuckyData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.optionalFieldOf("pool", DEFAULT_POOL).forGetter(LuckyData::pool),
			Codec.intRange(MIN_LUCK, MAX_LUCK).optionalFieldOf("luck", 0).forGetter(LuckyData::luck)
	).apply(instance, LuckyData::new));

	public static final StreamCodec<ByteBuf, LuckyData> STREAM_CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, LuckyData::pool,
			ByteBufCodecs.VAR_INT, LuckyData::luck,
			LuckyData::new
	);

	public LuckyData {
		pool = pool == null ? DEFAULT_POOL : pool;
		luck = Math.clamp(luck, MIN_LUCK, MAX_LUCK);
	}

	public LuckyData withPool(Identifier newPool) {
		return new LuckyData(newPool, this.luck);
	}

	public LuckyData withLuck(int newLuck) {
		return new LuckyData(this.pool, newLuck);
	}
}
