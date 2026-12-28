package com.crescent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.phys.Vec3;

/** What each armor piece and each full set does. Checked twice a second. */
public final class ArmorPowers {
	private static final Map<String, Long> COOLDOWNS = new HashMap<>();
	/** Players who can fly only because of Starforged armor, so taking it off ends the flight. */
	private static final Set<UUID> FLYING = new HashSet<>();

	private ArmorPowers() {}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 != 0) return;
			for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.isAlive()) tick(p);
		});
	}

	public static boolean ready(ServerPlayer p, String power, int ticks) {
		long now = p.level().getServer().getTickCount();
		Long until = COOLDOWNS.get(p.getStringUUID() + power);
		if (until != null && now < until && until - now <= ticks) return false;
		COOLDOWNS.put(p.getStringUUID() + power, now + ticks);
		return true;
	}

	private static boolean has(ServerPlayer p, ArmorSet set, EquipmentSlot slot, ArmorType type) {
		return p.getItemBySlot(slot).is(ModItems.ARMOR.get(set).get(type));
	}

	private static void tick(ServerPlayer p) {
		ServerLevel level = p.level();
		boolean starforged = false;
		for (ArmorSet set : ArmorSet.values()) {
			boolean head = has(p, set, EquipmentSlot.HEAD, ArmorType.HELMET), chest = has(p, set, EquipmentSlot.CHEST, ArmorType.CHESTPLATE);
			boolean legs = has(p, set, EquipmentSlot.LEGS, ArmorType.LEGGINGS), feet = has(p, set, EquipmentSlot.FEET, ArmorType.BOOTS);
			if (!head && !chest && !legs && !feet) continue;
			boolean full = head && chest && legs && feet;
			if (head) Fx.effect(p, MobEffects.NIGHT_VISION, 260, 0);
			switch (set) {
				case MOONWEAVE -> {
					if (feet) Fx.effect(p, MobEffects.SPEED, 30, 0);
					if (legs) Fx.effect(p, MobEffects.JUMP_BOOST, 30, 0);
					if (full && p.isShiftKeyDown()) Fx.effect(p, MobEffects.INVISIBILITY, 30, 0);
					if (full && (level.dimension() == CrescentPortal.CRESCENT || level.isDarkOutside())) Fx.effect(p, MobEffects.REGENERATION, 60, 0);
				}
				case CELESTITE -> {
					if (feet) Fx.effect(p, MobEffects.SPEED, 30, 1);
					if (legs) Fx.effect(p, MobEffects.JUMP_BOOST, 30, 1);
					if (chest && !p.onGround() && p.getDeltaMovement().y < 0 && p.fallDistance > 2) Fx.effect(p, MobEffects.SLOW_FALLING, 30, 0);
					if (full && p.isShiftKeyDown() && p.onGround() && ready(p, "leap", 40)) {
						Vec3 look = p.getLookAngle();
						Fx.launch(p, new Vec3(look.x * 0.9, 1.45, look.z * 0.9));
						Fx.puff(level, ParticleTypes.CLOUD, p.position(), 30, 0.4, 0.08);
						Fx.ring(level, Fx.dust(Fx.MOON, 1.4f), p.position().add(0, 0.2, 0), 1.6, 28);
						Fx.sound(level, p.position(), "item.trident.riptide_1", 0.8f, 1.5f);
					}
				}
				case ECLIPSE -> {
					if (chest) Fx.effect(p, MobEffects.FIRE_RESISTANCE, 30, 0);
					if (legs || full) Fx.effect(p, MobEffects.STRENGTH, 30, full ? 1 : 0);
					if (feet) Fx.effect(p, MobEffects.SPEED, 30, 0);
					if (full && p.level().getServer().getTickCount() % 40 == 0) {
						boolean burned = false;
						for (LivingEntity e : Fx.near(p, level, p.position(), 4.5)) {
							if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
							e.igniteForSeconds(4);
							Fx.hurt(p, e, 3);
							burned = true;
						}
						if (burned) Fx.ring(level, ParticleTypes.FLAME, p.position().add(0, 0.6, 0), 3, 40);
					}
				}
				case AXOLOTL -> {
					if (head) Fx.effect(p, MobEffects.WATER_BREATHING, 30, 0);
					if (legs && p.isInWater()) Fx.effect(p, MobEffects.DOLPHINS_GRACE, 30, 0);
					if (feet) { Fx.effect(p, MobEffects.SPEED, 30, 1); if (!p.isShiftKeyDown() && p.fallDistance > 2) Fx.effect(p, MobEffects.SLOW_FALLING, 30, 0); }
					if (chest && p.getHealth() <= 15 && p.getHealth() < p.getMaxHealth() * 0.6f && ready(p, "play_dead", 900)) {
						Fx.effect(p, MobEffects.REGENERATION, 100, 3);
						Fx.effect(p, MobEffects.INVISIBILITY, 100, 0);
						Fx.puff(level, Fx.dust(Fx.MAGENTA, 1.6f), p.position().add(0, 1, 0), 40, 0.5, 0);
						Fx.sound(level, p.position(), "entity.axolotl.idle_air", 1, 0.8f);
					}
					if (full) { Fx.effect(p, MobEffects.HEALTH_BOOST, 60, 9); Fx.effect(p, MobEffects.RESISTANCE, 30, 2); }
				}
				case STARFORGED -> {
					if (head) Fx.effect(p, MobEffects.WATER_BREATHING, 30, 0);
					if (chest) Fx.effect(p, MobEffects.FIRE_RESISTANCE, 30, 0);
					if (legs) Fx.effect(p, MobEffects.STRENGTH, 30, 1);
					if (feet) Fx.effect(p, MobEffects.SPEED, 30, 1);
					if (full) {
						starforged = true;
						Fx.effect(p, MobEffects.HEALTH_BOOST, 60, 9);
						Fx.effect(p, MobEffects.RESISTANCE, 30, 1);
						if (p.getHealth() < 9 && ready(p, "rebirth", 1200)) {
							p.setHealth(p.getMaxHealth());
							Fx.effect(p, MobEffects.ABSORPTION, 400, 4);
							Fx.puff(level, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 120, 0.6, 0.5);
							Fx.sound(level, p.position(), "item.totem.use", 1, 1.2f);
							for (LivingEntity e : Fx.near(p, level, p.position(), 9)) { Fx.hurt(p, e, 12); Fx.pull(e, p.position(), -1.8, 0.6); }
						}
						if (p.getAbilities().flying) Fx.puff(level, Fx.dust(Fx.MOON, 1.1f), p.position(), 4, 0.25, 0);
					}
				}
			}
		}
		updateFlight(p, starforged);
	}

	private static void updateFlight(ServerPlayer p, boolean wearing) {
		if (p.isCreative() || p.isSpectator()) { FLYING.remove(p.getUUID()); return; }
		if (wearing && !p.getAbilities().mayfly) {
			p.getAbilities().mayfly = true;
			p.onUpdateAbilities();
			FLYING.add(p.getUUID());
		} else if (wearing) {
			FLYING.add(p.getUUID());
		} else if (FLYING.remove(p.getUUID())) {
			p.getAbilities().mayfly = false;
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			Fx.effect(p, MobEffects.SLOW_FALLING, 160, 0);
		}
	}
}
