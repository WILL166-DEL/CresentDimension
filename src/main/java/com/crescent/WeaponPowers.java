package com.crescent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The special powers of all 16 weapons. */
public final class WeaponPowers {
	private static final Map<UUID, Integer> TIDAL_HITS = new HashMap<>();
	private static final String BUBBLE = "crescent_bubble", LUNAR = "crescent_lunar";
	private static final int[] AURORA = {Fx.TEAL, Fx.CYAN, Fx.VIOLET, Fx.MAGENTA};
	private static final List<Holder<MobEffect>> BLESSINGS = List.of(MobEffects.REGENERATION, MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.RESISTANCE, MobEffects.ABSORPTION);

	private WeaponPowers() {}

	public static void register() {
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			// Only full-strength swings trigger powers, so fast clicking gives nothing extra.
			if (player instanceof ServerPlayer sp && entity instanceof LivingEntity target && target.isAlive()
					&& sp.getAttackStrengthScale(0.5f) > 0.85f) onHit(sp, target);
			return InteractionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
				ItemStack stack = sp.getItemInHand(hand);
				if (!sp.getCooldowns().isOnCooldown(stack)) {
					int cooldown = onUse(sp, stack.getItem());
					if (cooldown > 0) {
						sp.getCooldowns().addCooldown(stack, cooldown);
						return InteractionResult.SUCCESS_SERVER;
					}
				}
			}
			return InteractionResult.PASS;
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && arrow.tickCount == 0 && arrow.getOwner() instanceof ServerPlayer p) {
				if (holds(p, ModItems.BUBBLE_STREAM_BOW)) arrow.addTag(BUBBLE);
				else if (holds(p, ModItems.LUNAR_PHASE_BOW)) arrow.addTag(LUNAR);
				else return;
				trackArrow(p, arrow);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, taken, blocked) -> {
			Entity direct = source.getDirectEntity();
			if (blocked || !(direct instanceof AbstractArrow) || !(source.getEntity() instanceof ServerPlayer p) || !target.isAlive()) return;
			if (direct.entityTags().contains(BUBBLE)) { direct.removeTag(BUBBLE); bubble(p, target); }
			else if (direct.entityTags().contains(LUNAR)) { direct.removeTag(LUNAR); moonstrike(p, target); }
		});
	}

	private static boolean holds(ServerPlayer p, Item item) { return p.getMainHandItem().is(item) || p.getOffhandItem().is(item); }

	// ------------------------------------------------------------------ hits
	private static void onHit(ServerPlayer p, LivingEntity target) {
		ServerLevel level = p.level();
		Item held = p.getMainHandItem().getItem();
		Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);
		if (held == ModItems.TIDAL_FANG_SWORD) {
			if (TIDAL_HITS.merge(p.getUUID(), 1, Integer::sum) % 3 != 0) return;
			p.heal(4);
			wave(level, at, Fx.CYAN, 4);
			Fx.puff(level, ParticleTypes.SPLASH, at, 60, 1.2, 0.2);
			Fx.sound(level, at, "entity.player.splash.high_speed", 0.9f, 1.2f);
			for (LivingEntity e : Fx.near(p, level, at, 4)) if (e != target) { Fx.hurt(p, e, 6); Fx.pull(e, at, -0.7, 0.35); }
		} else if (held == ModItems.CRESCENT_SCYTHE) {
			for (int i = -8; i <= 8; i++) {
				double a = Math.toRadians(p.getYRot() + 90 + i * 9);
				Fx.puff(level, Fx.dust(i % 2 == 0 ? Fx.VIOLET : Fx.CYAN, 1.3f), p.position().add(Math.cos(a) * 3.4, 1.1, Math.sin(a) * 3.4), 2, 0.05, 0);
			}
			for (LivingEntity e : Fx.near(p, level, at, 5)) { if (e != target) Fx.hurt(p, e, 4); Fx.pull(e, p.position(), 0.7, 0.2); }
		} else if (held == ModItems.STARFALL_WARHAMMER) {
			wave(level, at.add(0, -0.4, 0), Fx.MOON, 4);
			Fx.sound(level, at, "item.mace.smash_ground", 1, 0.9f);
			for (LivingEntity e : Fx.near(p, level, at, 4)) if (e != target) { Fx.hurt(p, e, 6); Fx.pull(e, at, -1.2, 0.45); }
		} else if (held == ModItems.RIFT_SILK_DAGGERS) {
			Fx.effect(target, MobEffects.POISON, 80, 1);
			Fx.puff(level, Fx.dust(Fx.MAGENTA, 0.9f), at, 10, 0.3, 0);
		} else if (held == ModItems.ECLIPSE_KATANA) {
			Fx.effect(target, MobEffects.WITHER, 60, 0);
			Fx.puff(level, ParticleTypes.SMALL_FLAME, at, 8, 0.3, 0.02);
		} else if (held == ModItems.GRAVITY_MAUL) {
			Fx.effect(target, MobEffects.SLOWNESS, 60, 2);
			Fx.puff(level, ParticleTypes.REVERSE_PORTAL, at, 40, 0.5, 0.1);
		} else if (held == ModItems.COMET_SPEAR) {
			target.igniteForSeconds(3);
		} else if (held == ModItems.AURORA_BLADE && p.getRandom().nextInt(4) == 0) {
			Fx.effect(p, BLESSINGS.get(p.getRandom().nextInt(BLESSINGS.size())), 120, 1);
			for (int c : AURORA) Fx.puff(level, Fx.dust(c, 1.2f), p.position().add(0, 1, 0), 8, 0.5, 0);
			Fx.sound(level, p.position(), "block.amethyst_block.chime", 1, 1.4f);
		}
	}

	// ------------------------------------------------------------------ right-click. Returns the cooldown in ticks, or 0.
	private static int onUse(ServerPlayer p, Item item) {
		ServerLevel level = p.level();
		Vec3 start = p.position().add(0, 1, 0);
		if (item == ModItems.LEVIATHANS_GILL_TRIDENT) {
			Fx.launch(p, p.getLookAngle().scale(1.9).add(0, 0.25, 0));
			Fx.sound(level, start, "item.trident.riptide_2", 1, 1);
			for (LivingEntity e : Fx.near(p, level, start, 7)) { Fx.hurt(p, e, 5); Fx.pull(e, p.position(), 1.3, 0.3); }
			trail(p, 12, Fx.CYAN);
			return 60;
		}
		if (item == ModItems.ECLIPSE_GLAIVE) {
			Vec3 to = Fx.dash(p, 9).add(0, 1, 0);
			Fx.line(level, ParticleTypes.SMOKE, start, to, 0.2);
			Fx.line(level, Fx.dust(Fx.EMBER, 1.2f), start, to, 0.3);
			for (LivingEntity e : Fx.onLine(p, level, start, to, 1)) { Fx.hurt(p, e, 8); e.igniteForSeconds(3); }
			Fx.effect(p, MobEffects.INVISIBILITY, 40, 0);
			Fx.effect(p, MobEffects.RESISTANCE, 40, 1);
			Fx.sound(level, to, "entity.enderman.teleport", 1, 0.7f);
			return 80;
		}
		if (item == ModItems.RIFT_SILK_DAGGERS) {
			Vec3 end = p.getEyePosition().add(p.getLookAngle().scale(14));
			LivingEntity best = null;
			for (LivingEntity e : Fx.onLine(p, level, p.getEyePosition(), end, 0.6))
				if (best == null || e.distanceToSqr(p) < best.distanceToSqr(p)) best = e;
			if (best == null) return 0;
			Vec3 behind = best.position().subtract(best.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4));
			if (!level.noCollision(p, p.getBoundingBox().move(behind.subtract(p.position())))) behind = best.position();
			Fx.puff(level, ParticleTypes.REVERSE_PORTAL, start, 40, 0.4, 0.1);
			p.teleportTo(level, behind.x, behind.y, behind.z, Set.of(), best.getYRot(), 10, true);
			Fx.hurt(p, best, 5);
			Fx.effect(best, MobEffects.SLOWNESS, 40, 3);
			Fx.sound(level, behind, "entity.enderman.teleport", 1, 1.6f);
			return 70;
		}
		if (item == ModItems.VOID_SIPHON_STAFF) {
			List<LivingEntity> near = Fx.near(p, level, start, 9);
			for (LivingEntity e : near) {
				Fx.hurt(p, e, 5);
				Fx.pull(e, p.position(), 0.9, 0.25);
				Fx.line(level, Fx.dust(Fx.VIOLET, 1.1f), e.position().add(0, 1, 0), start, 0.3);
			}
			p.heal(Math.min(12, near.size() * 2f));
			Fx.sound(level, start, "entity.evoker.cast_spell", 1, 0.8f);
			return 90;
		}
		if (item == ModItems.COMET_SPEAR) {
			Vec3 dir = p.getLookAngle();
			Set<UUID> hit = new HashSet<>();
			Fx.sound(level, start, "item.firecharge.use", 1, 0.8f);
			Tasks.run(14, t -> {
				if (!p.isAlive() || p.isRemoved() || p.level() != level) return false;
				Fx.launch(p, dir.scale(1.5));
				p.resetFallDistance();
				Vec3 c = p.position().add(0, 1, 0);
				Fx.puff(level, ParticleTypes.FLAME, c, 10, 0.3, 0.02);
				Fx.puff(level, Fx.dust(Fx.CYAN, 1.8f), c, 8, 0.35, 0);
				Fx.puff(level, ParticleTypes.END_ROD, c, 3, 0.2, 0.05);
				for (LivingEntity e : Fx.near(p, level, c, 2.2)) if (hit.add(e.getUUID())) { Fx.hurt(p, e, 12); e.igniteForSeconds(4); Fx.pull(e, c, -1, 0.5); }
				return true;
			});
			return 110;
		}
		if (item == ModItems.ECLIPSE_KATANA) {
			Vec3 to = Fx.dash(p, 11).add(0, 1, 0);
			List<LivingEntity> cut = Fx.onLine(p, level, start, to, 1.3);
			Fx.line(level, ParticleTypes.LARGE_SMOKE, start, to, 0.4);
			Fx.sound(level, to, "item.trident.throw", 1, 1.7f);
			// The cuts land a moment after the dash.
			Tasks.later(8, () -> {
				for (LivingEntity e : cut) {
					if (!e.isAlive()) continue;
					Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
					for (int k = 0; k < 3; k++) {
						double a = e.getRandom().nextDouble() * Math.PI;
						Vec3 d = new Vec3(Math.cos(a) * 1.6, (e.getRandom().nextDouble() - 0.5) * 2, Math.sin(a) * 1.6);
						Fx.line(level, Fx.dust(Fx.EMBER, 1), c.subtract(d), c.add(d), 0.12);
					}
					Fx.puff(level, ParticleTypes.SWEEP_ATTACK, c, 2, 0.3, 0);
					Fx.hurt(p, e, 15);
					Fx.effect(e, MobEffects.BLINDNESS, 60, 0);
				}
				Fx.sound(level, to, "entity.player.attack.sweep", 1, 0.6f);
			});
			return 100;
		}
		if (item == ModItems.MOONBREAKER_AXE) {
			Vec3 dir = p.getLookAngle().multiply(1, 0.35, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
			Set<UUID> hit = new HashSet<>();
			Fx.sound(level, start, "entity.player.attack.sweep", 1.2f, 0.5f);
			Tasks.run(18, t -> {
				Vec3 c = start.add(dir.scale(1.5 + t * 1.1));
				for (int i = -7; i <= 7; i++) {
					double s = i / 7.0;
					Vec3 q = c.add(side.scale(s * 2.7)).subtract(dir.scale(s * s * 1.6));
					Fx.puff(level, Fx.dust(i % 2 == 0 ? Fx.MOON : Fx.CYAN, 1.5f), q, 1, 0.03, 0);
				}
				for (LivingEntity e : Fx.near(p, level, c, 2.8)) if (hit.add(e.getUUID())) { Fx.hurt(p, e, 13); Fx.launch(e, dir.scale(1).add(0, 0.4, 0)); }
				return true;
			});
			return 90;
		}
		if (item == ModItems.STARCALLER_STAFF) {
			Vec3 aim = Fx.aimAtTarget(p, 40);
			Fx.sound(level, start, "block.beacon.power_select", 1, 1.6f);
			Fx.ring(level, ParticleTypes.END_ROD, aim.add(0, 0.2, 0), 5, 50);
			for (int i = 0; i < 10; i++) {
				Vec3 spot = aim.add((p.getRandom().nextDouble() - 0.5) * 9, 0, (p.getRandom().nextDouble() - 0.5) * 9);
				Tasks.later(10 + i * 5, () -> meteor(p, level, spot, 10, 3));
			}
			return 200;
		}
		if (item == ModItems.AURORA_BLADE) {
			Vec3 eye = p.getEyePosition().add(0, -0.25, 0), to = Fx.aim(p, 34), path = to.subtract(eye), dir = p.getLookAngle();
			Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize(), up = side.cross(dir).normalize();
			int n = (int) (path.length() * 5);
			for (int i = 4; i < n; i++) {
				Vec3 c = eye.add(path.scale((double) i / n));
				for (int k = 0; k < 4; k++) {
					double a = i * 0.22 + k * Math.PI / 2;
					level.sendParticles(Fx.dust(AURORA[k], 1), c.x + (side.x * Math.cos(a) + up.x * Math.sin(a)) * 0.45,
							c.y + (side.y * Math.cos(a) + up.y * Math.sin(a)) * 0.45, c.z + (side.z * Math.cos(a) + up.z * Math.sin(a)) * 0.45, 1, 0, 0, 0, 0);
				}
			}
			for (LivingEntity e : Fx.onLine(p, level, eye, to, 0.8)) { Fx.hurt(p, e, 14); Fx.effect(e, MobEffects.GLOWING, 100, 0); }
			Fx.puff(level, ParticleTypes.END_ROD, to, 40, 0.4, 0.15);
			Fx.sound(level, eye, "block.beacon.activate", 1.2f, 2);
			Fx.sound(level, eye, "block.amethyst_block.resonate", 1.5f, 1.2f);
			return 70;
		}
		if (item == ModItems.GRAVITY_MAUL) {
			Vec3 c = Fx.aimAtTarget(p, 22).add(0, 1.6, 0);
			Fx.sound(level, c, "block.respawn_anchor.charge", 1.4f, 0.5f);
			Tasks.run(61, t -> {
				if (t == 60) {
					Fx.puff(level, ParticleTypes.REVERSE_PORTAL, c, 200, 0.4, 1.2);
					Fx.puff(level, Fx.dust(Fx.MAGENTA, 3), c, 80, 1.6, 0);
					wave(level, c, Fx.VIOLET, 8);
					Fx.sound(level, c, "entity.warden.sonic_boom", 1.6f, 0.7f);
					for (LivingEntity e : Fx.near(p, level, c, 7)) { Fx.hurt(p, e, 20); Fx.pull(e, c, -1.6, 0.7); }
					return false;
				}
				Fx.puff(level, Fx.dust(0x05010F, 3.4f), c, 12, 0.3, 0);
				for (int k = 0; k < 3; k++) for (int i = 0; i < 5; i++) {
					double r = 0.9 + i * 0.75, a = t * 0.42 + k * 2.094 + i * 0.5;
					Fx.puff(level, Fx.dust(i < 2 ? Fx.MAGENTA : Fx.VIOLET, 1.4f), c.add(Math.cos(a) * r, Math.sin(a * 2) * 0.12, Math.sin(a) * r), 1, 0, 0);
				}
				for (LivingEntity e : Fx.near(p, level, c, 9)) {
					Vec3 d = c.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
					Fx.launch(e, d.normalize().scale(Math.min(0.55, d.length() * 0.3)));
					if (t % 10 == 0) Fx.hurt(p, e, 2);
				}
				if (t % 12 == 0) Fx.sound(level, c, "block.portal.ambient", 0.7f, 0.6f);
				return true;
			});
			return 260;
		}
		if (item == ModItems.TWILIGHT_CHAKRAM) {
			Vec3 dir = p.getLookAngle();
			Set<UUID> out = new HashSet<>(), back = new HashSet<>();
			Vec3[] pos = {start};
			boolean[] returning = {false};
			Fx.sound(level, start, "item.trident.throw", 1, 1.4f);
			Tasks.run(80, t -> {
				if (!p.isAlive() || p.isRemoved() || p.level() != level) return false;
				Vec3 home = p.position().add(0, 1, 0);
				Vec3 step = returning[0] ? home.subtract(pos[0]).normalize().scale(1.4) : dir.scale(1.3);
				Vec3 next = pos[0].add(step);
				if (!returning[0] && (t >= 13 || !level.getBlockState(net.minecraft.core.BlockPos.containing(next)).getCollisionShape(level, net.minecraft.core.BlockPos.containing(next)).isEmpty())) returning[0] = true;
				else pos[0] = next;
				for (int i = 0; i < 10; i++) {
					double a = t * 1.1 + i * Math.PI / 5;
					Fx.puff(level, Fx.dust(i % 2 == 0 ? Fx.EMBER : Fx.CYAN, 1), pos[0].add(Math.cos(a) * 0.8, 0, Math.sin(a) * 0.8), 1, 0, 0);
				}
				for (LivingEntity e : Fx.near(p, level, pos[0], 1.6)) if ((returning[0] ? back : out).add(e.getUUID())) Fx.hurt(p, e, 9);
				if (t % 4 == 0) Fx.sound(level, pos[0], "entity.player.attack.sweep", 0.4f, 1.9f);
				return !returning[0] || pos[0].distanceToSqr(home) > 2.5;
			});
			return 45;
		}
		return 0;
	}

	// ------------------------------------------------------------------ shared effects
	/** A falling star. The boss uses it too. */
	public static void meteor(LivingEntity caster, ServerLevel level, Vec3 spot, float damage, double radius) {
		Vec3 from = spot.add(7, 20, 4);
		Tasks.run(11, t -> {
			Vec3 c = from.add(spot.subtract(from).scale(t / 10.0));
			Fx.puff(level, ParticleTypes.FLAME, c, 14, 0.25, 0.03);
			Fx.puff(level, Fx.dust(Fx.MOON, 2.6f), c, 8, 0.2, 0);
			Fx.puff(level, Fx.dust(Fx.CYAN, 1.6f), c, 8, 0.4, 0);
			if (t < 10) return true;
			Fx.puff(level, ParticleTypes.EXPLOSION, spot, 2, 0.4, 0);
			Fx.puff(level, ParticleTypes.END_ROD, spot, 30, 0.3, 0.25);
			wave(level, spot.add(0, 0.3, 0), Fx.MOON, radius);
			Fx.sound(level, spot, "entity.generic.explode", 0.8f, 1.4f);
			for (LivingEntity e : Fx.near(caster, level, spot, radius)) { Fx.hurt(caster, e, damage); Fx.pull(e, spot, -0.6, 0.5); }
			return false;
		});
	}

	public static void wave(ServerLevel level, Vec3 center, int color, double radius) {
		Tasks.run(6, t -> { Fx.ring(level, Fx.dust(color, 1.5f), center, 0.6 + radius * t / 5.0, 14 + t * 8); return true; });
	}

	private static void trail(ServerPlayer p, int ticks, int color) {
		ServerLevel level = p.level();
		Tasks.run(ticks, t -> {
			if (p.level() != level) return false;
			Fx.puff(level, Fx.dust(color, 1.5f), p.position().add(0, 1, 0), 8, 0.35, 0);
			Fx.puff(level, ParticleTypes.SPLASH, p.position().add(0, 1, 0), 8, 0.35, 0);
			return true;
		});
	}

	private static void trackArrow(ServerPlayer p, AbstractArrow arrow) {
		boolean lunar = arrow.entityTags().contains(LUNAR);
		ServerLevel level = p.level();
		Tasks.run(100, t -> {
			if (arrow.isRemoved() || arrow.getDeltaMovement().lengthSqr() < 0.01) return false;
			Fx.puff(level, lunar ? Fx.dust(Fx.MOON, 0.9f) : ParticleTypes.BUBBLE_POP, arrow.position(), 3, 0.05, 0.01);
			if (!lunar || t < 3) return true;
			LivingEntity best = null;
			for (LivingEntity e : Fx.near(p, level, arrow.position(), 9)) {
				if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
				if (best == null || e.distanceToSqr(arrow) < best.distanceToSqr(arrow)) best = e;
			}
			if (best != null) {
				double speed = arrow.getDeltaMovement().length();
				Vec3 want = best.position().add(0, best.getBbHeight() * 0.6, 0).subtract(arrow.position()).normalize();
				arrow.setDeltaMovement(arrow.getDeltaMovement().normalize().scale(0.6).add(want.scale(0.4)).normalize().scale(speed));
				arrow.syncVelocity = true;
			}
			return true;
		});
	}

	private static void bubble(ServerPlayer p, LivingEntity target) {
		ServerLevel level = p.level();
		Fx.effect(target, MobEffects.LEVITATION, 50, 1);
		Fx.sound(level, target.position(), "block.bubble_column.upwards_inside", 1.2f, 1);
		Tasks.run(50, t -> {
			if (!target.isAlive()) return false;
			Vec3 c = target.position().add(0, target.getBbHeight() * 0.5, 0);
			double r = target.getBbHeight() * 0.7;
			for (int i = 0; i < 14; i++) {
				double a = i * 2.4 + t * 0.2, y = 1 - 2 * (i + 0.5) / 14, k = Math.sqrt(1 - y * y);
				Fx.puff(level, Fx.dust(Fx.CYAN, 0.8f), c.add(Math.cos(a) * r * k, y * r, Math.sin(a) * r * k), 1, 0, 0);
			}
			if (t % 12 == 11) Fx.hurt(p, target, 3);
			return true;
		});
	}

	private static void moonstrike(ServerPlayer p, LivingEntity target) {
		ServerLevel level = p.level();
		long day = level.getServer().overworld().getGameTime() / 24000L % 8;
		// In the Crescent Dimension the great moon is always up, so the bonus is always highest.
		int brightness = level.dimension() == CrescentPortal.CRESCENT ? 4 : (int) Math.abs(day - 4);
		Vec3 c = target.position();
		Fx.line(level, Fx.dust(Fx.MOON, 1.8f), c.add(0, 10, 0), c, 0.3);
		wave(level, c.add(0, 0.2, 0), Fx.MOON, 2.5);
		Tasks.later(11, () -> { if (target.isAlive()) Fx.hurt(p, target, 3 + brightness * 2); });
	}
}
