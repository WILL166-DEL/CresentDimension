package com.crescent;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The guide book. Every player gets one the first time they join a world. */
public class GuideItem extends Item {
	/** Set by the client, so a dedicated server never loads screen code. */
	public static Runnable open = () -> {};

	public GuideItem(Properties properties) { super(properties); }

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) open.run();
		return InteractionResult.SUCCESS;
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(player -> {
			if (!CrescentData.get(player.level().getServer()).firstJoin(player.getUUID())) return;
			ItemStack guide = new ItemStack(ModItems.CRESCENT_GUIDE);
			if (!player.getInventory().add(guide)) Block.popResource(player.level(), player.blockPosition(), guide);
			player.sendSystemMessage(Component.literal("You received the Crescent Guide. Hold it and right-click to read how to reach and survive the Crescent Dimension.").withColor(Fx.CYAN));
		});
	}
}
