package com.crescent.client;

import com.crescent.CrescentMod;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Reads the model files in assets/crescent/crescent_models. */
public final class ModelData {
	/** cubes: x, y, z, width, height, depth, u, v, grow x, grow y, grow z. */
	public record Bone(String name, String parent, float[] pos, float[] rot, List<float[]> cubes) {}

	private static final Gson GSON = new Gson();

	private ModelData() {}

	public static JsonObject load(String name) {
		try (InputStream in = ModelData.class.getResourceAsStream("/assets/crescent/crescent_models/" + name + ".json")) {
			if (in == null) throw new IOException("missing model " + name);
			return GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
		} catch (IOException e) {
			CrescentMod.LOGGER.error("Could not read Crescent model {}", name, e);
			throw new UncheckedIOException(e);
		}
	}

	public static Bone[] bones(JsonObject json, String key) { return GSON.fromJson(json.get(key), Bone[].class); }

	public static Map<String, PartDefinition> add(PartDefinition root, Bone[] bones) {
		Map<String, PartDefinition> parts = new HashMap<>();
		for (Bone bone : bones) {
			CubeListBuilder cubes = CubeListBuilder.create();
			for (float[] c : bone.cubes()) {
				cubes.texOffs((int) c[6], (int) c[7]).addBox(c[0], c[1], c[2], c[3], c[4], c[5], new CubeDeformation(c[8], c[9], c[10]));
			}
			PartDefinition parent = bone.parent().isEmpty() ? root : parts.get(bone.parent());
			parts.put(bone.name(), parent.addOrReplaceChild(bone.name(), cubes,
					PartPose.offsetAndRotation(bone.pos()[0], bone.pos()[1], bone.pos()[2], bone.rot()[0], bone.rot()[1], bone.rot()[2])));
		}
		return parts;
	}

	public static LayerDefinition mob(String name) {
		JsonObject json = load(name);
		MeshDefinition mesh = new MeshDefinition();
		add(mesh.getRoot(), bones(json, "bones"));
		return LayerDefinition.create(mesh, json.get("w").getAsInt(), json.get("h").getAsInt());
	}
}
