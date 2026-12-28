package com.crescent;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public enum ArmorSet {
	MOONWEAVE("moonweave", 22, 2, 6, 5, 2, 18, 0, 0),
	CELESTITE("celestite", 35, 4, 8, 6, 4, 22, 2, 0),
	ECLIPSE("eclipse", 40, 4, 9, 7, 4, 18, 3, 0.1f),
	AXOLOTL("axolotl", 42, 5, 9, 7, 5, 20, 4, 0.1f),
	STARFORGED("starforged", 60, 6, 11, 9, 6, 28, 5, 0.2f);

	public final String id;
	public final int durability;
	public final ArmorMaterial material;

	ArmorSet(String id, int durability, int helmet, int chest, int legs, int boots, int enchant, float toughness, float knockback) {
		this.id = id;
		this.durability = durability;
		this.material = new ArmorMaterial(durability,
				Map.of(ArmorType.HELMET, helmet, ArmorType.CHESTPLATE, chest, ArmorType.LEGGINGS, legs, ArmorType.BOOTS, boots, ArmorType.BODY, chest),
				enchant, SoundEvents.ARMOR_EQUIP_NETHERITE, toughness, knockback,
				TagKey.create(Registries.ITEM, CrescentMod.id("repairs_" + id)),
				ResourceKey.create(EquipmentAssets.ROOT_ID, CrescentMod.id(id)));
	}
}
