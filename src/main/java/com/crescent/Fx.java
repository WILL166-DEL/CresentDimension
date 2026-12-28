package com.crescent;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared helpers for sounds, particles, targeting and damage. */
public final class Fx {
	public static final int CYAN = 0x46E4FF, VIOLET = 0x9A55FF, MOON = 0xFFF2C4, EMBER = 0xFFB23E, MAGENTA = 0xFF5FD0, TEAL = 0x25E0B4, NIGHT = 0x2A1460;

	private Fx() {}

	public static SoundEvent event(String id) {
		return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
	}

	public static void sound(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, event(id), SoundSource.PLAYERS, volume, pitch);
	}

	public static ParticleOptions dust(int color, float size) { return new DustParticleOptions(color, size); }

	public static void puff(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int points) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2 * i / points;
			level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0.03, 0, 0);
		}
	}

	public static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
		Vec3 path = to.subtract(from);
		int n = Math.max(1, (int) (path.length() / step));
		for (int i = 1; i <= n; i++) puff(level, particle, from.add(path.scale((double) i / n)), 1, 0.02, 0);
	}

	/** Never hits the caster, team mates, pets, armor stands, or players when PvP is off. */
	public static boolean canHit(LivingEntity caster, LivingEntity target) {
		if (target == caster || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) return false;
		if (caster instanceof ServerPlayer p && target instanceof Player other && !p.canHarmPlayer(other)) return false;
		if (target instanceof TamableAnimal pet && pet.getOwner() == caster) return false;
		return !caster.isAlliedTo(target);
	}

	public static List<LivingEntity> near(LivingEntity caster, ServerLevel level, Vec3 center, double radius) {
		return living(level, new AABB(center, center).inflate(radius), t -> canHit(caster, t) && t.distanceToSqr(center) <= radius * radius + 4);
	}

	public static List<LivingEntity> onLine(LivingEntity caster, ServerLevel level, Vec3 from, Vec3 to, double width) {
		return living(level, new AABB(from, to).inflate(width + 1), t -> {
			AABB box = t.getBoundingBox().inflate(width);
			return canHit(caster, t) && (box.contains(from) || box.clip(from, to).isPresent());
		});
	}

	private static List<LivingEntity> living(ServerLevel level, AABB box, Predicate<LivingEntity> test) {
		return level.getEntitiesOfClass(LivingEntity.class, box, test);
	}

	public static Vec3 aim(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		return player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** Like aim, but also stops at the first creature in the way. */
	public static Vec3 aimAtTarget(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition(), best = aim(player, range);
		for (LivingEntity e : onLine(player, player.level(), eye, best, 0.4)) {
			Vec3 at = e.position().add(0, 0.1, 0);
			if (at.distanceToSqr(eye) < best.distanceToSqr(eye)) best = at;
		}
		return best;
	}

	public static void hurt(LivingEntity caster, LivingEntity target, float amount) {
		ServerLevel level = (ServerLevel) target.level();
		target.hurtServer(level, caster instanceof ServerPlayer p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(caster), amount);
	}

	/** Moves a target toward (positive) or away from (negative) a point. */
	public static void pull(LivingEntity target, Vec3 point, double strength, double lift) {
		Vec3 d = point.subtract(target.position());
		Vec3 flat = new Vec3(d.x, 0, d.z);
		if (flat.lengthSqr() > 0.01) flat = flat.normalize().scale(strength);
		target.setDeltaMovement(flat.x, lift, flat.z);
		target.syncVelocity = true;
	}

	public static void launch(LivingEntity entity, Vec3 velocity) {
		entity.setDeltaMovement(velocity);
		entity.syncVelocity = true;
	}

	public static void effect(LivingEntity target, Holder<MobEffect> effect, int ticks, int amplifier) {
		target.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true));
	}

	/** A blink that stops at walls. Returns where the entity ended up. */
	public static Vec3 dash(ServerPlayer player, double distance) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 dir = new Vec3(look.x, Math.clamp(look.y, -0.3, 0.45), look.z).normalize();
		double best = 0;
		for (double d = 0.5; d <= distance; d += 0.5) {
			if (!level.noCollision(player, player.getBoundingBox().move(dir.scale(d)))) break;
			best = d;
		}
		Vec3 to = player.position().add(dir.scale(best));
		if (best > 0) { player.teleportTo(to.x, to.y, to.z); player.resetFallDistance(); }
		return to;
	}
}
