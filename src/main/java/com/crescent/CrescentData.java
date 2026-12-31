package com.crescent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What the mod remembers between restarts: who has the guide, where the gates are, and where each player last arrived. */
public final class CrescentData extends SavedData {
	private static final Codec<CrescentData> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("guided", List.of()).forGetter(d -> List.copyOf(d.guided)),
			BlockPos.CODEC.listOf().optionalFieldOf("gates", List.of()).forGetter(d -> d.gates),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC).optionalFieldOf("arrivals", Map.of()).forGetter(d -> d.arrivals)
	).apply(i, CrescentData::new));
	private static final SavedDataType<CrescentData> TYPE = new SavedDataType<>(CrescentMod.id("world"), CrescentData::new, CODEC, null);

	private final Set<UUID> guided = new HashSet<>();
	private final List<BlockPos> gates = new ArrayList<>();
	private final Map<UUID, BlockPos> arrivals = new HashMap<>();

	public CrescentData() {}

	private CrescentData(List<UUID> guided, List<BlockPos> gates, Map<UUID, BlockPos> arrivals) {
		this.guided.addAll(guided);
		this.gates.addAll(gates);
		this.arrivals.putAll(arrivals);
	}

	public static CrescentData get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

	/** True only the first time it is called for a player. */
	public boolean firstJoin(UUID player) {
		if (!guided.add(player)) return false;
		setDirty();
		return true;
	}

	public void addGate(BlockPos pos) {
		for (BlockPos g : gates) if (g.distSqr(pos) < 64) return;
		gates.add(pos.immutable());
		setDirty();
	}

	public void arrived(UUID player, BlockPos pos) {
		arrivals.put(player, pos.immutable());
		setDirty();
	}

	/** Measured flat, so height never brings a monster closer. */
	public boolean isSafe(double x, double z) {
		double r2 = ZoneSpawner.SAFE_RADIUS * ZoneSpawner.SAFE_RADIUS;
		for (BlockPos g : gates) if (flat(g, x, z) < r2) return true;
		for (BlockPos a : arrivals.values()) if (flat(a, x, z) < r2) return true;
		return false;
	}

	private static double flat(BlockPos p, double x, double z) {
		double dx = p.getX() + 0.5 - x, dz = p.getZ() + 0.5 - z;
		return dx * dx + dz * dz;
	}
}
