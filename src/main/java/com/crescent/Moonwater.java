package com.crescent;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.WaterFluid;

/** The special water of the Crescent Dimension: it glows, heals, and lets players breathe below the surface. */
public final class Moonwater extends WaterFluid {
	public static final ResourceKey<Item> BUCKET = ResourceKey.create(Registries.ITEM, CrescentMod.id("moonwater_bucket"));
	public static final TagKey<Fluid> TAG = TagKey.create(Registries.FLUID, CrescentMod.id("moonwater"));
	public static final Moonwater FLUID = Registry.register(BuiltInRegistries.FLUID, CrescentMod.id("moonwater"), new Moonwater());
	private static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK, CrescentMod.id("moonwater"));
	public static final LiquidBlock BLOCK = Registry.register(BuiltInRegistries.BLOCK, KEY,
			new LiquidBlock(FLUID, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).lightLevel(s -> 9).setId(KEY)) {});

	private Moonwater() {
		super(Properties.of().bucketItem(BUCKET).soundEvent(SoundEvents.BUCKET_FILL).explosionResistance(100).dripParticle(ParticleTypes.DRIPPING_WATER)
				.fogType(FogType.WATER).fallDistanceMultiplier(0).pathfindable()
				.canDrownIn().allowSprintingIn().supportsBoats().allowMovingDown().itemEntityMovementMultiplier(0.99).drag(0.8F));
	}

	@Override
	public BlockState createLegacyBlock(FluidState state) { return BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state)); }

	@Override
	public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState fluid, Direction direction) {
		return direction == Direction.DOWN && !fluid.is(this);
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 0) return;
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (!p.isAlive() || !p.level().getFluidState(p.blockPosition()).is(FLUID)) continue;
				if (p.getHealth() < p.getMaxHealth()) {
					p.heal(1);
					Fx.puff(p.level(), Fx.dust(Fx.CYAN, 1), p.position().add(0, 1, 0), 6, 0.4, 0);
				}
				Fx.effect(p, MobEffects.WATER_BREATHING, 60, 0);
				if (p.isUnderWater()) Fx.effect(p, MobEffects.NIGHT_VISION, 260, 0);
			}
		});
	}
}
