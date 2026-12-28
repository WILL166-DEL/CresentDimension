package com.crescent.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PassiveCreature extends PathfinderMob {
	public PassiveCreature(EntityType<? extends PassiveCreature> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.25));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** These creatures are few and hand-placed around players, so they stay until the player is far away. */
	@Override
	public boolean removeWhenFarAway(double distance) { return !hasCustomName(); }

	@Override
	protected SoundEvent getAmbientSound() { return MobSounds.get(this, "ambient"); }

	@Override
	protected SoundEvent getHurtSound(DamageSource source) { return MobSounds.get(this, "hurt"); }

	@Override
	protected SoundEvent getDeathSound() { return MobSounds.get(this, "death"); }
}
