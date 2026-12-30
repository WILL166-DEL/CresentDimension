package com.crescent;

import com.crescent.entity.CrescentWarden;
import com.crescent.entity.EclipseSovereign;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

/** Keeps the Crescent Dimension alive around players, and keeps monsters away from the places where players arrive. */
public final class ZoneSpawner {
	/** No monster appears or stays within this many blocks of a gate or of a player's last arrival point. */
	public static final double SAFE_RADIUS = 150;
	/** Marks monsters that appeared by themselves. Only those are cleared, never one from a spawn egg or command. */
	public static final String WILD = "crescent_wild";

	private record Def(String id, String kind, int weight, int cap, int minR, int maxR) {}

	private static final List<Def> PEACEFUL = List.of(
			new Def("moon_grazer", "land", 12, 4, 14, 44), new Def("lunar_moth", "fly", 9, 3, 12, 40),
			new Def("glimmer_fin", "water", 14, 6, 10, 48), new Def("pebble_shell", "land", 9, 3, 14, 44),
			new Def("crescent_wisp", "fly", 6, 3, 12, 40), new Def("eclipse_stag", "land", 5, 2, 18, 46),
			new Def("dusk_kin", "land", 3, 1, 16, 40));
	private static final List<Def> HOSTILE = List.of(new Def("umbral_stalker", "land", 5, 2, 34, 60),
			new Def("rift_weaver", "land", 4, 1, 34, 60), new Def("spore_hulk", "land", 2, 1, 38, 62));
	private static final Def WARDEN = new Def("crescent_warden", "land", 0, 1, 50, 66);
	private static final int MAX_MOBS = 18, MAX_HOSTILE = 3;
	private static final Random RNG = new Random();
	private static final Set<UUID> PRESENT = new HashSet<>();
	/** When each player last arrived. Saved creatures load a moment after the player, so the clean-up repeats for a while. */
	private static final Map<UUID, Integer> ARRIVED = new HashMap<>();

	private ZoneSpawner() {}

	public static void register() {
		ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> {
			if (after.level().dimension() == CrescentPortal.CRESCENT) arrive(after);
		});
		// Logging in where you logged out is not an arrival, or safe land would spread to everywhere players rest.
		ServerPlayerEvents.JOIN.register(p -> { if (p.level().dimension() == CrescentPortal.CRESCENT) PRESENT.add(p.getUUID()); });
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.getLevel(CrescentPortal.CRESCENT);
			if (level == null) return;
			PRESENT.removeIf(id -> level.players().stream().noneMatch(p -> p.getUUID().equals(id)));
			for (ServerPlayer p : List.copyOf(level.players())) if (PRESENT.add(p.getUUID())) arrive(p);
			if (server.getTickCount() % 100 != 0) return;
			CrescentData data = CrescentData.get(server);
			for (ServerPlayer p : level.players()) {
				boolean fresh = server.getTickCount() - ARRIVED.getOrDefault(p.getUUID(), -9999) < 300;
				sweep(level, p.getBoundingBox().inflate(fresh ? SAFE_RADIUS : 96), data, fresh);
				if (level.getGameRules().get(GameRules.SPAWN_MOBS)) spawnAround(level, p, data);
			}
		});
	}

	/** Called when a player enters the dimension by any route, or respawns in it. */
	private static void arrive(ServerPlayer p) {
		CrescentData data = CrescentData.get(p.level().getServer());
		data.arrived(p.getUUID(), p.blockPosition());
		ARRIVED.put(p.getUUID(), p.level().getServer().getTickCount());
		sweep(p.level(), p.getBoundingBox().inflate(SAFE_RADIUS), data, true);
	}

	private static boolean hostile(Mob m) { return isOurs(m) && m.getType().getCategory() == MobCategory.MONSTER; }

	private static boolean isOurs(Mob m) { return CrescentMod.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace()); }

	private static String path(Mob m) { return BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath(); }

	/** On arrival this also clears monsters left over from older versions of the mod, which carry no mark. */
	private static void sweep(ServerLevel level, AABB box, CrescentData data, boolean arrival) {
		for (Mob m : level.getEntitiesOfClass(Mob.class, box, ZoneSpawner::hostile)) {
			boolean boss = m instanceof EclipseSovereign || m instanceof CrescentWarden && !m.entityTags().contains(WILD);
			if (boss || m.hasCustomName() || !arrival && !m.entityTags().contains(WILD)) continue;
			if (data.isSafe(m.getX(), m.getZ())) m.discard();
		}
	}

	private static void spawnAround(ServerLevel level, ServerPlayer p, CrescentData data) {
		List<Mob> near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80), ZoneSpawner::isOurs);
		if (near.size() < MAX_MOBS) for (int n = 0; n < 2; n++) pickAndSpawn(level, p, near, PEACEFUL, data);
		if (data.isSafe(p.getX(), p.getZ())) return;
		// A monster at most every 20 seconds on average, and never more than three nearby.
		if (near.stream().filter(ZoneSpawner::hostile).count() < MAX_HOSTILE && RNG.nextInt(4) == 0) pickAndSpawn(level, p, near, HOSTILE, data);
		if (RNG.nextDouble() < 0.006 && level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(200),
				m -> m instanceof CrescentWarden || m instanceof EclipseSovereign).isEmpty()) trySpawn(level, p, WARDEN, data);
	}

	private static void pickAndSpawn(ServerLevel level, ServerPlayer p, List<Mob> near, List<Def> defs, CrescentData data) {
		List<Def> pool = defs.stream().filter(d -> near.stream().filter(m -> path(m).equals(d.id())).count() < d.cap()).toList();
		if (pool.isEmpty()) return;
		int roll = RNG.nextInt(pool.stream().mapToInt(Def::weight).sum());
		Def pick = pool.get(0);
		for (Def d : pool) { roll -= d.weight(); if (roll < 0) { pick = d; break; } }
		trySpawn(level, p, pick, data);
	}

	private static void trySpawn(ServerLevel level, ServerPlayer p, Def def, CrescentData data) {
		EntityType<? extends Mob> type = ModEntities.ALL.get(def.id());
		boolean monster = type.getCategory() == MobCategory.MONSTER;
		for (int a = 0; a < 14; a++) {
			double ang = RNG.nextDouble() * Math.PI * 2, dist = def.minR() + RNG.nextDouble() * (def.maxR() - def.minR());
			int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist), z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
			if (monster && data.isSafe(x + 0.5, z + 0.5)) continue;
			Integer y = findY(level, x, z, (int) p.getY(), def.kind().equals("water"));
			if (y == null) continue;
			Mob mob = type.create(level, EntitySpawnReason.NATURAL);
			if (mob == null) return;
			mob.snapTo(x + 0.5, def.kind().equals("fly") ? y + 3 : y, z + 0.5, RNG.nextFloat() * 360, 0);
			if (!level.noCollision(mob)) continue;
			if (monster) mob.addTag(WILD);
			level.addFreshEntity(mob);
			return;
		}
	}

	private static Integer findY(ServerLevel level, int x, int z, int cy, boolean water) {
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int y = cy + 24; y >= cy - 30; y--) {
			m.set(x, y, z);
			if (!level.hasChunkAt(m)) return null;
			BlockState s = level.getBlockState(m);
			if (water) {
				// one block under the surface, so fish have room to swim
				if (s.is(Moonwater.BLOCK) && level.getBlockState(m.below()).is(Moonwater.BLOCK)) return y - 1;
				continue;
			}
			if (s.is(ModBlocks.PALE_REGOLITH) || s.is(ModBlocks.MOONLIT_TURF) || s.is(ModBlocks.UMBRAL_SLATE)) {
				if (level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty() && level.getFluidState(m.above()).isEmpty()
						&& level.getBlockState(m.above(2)).isAir()) return y + 1;
			}
		}
		return null;
	}
}
