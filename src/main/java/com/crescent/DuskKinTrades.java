package com.crescent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Dusk Kin barter: right-click with the payment item in hand to trade; sneak + right-click to change the offer.
 * (A barter instead of the villager GUI, so it does not depend on the villager-trade internals that change every version.)
 */
public final class DuskKinTrades {
	private record Offer(Item cost, int costCount, Item result, int resultCount) {}

	private static final List<Offer> OFFERS = List.of(
			new Offer(ModItems.CRESCENT_SHARD, 4, Items.GOLDEN_APPLE, 1),
			new Offer(ModItems.CRESCENT_SHARD, 6, Items.ENDER_PEARL, 3),
			new Offer(ModItems.CRESCENT_SHARD, 8, Items.EXPERIENCE_BOTTLE, 6),
			new Offer(ModItems.CRESCENT_SHARD, 10, Items.DIAMOND_SWORD, 1),
			new Offer(ModItems.CRESCENT_SHARD, 12, Items.DIAMOND_CHESTPLATE, 1),
			new Offer(ModItems.CRESCENT_SHARD, 28, ModItems.ALL.get("axolotl_upgrade_smithing_template"), 1),
			new Offer(ModItems.CRESCENT_SHARD, 48, ModItems.ALL.get("starforged_upgrade_smithing_template"), 1),
			new Offer(ModItems.SHIMMERING_FLEECE, 2, Items.EXPERIENCE_BOTTLE, 4),
			new Offer(ModItems.SHIMMERING_FLEECE, 6, Items.ENDER_PEARL, 4),
			new Offer(ModItems.SHIMMERING_FLEECE, 20, Items.NETHERITE_INGOT, 1));
	private static final Map<UUID, Integer> SELECTED = new HashMap<>();

	private DuskKinTrades() {}

	public static void register() {
		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (entity.getType() != ModEntities.DUSK_KIN) return InteractionResult.PASS;
			if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

			int idx = SELECTED.getOrDefault(sp.getUUID(), 0) % OFFERS.size();
			if (sp.isShiftKeyDown()) {
				idx = (idx + 1) % OFFERS.size();
				SELECTED.put(sp.getUUID(), idx);
				describe(sp, OFFERS.get(idx), "Offer");
				return InteractionResult.SUCCESS;
			}
			Offer o = OFFERS.get(idx);
			ItemStack held = sp.getItemInHand(hand);
			if (held.is(o.cost()) && held.getCount() >= o.costCount()) {
				held.shrink(o.costCount());
				ItemStack reward = new ItemStack(o.result(), o.resultCount());
				if (!sp.getInventory().add(reward)) net.minecraft.world.level.block.Block.popResource(sp.level(), sp.blockPosition(), reward);
				describe(sp, o, "Traded");
			} else {
				describe(sp, o, "Needs");
			}
			return InteractionResult.SUCCESS;
		});
	}

	private static void describe(ServerPlayer p, Offer o, String prefix) {
		Component msg = Component.literal(prefix + ": " + o.costCount() + " ")
				.append(new ItemStack(o.cost()).getHoverName())
				.append(Component.literal(" -> " + o.resultCount() + " "))
				.append(new ItemStack(o.result()).getHoverName())
				.append(Component.literal("  (sneak + click = next offer)"));
		p.sendOverlayMessage(msg);
	}
}
