package com.crescent.entity;

import com.crescent.Fx;
import com.crescent.ModEntities;
import com.crescent.Ruin;
import com.crescent.Tasks;
import com.crescent.WeaponPowers;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The ruler of the dimension. Every move is a full-body animation with a wind-up the player can read, and most of them break the land. */
public class EclipseSovereign extends CrescentMonster {
	/** length: ticks until it can act again. strike: the tick on which the blow lands. */
	public enum Move {
		IDLE(0, 0), RISE(70, 0), ROAR(64, 26), CLEAVE(30, 14), SLAM(40, 21), BREATH(76, 20), METEORS(60, 22), LEAP(90, 16), LAND(24, 0), TAIL(30, 13), FISSURE(46, 20);
		public final int length, strike;
		Move(int length, int strike) { this.length = length; this.strike = strike; }
	}

	private static final Move[] MOVES = Move.values();
	private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(EclipseSovereign.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(EclipseSovereign.class, EntityDataSerializers.INT);
	public static final int DEATH_TICKS = 100;
	private static final float MAX_HIT = 30;

	private final ServerBossEvent bar = new ServerBossEvent(getUUID(), getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);
	private int time, wait = 40, lonely;
	private Move last = Move.IDLE;
	private Vec3 aim = Vec3.ZERO;
	/** Client only: the age at which the current move began. */
	private int moveStart;

	public EclipseSovereign(EntityType<? extends CrescentMonster> type, Level level) {
		super(type, level);
		this.xpReward = 1500;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(MOVE, 0);
		builder.define(PHASE, 1);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (MOVE.equals(key)) moveStart = tickCount;
	}

	public Move move() { return MOVES[Math.clamp(entityData.get(MOVE), 0, MOVES.length - 1)]; }

	public int phase() { return entityData.get(PHASE); }

	public float moveTime(float partial) { return tickCount - moveStart + partial; }

	public void begin(Move move) {
		entityData.set(MOVE, move.ordinal());
		moveStart = tickCount;
		time = 0;
		if (move != Move.IDLE) last = move;
	}

	public void rise() {
		begin(Move.RISE);
		if (level() instanceof ServerLevel level) {
			Fx.sound(level, position(), "entity.warden.emerge", 3, 0.6f);
			Ruin.crater(level, position().add(0, 0.5, 0), 3.5, 14);
		}
	}

	// ------------------------------------------------------------------ positions on the body
	private Vec3 forward() { double a = Math.toRadians(yBodyRot + 90); return new Vec3(Math.cos(a), 0, Math.sin(a)); }

	private Vec3 mouth() { return position().add(forward().scale(3.2)).add(0, 6.1, 0); }

	private Vec3 ground(double ahead) { return position().add(forward().scale(ahead)); }

	private void face(LivingEntity target, float speed) {
		float want = (float) Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90;
		float turn = Math.clamp(net.minecraft.util.Mth.wrapDegrees(want - getYRot()), -speed, speed);
		setYRot(getYRot() + turn);
		yBodyRot = yHeadRot = getYRot();
		getLookControl().setLookAt(target, 30, 40);
	}

	// ------------------------------------------------------------------ the fight
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		Move move = move();
		LivingEntity target = getTarget();

		if (level.players().stream().noneMatch(p -> p.isAlive() && p.distanceToSqr(this) < 72 * 72)) {
			// Nobody is fighting: slowly recover, so it cannot be worn down in short visits.
			if (++lonely > 200) heal(1);
		} else lonely = 0;

		int phase = getHealth() > getMaxHealth() * 2 / 3 ? 1 : getHealth() > getMaxHealth() / 3 ? 2 : 3;
		if (phase > phase() && move != Move.RISE && move != Move.LEAP) {
			entityData.set(PHASE, phase);
			bar.setColor(phase == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW);
			Fx.effect(this, MobEffects.SPEED, 20 * 3600, phase - 2);
			begin(Move.ROAR);
			move = Move.ROAR;
		}

		if (move != Move.IDLE) {
			getNavigation().stop();
			if (move != Move.LEAP) setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
			act(level, move, time, target);
			// LEAP and others may have started the next move themselves
			if (move() == move && ++time >= move.length) { begin(Move.IDLE); wait = 34 - phase() * 8 + getRandom().nextInt(12); }
			return;
		}

		if (tickCount % 5 == 0 && horizontalCollision) Ruin.clear(level, getBoundingBox().inflate(0.8, 0, 0.8).setMinY(getY() + 1.05));
		if (target == null || !target.isAlive()) return;
		if (--wait <= 0) { aim = target.position().add(0, target.getBbHeight() * 0.5, 0); begin(choose(Math.sqrt(distanceToSqr(target)))); }
	}

	private Move choose(double distance) {
		List<Move> pool = new ArrayList<>();
		if (distance < 8) pool.addAll(List.of(Move.CLEAVE, Move.CLEAVE, Move.SLAM, Move.SLAM, Move.TAIL, Move.BREATH));
		else if (distance < 20) pool.addAll(List.of(Move.FISSURE, Move.FISSURE, Move.BREATH, Move.BREATH, Move.LEAP, Move.SLAM));
		else pool.addAll(List.of(Move.LEAP, Move.LEAP, Move.FISSURE, Move.METEORS));
		if (phase() > 1) pool.add(Move.METEORS);
		if (phase() > 2) pool.addAll(List.of(Move.METEORS, Move.LEAP));
		pool.removeIf(m -> m == last);
		return pool.get(getRandom().nextInt(pool.size()));
	}

	private void act(ServerLevel level, Move move, int t, LivingEntity target) {
		boolean windup = t < move.strike;
		if (target != null && windup) face(target, 7);
		switch (move) {
			case RISE -> {
				if (t % 6 == 0) { Fx.puff(level, ParticleTypes.LARGE_SMOKE, position(), 24, 2, 0.05); Fx.puff(level, Fx.dust(Fx.EMBER, 2.5f), position().add(0, t * 0.09, 0), 20, 1.6, 0); }
				if (t == 48) { Fx.sound(level, position(), "entity.ender_dragon.growl", 3, 0.55f); WeaponPowers.wave(level, position().add(0, 0.5, 0), Fx.EMBER, 16); }
			}
			case ROAR -> {
				if (t == 4) Fx.sound(level, position(), "entity.warden.roar", 4, 0.55f);
				if (t == move.strike) {
					Fx.sound(level, position(), "entity.ender_dragon.growl", 4, 0.5f);
					for (int i = 0; i < 3; i++) { int k = i; Tasks.later(i * 5, () -> WeaponPowers.wave(level, position().add(0, 0.6 + k, 0), k == 1 ? Fx.VIOLET : Fx.EMBER, 20)); }
					for (LivingEntity e : foes(level, position(), 20)) { Fx.pull(e, position(), -2, 0.6); Fx.effect(e, MobEffects.DARKNESS, 120, 0); }
					Ruin.crater(level, position().add(0, 1.5, 0), 5, 20);
					for (int i = 0; i < phase(); i++) {
						CrescentMonster s = ModEntities.UMBRAL_STALKER.create(level, EntitySpawnReason.TRIGGERED);
						if (s == null) continue;
						double a = i * Math.PI * 2 / phase();
						s.snapTo(getX() + Math.cos(a) * 6, getY() + 1, getZ() + Math.sin(a) * 6, 0, 0);
						s.setTarget(target);
						level.addFreshEntity(s);
					}
				}
			}
			case CLEAVE -> {
				if (t == 6) Fx.sound(level, position(), "entity.ravager.attack", 2, 0.6f);
				if (t >= move.strike - 2 && t <= move.strike + 3) {
					double a = Math.toRadians(yBodyRot + 90 + 80 - (t - move.strike + 2) * 32);
					for (int r = 2; r <= 8; r++) Fx.puff(level, Fx.dust(Fx.EMBER, 2.4f), position().add(Math.cos(a) * r, 2 + r * 0.12, Math.sin(a) * r), 3, 0.25, 0);
				}
				if (t == move.strike) {
					Fx.sound(level, position(), "entity.player.attack.sweep", 2, 0.5f);
					Ruin.crater(level, ground(5.5).add(0, 2.6, 0), 2.6, 10);
					for (LivingEntity e : foes(level, position(), 9)) if (inFront(e, 0.1)) { Fx.hurt(this, e, 20); Fx.pull(e, position(), -1.7, 0.5); }
				}
			}
			case SLAM -> {
				if (t == 2) Fx.sound(level, position(), "entity.warden.sonic_charge", 3, 0.7f);
				if (windup && t % 3 == 0) Fx.ring(level, Fx.dust(Fx.EMBER, 2), ground(5).add(0, 0.3, 0), 6, 50);
				if (t == move.strike) impact(level, ground(5), 4.6, 7, 28);
				if (t == move.strike + 8 && phase() == 3) quake(level, ground(5), 13, 14);
			}
			case BREATH -> breath(level, t, target);
			case METEORS -> {
				if (t == 4) Fx.sound(level, position(), "entity.warden.roar", 4, 0.8f);
				if (t >= move.strike && t < move.length - 10 && t % (5 - phase()) == 0) {
					List<LivingEntity> foes = foes(level, position(), 48);
					Vec3 mid = foes.isEmpty() ? position() : foes.get(getRandom().nextInt(foes.size())).position();
					double a = getRandom().nextDouble() * Math.PI * 2, d = getRandom().nextDouble() * 9;
					Vec3 spot = surface(level, mid.add(Math.cos(a) * d, 0, Math.sin(a) * d));
					Fx.ring(level, Fx.dust(Fx.EMBER, 1.5f), spot.add(0, 0.3, 0), 3, 26);
					Tasks.later(12, () -> { if (isAlive()) WeaponPowers.meteor(this, level, spot, 13, 3); });
					Tasks.later(23, () -> { if (isAlive()) Ruin.crater(level, spot.add(0, 0.3, 0), 2.5, 6); });
				}
			}
			case LEAP -> leap(level, t, target);
			case TAIL -> {
				if (t == 5) Fx.sound(level, position(), "entity.ender_dragon.flap", 2, 0.6f);
				if (t >= move.strike - 3 && t <= move.strike + 5) {
					double a = Math.toRadians(yBodyRot - 90) + (t - move.strike + 3) * 0.78;
					for (int r = 3; r <= 9; r++) Fx.puff(level, Fx.dust(r > 7 ? Fx.EMBER : Fx.NIGHT, 2.2f), position().add(Math.cos(a) * r, 1.4, Math.sin(a) * r), 3, 0.25, 0);
				}
				if (t == move.strike) {
					Fx.sound(level, position(), "item.mace.smash_air", 2, 0.6f);
					for (LivingEntity e : foes(level, position(), 9.5)) { Fx.hurt(this, e, 17); Fx.pull(e, position(), -2.3, 0.7); }
				}
			}
			case FISSURE -> {
				if (t == 4) Fx.sound(level, position(), "entity.iron_golem.damage", 3, 0.4f);
				if (t == move.strike) { Fx.sound(level, position(), "item.mace.smash_ground_heavy", 3, 0.5f); aim = forward(); quake(level, position(), 6, 10); }
				if (t > move.strike && t <= move.strike + 13) {
					for (int k = 0; k < 2; k++) {
						double d = 3 + (t - move.strike - 1) * 2 + k;
						Vec3 side = new Vec3(-aim.z, 0, aim.x);
						Vec3 spot = surface(level, position().add(aim.scale(d)).add(side.scale(Math.sin(d * 0.9) * 0.9)));
						Ruin.crater(level, spot.add(0, -0.2, 0), 1.9, 4);
						Fx.puff(level, ParticleTypes.FLAME, spot, 16, 0.6, 0.08);
						Fx.puff(level, ParticleTypes.LAVA, spot, 5, 0.5, 0);
						for (LivingEntity e : foes(level, spot, 2.3)) { Fx.hurt(this, e, 16); Fx.pull(e, spot, -0.3, 1); e.igniteForSeconds(4); }
					}
					Fx.sound(level, position().add(aim.scale(t - move.strike)), "block.deepslate.break", 2, 0.5f);
				}
			}
			default -> { }
		}
	}

	private void breath(ServerLevel level, int t, LivingEntity target) {
		if (t == 2) Fx.sound(level, position(), "entity.warden.sonic_charge", 3, 0.5f);
		if (t == 0 && target == null) aim = ground(14).add(0, 1, 0);
		Vec3 mouth = mouth();
		if (t < Move.BREATH.strike) { Fx.puff(level, Fx.dust(Fx.EMBER, 1 + t * 0.09f), mouth, 6, 0.8 - t * 0.03, 0); return; }
		if (t > 64) return;
		// The beam follows its target slowly, so running sideways or behind it works.
		if (target != null) {
			face(target, 2.2f);
			aim = aim.add(target.position().add(0, target.getBbHeight() * 0.4, 0).subtract(aim).scale(0.10));
		}
		Vec3 dir = aim.subtract(mouth).normalize(), far = mouth.add(dir.scale(34));
		Vec3 end = level.clip(new ClipContext(mouth, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		if (t % 2 == 0) {
			Fx.line(level, Fx.dust(Fx.EMBER, 3.2f), mouth, end, 0.55);
			Fx.line(level, ParticleTypes.FLAME, mouth, end, 0.9);
			Fx.line(level, Fx.dust(Fx.NIGHT, 2.4f), mouth.add(0, 0.35, 0), end, 0.9);
			Fx.puff(level, ParticleTypes.LAVA, end, 4, 0.5, 0);
		}
		if (t % 8 == 4) Fx.sound(level, mouth, "entity.blaze.shoot", 2, 0.45f);
		if (t % 5 == 0) {
			Ruin.crater(level, end, 2.2, 3);
			for (LivingEntity e : Fx.onLine(this, level, mouth, end, 0.9)) if (!(e instanceof CrescentMonster)) { Fx.hurt(this, e, 9); e.igniteForSeconds(5); }
			for (LivingEntity e : foes(level, end, 2.8)) { Fx.hurt(this, e, 7); e.igniteForSeconds(3); }
		}
	}

	private void leap(ServerLevel level, int t, LivingEntity target) {
		if (t < Move.LEAP.strike) { setDeltaMovement(0, 0, 0); return; }
		if (t == Move.LEAP.strike) {
			Vec3 to = target == null ? ground(8) : target.position();
			Vec3 flat = to.subtract(position()).multiply(1, 0, 1);
			double d = Math.min(flat.length(), 34);
			flat = flat.lengthSqr() < 0.01 ? forward() : flat.normalize();
			// The numbers fit a jump of about 26 ticks with normal air drag.
			Fx.launch(this, flat.scale(Math.min(3.4, d / 10.2)).add(0, 1.15, 0));
			Fx.sound(level, position(), "entity.ender_dragon.flap", 4, 0.5f);
			Ruin.crater(level, position().add(0, 0.3, 0), 3, 10);
			WeaponPowers.wave(level, position().add(0, 0.3, 0), Fx.VIOLET, 7);
			return;
		}
		if (t % 2 == 0) Fx.puff(level, Fx.dust(Fx.EMBER, 2.4f), position().add(0, 2, 0), 10, 1.3, 0);
		Ruin.clear(level, getBoundingBox().inflate(0.4, 0, 0.4).setMinY(getY() + 1.05));
		if (t > Move.LEAP.strike + 5 && (onGround() || isInWater()) || t >= Move.LEAP.length - 2) {
			begin(Move.LAND);
			impact(level, position(), 5.4, 8, 30);
		}
	}

	// ------------------------------------------------------------------ shared blows
	private void impact(ServerLevel level, Vec3 at, double crater, double reach, float damage) {
		Fx.puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
		Fx.sound(level, at, "entity.generic.explode", 3, 0.55f);
		Fx.sound(level, at, "item.mace.smash_ground_heavy", 3, 0.5f);
		Set<UUID> close = new HashSet<>();
		for (LivingEntity e : foes(level, at, reach)) { close.add(e.getUUID()); Fx.hurt(this, e, damage); Fx.pull(e, at, -1.3, 0.95); }
		for (LivingEntity e : foes(level, at, reach + 6)) if (!close.contains(e.getUUID()) && e.onGround()) { Fx.hurt(this, e, damage * 0.4f); Fx.pull(e, at, -0.8, 0.5); }
		Ruin.crater(level, at.add(0, 0.2, 0), crater, 26);
		WeaponPowers.wave(level, at.add(0, 0.4, 0), Fx.EMBER, reach + 6);
	}

	/** A shock along the ground. Jumping avoids it. */
	private void quake(ServerLevel level, Vec3 at, double reach, float damage) {
		WeaponPowers.wave(level, at.add(0, 0.4, 0), Fx.VIOLET, reach);
		Fx.sound(level, at, "item.mace.smash_ground", 2, 0.5f);
		for (LivingEntity e : foes(level, at, reach)) if (e.onGround()) { Fx.hurt(this, e, damage); Fx.pull(e, at, -0.7, 0.5); }
	}

	private List<LivingEntity> foes(ServerLevel level, Vec3 at, double radius) {
		return Fx.near(this, level, at, radius).stream().filter(e -> !(e instanceof CrescentMonster)).toList();
	}

	private boolean inFront(LivingEntity e, double min) {
		Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
		return d.lengthSqr() < 6 || d.normalize().dot(forward()) > min;
	}

	private static Vec3 surface(ServerLevel level, Vec3 near) {
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int dy = 6; dy >= -10; dy--) {
			m.set(near.x, near.y + dy, near.z);
			if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return new Vec3(near.x, m.getY() + 1, near.z);
		}
		return near;
	}

	// ------------------------------------------------------------------ toughness
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (move() == Move.RISE || move() == Move.ROAR || source.getEntity() instanceof CrescentMonster) return false;
			amount = Math.min(amount, MAX_HIT);
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) { return move() == Move.IDLE && super.doHurtTarget(level, target); }

	@Override
	public boolean removeWhenFarAway(double distance) { return false; }

	/** Falls to its knees, burns from the inside, and bursts. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (!(level() instanceof ServerLevel level)) return;
		setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
		if (deathTime == 1) { begin(Move.IDLE); Fx.sound(level, position(), "entity.ender_dragon.growl", 4, 0.4f); }
		if (deathTime % 6 == 0) {
			Vec3 at = position().add((getRandom().nextDouble() - 0.5) * 4, 1 + getRandom().nextDouble() * 4.5, (getRandom().nextDouble() - 0.5) * 4);
			Fx.puff(level, ParticleTypes.EXPLOSION, at, 2, 0.4, 0);
			Fx.line(level, Fx.dust(Fx.MOON, 2), at, at.add(0, 12, 0), 0.6);
			Fx.sound(level, at, "entity.generic.explode", 1.4f, 0.7f + deathTime * 0.006f);
		}
		if (deathTime < DEATH_TICKS || isRemoved()) return;
		Fx.puff(level, ParticleTypes.EXPLOSION_EMITTER, position().add(0, 2, 0), 3, 1.5, 0);
		Fx.puff(level, ParticleTypes.END_ROD, position().add(0, 2, 0), 220, 1, 0.5);
		for (int c : new int[] {Fx.EMBER, Fx.MOON, Fx.VIOLET}) WeaponPowers.wave(level, position().add(0, 1, 0), c, 24);
		Fx.sound(level, position(), "ui.toast.challenge_complete", 3, 0.8f);
		remove(RemovalReason.KILLED);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bar.addPlayer(player); }

	@Override
	public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bar.removePlayer(player); }
}
