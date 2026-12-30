package com.crescent.entity;

import com.crescent.Fx;
import com.crescent.ModEntities;
import com.crescent.WeaponPowers;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The thrown Twilight Chakram. It ricochets off blocks, hunts enemies after each bounce, and hits harder the farther it has gone. */
public class ChakramEntity extends Projectile {
	private static final double SPEED = 1.9, RANGE = 88, HOMING = 20;
	private static final int MAX_BOUNCES = 12, MAX_IN_AIR = 6;
	private static final float BASE = 9, PER_BLOCK = 0.25f, PER_BOUNCE = 4;

	private final Set<UUID> hit = new HashSet<>();
	private double travelled;
	private int bounces;
	private boolean returning;

	public ChakramEntity(EntityType<? extends ChakramEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	// ------------------------------------------------------------------ throwing
	/** Right-click with the chakram. Returns the cooldown in ticks: only enough to stop two throws in one click. */
	public static int use(ServerPlayer p) {
		ServerLevel level = p.level();
		List<ChakramEntity> mine = level.getEntitiesOfClass(ChakramEntity.class, p.getBoundingBox().inflate(RANGE + 16), c -> c.getOwner() == p);
		if (p.isShiftKeyDown()) {
			ChakramEntity far = mine.stream().filter(c -> !c.returning).max(Comparator.comparingDouble(c -> c.distanceToSqr(p))).orElse(null);
			if (far != null) return far.jumpTo(p);
			if (mine.isEmpty()) {
				for (int i = 0; i < 8; i++) {
					double a = Math.toRadians(p.getYRot() + 90 + i * 45);
					launch(p, new Vec3(Math.cos(a), 0, Math.sin(a)));
				}
				WeaponPowers.wave(level, p.position().add(0, 1, 0), Fx.VIOLET, 4);
				Fx.sound(level, p.position(), "item.trident.thunder", 0.6f, 1.8f);
				return 12;
			}
		}
		if (mine.size() >= MAX_IN_AIR) {
			for (ChakramEntity c : mine) c.turnBack();
			return 4;
		}
		launch(p, p.getLookAngle());
		return 4;
	}

	private static void launch(ServerPlayer p, Vec3 dir) {
		ChakramEntity c = new ChakramEntity(ModEntities.TWILIGHT_CHAKRAM, p.level());
		c.setOwner(p);
		c.setPos(p.getEyePosition().add(0, -0.25, 0).add(dir.scale(0.6)));
		c.setDeltaMovement(dir.normalize().scale(SPEED));
		p.level().addFreshEntity(c);
		Fx.sound(p.level(), p.position(), "item.trident.throw", 0.9f, 1.5f);
	}

	/** Swaps the player to the disc and cuts everything around it. */
	private int jumpTo(ServerPlayer p) {
		ServerLevel level = p.level();
		Vec3 from = p.position(), disc = position().add(0, -0.5, 0), to = disc, toward = from.subtract(disc).normalize();
		boolean fits = false;
		// Beside a wall or floor there may be no room exactly at the disc, so look a little closer and higher.
		for (double near = 0; near <= 2 && !fits; near += 0.5) for (double up = 0; up <= 1.5 && !fits; up += 0.5) {
			to = disc.add(toward.scale(near)).add(0, up, 0);
			fits = level.noCollision(p, p.getBoundingBox().move(to.subtract(from)));
		}
		if (!fits) { turnBack(); return 4; }
		Fx.line(level, Fx.dust(Fx.VIOLET, 1.4f), from.add(0, 1, 0), to.add(0, 1, 0), 0.6);
		p.teleportTo(to.x, to.y, to.z);
		p.resetFallDistance();
		for (LivingEntity e : Fx.near(p, level, to, 4.5)) { Fx.hurt(p, e, damage()); Fx.pull(e, to, -0.8, 0.35); }
		WeaponPowers.wave(level, to.add(0, 1, 0), Fx.CYAN, 4.5);
		Fx.sound(level, to, "entity.enderman.teleport", 1, 1.5f);
		discard();
		return 8;
	}

	public float damage() { return BASE + (float) travelled * PER_BLOCK + bounces * PER_BOUNCE; }

	public int bounces() { return bounces; }

	private void turnBack() {
		if (returning) return;
		returning = true;
		hit.clear();
	}

	// ------------------------------------------------------------------ flight
	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			// The server corrects the position every tick. Moving here as well keeps the flight smooth.
			setPos(position().add(getDeltaMovement()));
			return;
		}
		if (!(getOwner() instanceof ServerPlayer p) || !p.isAlive() || p.level() != level || tickCount > 240) { discard(); return; }
		Vec3 start = position();
		if (returning) {
			Vec3 home = p.position().add(0, 1, 0), to = home.subtract(start);
			if (to.length() < 2.6) {
				Fx.sound(level, home, "item.trident.return", 0.8f, 1.5f);
				discard();
				return;
			}
			setDeltaMovement(to.normalize().scale(Math.min(SPEED * 1.35, to.length())));
			move(p, level, start, start.add(getDeltaMovement()));
			setPos(start.add(getDeltaMovement()));
		} else {
			steer(p, level);
			fly(p, level);
			if (travelled > RANGE || bounces >= MAX_BOUNCES) turnBack();
		}
		syncVelocity = true;
		Fx.puff(level, Fx.dust(bounces == 0 ? Fx.CYAN : bounces < 4 ? Fx.VIOLET : Fx.EMBER, 0.8f + Math.min(bounces, 8) * 0.12f), position(), 3, 0.18, 0);
		if (tickCount % 5 == 0) Fx.sound(level, position(), "entity.player.attack.sweep", 0.35f, 1.8f);
	}

	/** After a ricochet the disc bends toward the nearest enemy it can see. */
	private void steer(ServerPlayer p, ServerLevel level) {
		if (bounces == 0) return;
		LivingEntity best = null;
		for (LivingEntity e : Fx.near(p, level, position(), HOMING)) {
			if (hit.contains(e.getUUID()) || !(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
			if (best != null && e.distanceToSqr(this) > best.distanceToSqr(this)) continue;
			if (level.clip(new ClipContext(position(), middle(e), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) best = e;
		}
		if (best == null) return;
		Vec3 want = middle(best).subtract(position()).normalize();
		setDeltaMovement(getDeltaMovement().normalize().scale(0.55).add(want.scale(0.45)).normalize().scale(SPEED));
	}

	private static Vec3 middle(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.5, 0); }

	private void fly(ServerPlayer p, ServerLevel level) {
		Vec3 at = position(), v = getDeltaMovement();
		double left = SPEED;
		for (int i = 0; i < 4 && left > 0.01; i++) {
			Vec3 to = at.add(v.normalize().scale(left));
			BlockHitResult wall = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
			Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
			move(p, level, at, end);
			double went = end.distanceTo(at);
			travelled += went;
			left -= went;
			at = end;
			if (wall.getType() == HitResult.Type.MISS) break;
			Direction side = wall.getDirection();
			v = switch (side.getAxis()) {
				case X -> new Vec3(-v.x, v.y, v.z);
				case Y -> new Vec3(v.x, -v.y, v.z);
				case Z -> new Vec3(v.x, v.y, -v.z);
			};
			at = at.add(side.getStepX() * 0.08, side.getStepY() * 0.08, side.getStepZ() * 0.08);
			bounces++;
			hit.clear();
			Fx.puff(level, ParticleTypes.ELECTRIC_SPARK, at, 14, 0.1, 0.35);
			Fx.puff(level, Fx.dust(Fx.MOON, 1.4f), at, 8, 0.15, 0);
			Fx.sound(level, at, "block.anvil.land", 0.35f, Math.min(2, 1.3f + bounces * 0.07f));
			Fx.sound(level, at, "block.amethyst_block.chime", 1, Math.min(2, 0.8f + bounces * 0.1f));
			if (bounces >= MAX_BOUNCES) break;
		}
		setDeltaMovement(v);
		setPos(at);
	}

	private void move(ServerPlayer p, ServerLevel level, Vec3 from, Vec3 to) {
		if (from.distanceToSqr(to) < 1.0E-6) return;
		for (LivingEntity e : Fx.onLine(p, level, from, to, 0.7)) {
			if (!hit.add(e.getUUID())) continue;
			float amount = damage();
			Fx.hurt(p, e, amount);
			Fx.puff(level, ParticleTypes.CRIT, middle(e), 16, 0.3, 0.3);
			Fx.sound(level, e.position(), "item.trident.hit", 0.9f, 1.4f);
			p.sendOverlayMessage(Component.literal(Math.round(amount) + " damage   " + Math.round(travelled) + " blocks   " + bounces + (bounces == 1 ? " ricochet" : " ricochets"))
					.withColor(bounces < 4 ? Fx.CYAN : Fx.EMBER));
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public boolean shouldBeSaved() { return false; }
}
