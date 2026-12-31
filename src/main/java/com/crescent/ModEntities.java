package com.crescent;

import com.crescent.entity.*;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEntities {
	public static final Map<String, EntityType<? extends Mob>> ALL = new LinkedHashMap<>();

	public static final EntityType<PassiveCreature> MOON_GRAZER = reg("moon_grazer", PassiveCreature::new, MobCategory.CREATURE, 0.95f, 1.5f, 25, 0.2, 0);
	public static final EntityType<CrescentFlyer> LUNAR_MOTH = reg("lunar_moth", CrescentFlyer::new, MobCategory.CREATURE, 0.8f, 0.6f, 6, 0.1, 0);
	public static final EntityType<CrescentFish> GLIMMER_FIN = reg("glimmer_fin", CrescentFish::new, MobCategory.WATER_AMBIENT, 0.5f, 0.5f, 4, 0.6, 0);
	public static final EntityType<PassiveCreature> PEBBLE_SHELL = reg("pebble_shell", PassiveCreature::new, MobCategory.CREATURE, 1, 0.95f, 24, 0.14, 0);
	public static final EntityType<CrescentFlyer> CRESCENT_WISP = reg("crescent_wisp", CrescentFlyer::new, MobCategory.CREATURE, 0.6f, 0.9f, 10, 0.1, 0);
	public static final EntityType<NeutralCreature> ECLIPSE_STAG = reg("eclipse_stag", NeutralCreature::new, MobCategory.CREATURE, 0.95f, 2.1f, 44, 0.26, 7);
	public static final EntityType<PassiveCreature> DUSK_KIN = reg("dusk_kin", PassiveCreature::new, MobCategory.CREATURE, 0.6f, 2, 30, 0.24, 0);
	public static final EntityType<CrescentMonster> UMBRAL_STALKER = reg("umbral_stalker", CrescentMonster::new, MobCategory.MONSTER, 0.9f, 1.3f, 35, 0.33, 7);
	public static final EntityType<CrescentMonster> SPORE_HULK = reg("spore_hulk", CrescentMonster::new, MobCategory.MONSTER, 1.6f, 2.7f, 70, 0.21, 10);
	public static final EntityType<RiftWeaver> RIFT_WEAVER = reg("rift_weaver", RiftWeaver::new, MobCategory.MONSTER, 1.5f, 1, 32, 0.32, 6);
	public static final EntityType<CrescentWarden> CRESCENT_WARDEN = reg("crescent_warden", CrescentWarden::new, MobCategory.MONSTER, 1.7f, 4, 350, 0.27, 18);
	public static final EntityType<EclipseSovereign> ECLIPSE_SOVEREIGN = reg("eclipse_sovereign", EclipseSovereign::new, MobCategory.MONSTER, 3.4f, 7.2f, 1000, 0.31, 12);
	private static final ResourceKey<EntityType<?>> CHAKRAM_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CrescentMod.id("twilight_chakram"));
	public static final EntityType<ChakramEntity> TWILIGHT_CHAKRAM = Registry.register(BuiltInRegistries.ENTITY_TYPE, CHAKRAM_KEY,
			EntityType.Builder.<ChakramEntity>of(ChakramEntity::new, MobCategory.MISC).sized(0.9f, 0.25f).clientTrackingRange(8).updateInterval(1).fireImmune().build(CHAKRAM_KEY));

	private ModEntities() {}

	private static <T extends Mob> EntityType<T> reg(String name, EntityType.EntityFactory<T> factory, MobCategory category,
			float width, float height, double health, double speed, double damage) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, CrescentMod.id(name));
		boolean main = name.equals("eclipse_sovereign"), boss = main || name.equals("crescent_warden");
		EntityType.Builder<T> builder = EntityType.Builder.of(factory, category).sized(width, height).clientTrackingRange(10);
		if (boss) builder.fireImmune();
		EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
		FabricDefaultAttributeRegistry.register(type, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.FLYING_SPEED, 0.14).add(Attributes.FOLLOW_RANGE, main ? 80 : boss ? 48 : 28)
				.add(Attributes.ARMOR, main ? 14 : boss ? 10 : name.equals("pebble_shell") ? 12 : 0).add(Attributes.KNOCKBACK_RESISTANCE, main ? 1 : boss ? 0.95 : name.equals("spore_hulk") ? 0.6 : 0)
				.add(Attributes.STEP_HEIGHT, main ? 2.1 : 1.0));
		ALL.put(name, type);
		return type;
	}

	public static void initialize() {}
}
