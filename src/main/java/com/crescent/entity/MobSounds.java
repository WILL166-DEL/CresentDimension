package com.crescent.entity;

import com.crescent.Fx;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

/** Picks fitting vanilla sounds for each creature. */
final class MobSounds {
	private MobSounds() {}

	static SoundEvent get(Entity mob, String kind) {
		String base = switch (BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath()) {
			case "moon_grazer" -> "entity.goat";
			case "lunar_moth" -> "entity.bat";
			case "pebble_shell" -> "entity.turtle";
			case "crescent_wisp" -> "entity.allay";
			case "eclipse_stag" -> "entity.horse";
			case "dusk_kin" -> "entity.wandering_trader";
			case "umbral_stalker" -> "entity.wolf";
			case "spore_hulk" -> "entity.ravager";
			case "crescent_warden" -> "entity.warden";
			case "eclipse_sovereign" -> "entity.ender_dragon";
			default -> "entity.cod";
		};
		if (kind.equals("ambient")) {
			if (base.equals("entity.allay")) return Fx.event("block.amethyst_block.chime");
			if (base.equals("entity.turtle")) return Fx.event("entity.turtle.ambient_land");
			if (base.equals("entity.wolf")) return Fx.event("entity.ravager.roar");
			if (base.equals("entity.cod")) return null;
		}
		return Fx.event(base + "." + kind);
	}
}
