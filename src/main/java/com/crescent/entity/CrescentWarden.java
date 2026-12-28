package com.crescent.entity;

import com.crescent.Fx;
import com.crescent.ModEntities;
import com.crescent.Tasks;
import com.crescent.WeaponPowers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The boss: melee, a ground slam, falling stars, and at half health an eclipse that calls Umbral Stalkers. */
public class CrescentWarden extends CrescentMonster {
	private final ServerBossEvent bar = new ServerBossEvent(getUUID(), getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	private int slam = 80, stars = 140;
	private boolean eclipsed;

	public CrescentWarden(EntityType<? extends CrescentMonster> type, Level level) {
		super(type, level);
		this.xpReward = 250;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive()) return;

		if (!eclipsed && getHealth() < getMaxHealth() / 2) {
			eclipsed = true;
			bar.setColor(BossEvent.BossBarColor.PURPLE);
			Fx.effect(this, MobEffects.SPEED, 20 * 600, 1);
			Fx.effect(this, MobEffects.STRENGTH, 20 * 600, 0);
			Fx.sound(level, position(), "entity.warden.roar", 3, 0.7f);
			WeaponPowers.wave(level, position().add(0, 1, 0), Fx.VIOLET, 14);
			for (int i = 0; i < 3; i++) {
				CrescentMonster stalker = ModEntities.UMBRAL_STALKER.create(level, EntitySpawnReason.TRIGGERED);
				if (stalker == null) continue;
				double a = i * Math.PI * 2 / 3;
				stalker.snapTo(getX() + Math.cos(a) * 3, getY() + 0.5, getZ() + Math.sin(a) * 3, 0, 0);
				stalker.setTarget(target);
				level.addFreshEntity(stalker);
			}
		}

		if (--slam <= 0 && distanceToSqr(target) < 49) {
			slam = eclipsed ? 70 : 110;
			Vec3 at = position().add(0, 0.2, 0);
			// The ring shows the danger area for a moment before it hits.
			Fx.ring(level, Fx.dust(Fx.EMBER, 2), at, 7, 70);
			Fx.sound(level, at, "entity.warden.sonic_charge", 2, 1.2f);
			Tasks.later(18, () -> {
				if (!isAlive()) return;
				WeaponPowers.wave(level, position().add(0, 0.3, 0), Fx.CYAN, 7);
				Fx.puff(level, ParticleTypes.EXPLOSION, position(), 6, 2, 0);
				Fx.sound(level, position(), "item.mace.smash_ground_heavy", 2, 0.8f);
				for (LivingEntity e : Fx.near(this, level, position(), 7)) {
					if (e instanceof CrescentMonster) continue;
					Fx.hurt(this, e, 12);
					Fx.pull(e, position(), -1.3, 0.75);
				}
			});
		}

		if (--stars <= 0) {
			stars = eclipsed ? 120 : 190;
			Fx.sound(level, position(), "block.beacon.power_select", 2, 0.7f);
			for (int i = 0; i < (eclipsed ? 9 : 5); i++) {
				Vec3 spot = target.position().add((getRandom().nextDouble() - 0.5) * 8, 0, (getRandom().nextDouble() - 0.5) * 8);
				Fx.ring(level, Fx.dust(Fx.EMBER, 1.2f), spot.add(0, 0.2, 0), 2.4, 26);
				Tasks.later(14 + i * 5, () -> { if (isAlive()) WeaponPowers.meteor(this, level, spot, 9, 2.4); });
			}
		}
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bar.addPlayer(player); }

	@Override
	public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bar.removePlayer(player); }
}
