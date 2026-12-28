package com.crescent.entity;

import com.crescent.Fx;
import com.crescent.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class CrescentMonster extends Monster {
	public CrescentMonster(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		if (getType() == ModEntities.UMBRAL_STALKER) this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.45F));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			if (getType() == ModEntities.SPORE_HULK) {
				Fx.effect(living, MobEffects.NAUSEA, 100, 0);
				Fx.launch(living, living.getDeltaMovement().add(0, 0.55, 0));
				Fx.puff(level, Fx.dust(Fx.VIOLET, 1.8f), living.position().add(0, 1, 0), 30, 0.8, 0);
			} else {
				Fx.effect(living, MobEffects.DARKNESS, 60, 0);
			}
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() { return MobSounds.get(this, "ambient"); }

	@Override
	protected SoundEvent getHurtSound(DamageSource source) { return MobSounds.get(this, "hurt"); }

	@Override
	protected SoundEvent getDeathSound() { return MobSounds.get(this, "death"); }
}
