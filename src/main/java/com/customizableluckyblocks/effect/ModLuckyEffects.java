package com.customizableluckyblocks.effect;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.impl.AreaEffectAction;
import com.customizableluckyblocks.effect.impl.CommandEffect;
import com.customizableluckyblocks.effect.impl.ConditionalEffect;
import com.customizableluckyblocks.effect.impl.DelayEffect;
import com.customizableluckyblocks.effect.impl.DropLootEffect;
import com.customizableluckyblocks.effect.impl.ExplodeEffect;
import com.customizableluckyblocks.effect.impl.FillBlocksEffect;
import com.customizableluckyblocks.effect.impl.GiveItemsEffect;
import com.customizableluckyblocks.effect.impl.IgniteEffect;
import com.customizableluckyblocks.effect.impl.KnockbackEffect;
import com.customizableluckyblocks.effect.impl.LightningEffect;
import com.customizableluckyblocks.effect.impl.MessageEffect;
import com.customizableluckyblocks.effect.impl.MobEffectAction;
import com.customizableluckyblocks.effect.impl.ParticlesEffect;
import com.customizableluckyblocks.effect.impl.PlaceBlockEffect;
import com.customizableluckyblocks.effect.impl.PlaceStructureEffect;
import com.customizableluckyblocks.effect.impl.RandomChoiceEffect;
import com.customizableluckyblocks.effect.impl.RepeatEffect;
import com.customizableluckyblocks.effect.impl.RunFunctionEffect;
import com.customizableluckyblocks.effect.impl.RunOutcomeEffect;
import com.customizableluckyblocks.effect.impl.SequenceEffect;
import com.customizableluckyblocks.effect.impl.SetDifficultyEffect;
import com.customizableluckyblocks.effect.impl.SetTimeEffect;
import com.customizableluckyblocks.effect.impl.ShootProjectileEffect;
import com.customizableluckyblocks.effect.impl.SoundEffect;
import com.customizableluckyblocks.effect.impl.SpawnEntityEffect;
import com.customizableluckyblocks.effect.impl.SpawnFallingBlockEffect;
import com.customizableluckyblocks.effect.impl.TeleportEffect;
import com.customizableluckyblocks.effect.impl.TriggerPoolEffect;
import com.customizableluckyblocks.registry.ModRegistries;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;

public final class ModLuckyEffects {
	public static final MapCodec<DropLootEffect> DROP_LOOT = register("drop_loot", DropLootEffect.CODEC);
	public static final MapCodec<GiveItemsEffect> GIVE_ITEMS = register("give_items", GiveItemsEffect.CODEC);
	public static final MapCodec<SpawnEntityEffect> SPAWN_ENTITY = register("spawn_entity", SpawnEntityEffect.CODEC);
	public static final MapCodec<PlaceBlockEffect> PLACE_BLOCK = register("place_block", PlaceBlockEffect.CODEC);
	public static final MapCodec<FillBlocksEffect> FILL_BLOCKS = register("fill_blocks", FillBlocksEffect.CODEC);
	public static final MapCodec<ExplodeEffect> EXPLODE = register("explode", ExplodeEffect.CODEC);
	public static final MapCodec<MobEffectAction> MOB_EFFECT = register("mob_effect", MobEffectAction.CODEC);
	public static final MapCodec<LightningEffect> LIGHTNING = register("lightning", LightningEffect.CODEC);
	public static final MapCodec<MessageEffect> MESSAGE = register("message", MessageEffect.CODEC);
	public static final MapCodec<SoundEffect> SOUND = register("sound", SoundEffect.CODEC);
	public static final MapCodec<ParticlesEffect> PARTICLES = register("particles", ParticlesEffect.CODEC);
	public static final MapCodec<CommandEffect> COMMAND = register("command", CommandEffect.CODEC);
	public static final MapCodec<SequenceEffect> SEQUENCE = register("sequence", SequenceEffect.CODEC);
	public static final MapCodec<RandomChoiceEffect> RANDOM_CHOICE = register("random_choice", RandomChoiceEffect.CODEC);
	public static final MapCodec<TriggerPoolEffect> TRIGGER_POOL = register("trigger_pool", TriggerPoolEffect.CODEC);

	public static final MapCodec<DelayEffect> DELAY = register("delay", DelayEffect.CODEC);
	public static final MapCodec<SpawnFallingBlockEffect> SPAWN_FALLING_BLOCK = register("spawn_falling_block", SpawnFallingBlockEffect.CODEC);
	public static final MapCodec<SetTimeEffect> SET_TIME = register("set_time", SetTimeEffect.CODEC);
	public static final MapCodec<SetDifficultyEffect> SET_DIFFICULTY = register("set_difficulty", SetDifficultyEffect.CODEC);
	public static final MapCodec<PlaceStructureEffect> PLACE_STRUCTURE = register("place_structure", PlaceStructureEffect.CODEC);
	public static final MapCodec<KnockbackEffect> KNOCKBACK = register("knockback", KnockbackEffect.CODEC);
	public static final MapCodec<IgniteEffect> IGNITE = register("ignite", IgniteEffect.CODEC);
	public static final MapCodec<ShootProjectileEffect> SHOOT_PROJECTILE = register("shoot_projectile", ShootProjectileEffect.CODEC);
	public static final MapCodec<ConditionalEffect> CONDITIONAL = register("conditional", ConditionalEffect.CODEC);
	public static final MapCodec<RepeatEffect> REPEAT = register("repeat", RepeatEffect.CODEC);
	public static final MapCodec<RunOutcomeEffect> RUN_OUTCOME = register("run_outcome", RunOutcomeEffect.CODEC);
	public static final MapCodec<RunFunctionEffect> RUN_FUNCTION = register("run_function", RunFunctionEffect.CODEC);
	public static final MapCodec<TeleportEffect> TELEPORT = register("teleport", TeleportEffect.CODEC);
	public static final MapCodec<AreaEffectAction> AREA_EFFECT = register("area_effect", AreaEffectAction.CODEC);

	private ModLuckyEffects() {
	}

	private static <T extends LuckyEffect> MapCodec<T> register(String name, MapCodec<T> codec) {
		return Registry.register(ModRegistries.LUCKY_EFFECT_TYPE, CustomizableLuckyBlocks.id(name), codec);
	}

	public static void initialize() {
	}
}
