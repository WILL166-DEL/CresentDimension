package com.crescent.mixin;

import com.crescent.Moonwater;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Being in moonwater counts as being in water, so swimming, fish, boats and putting out fire all work. */
@Mixin(Entity.class)
abstract class MoonwaterEntityMixin {
	@Shadow
	@Final
	protected EntityFluidInteraction fluidInteraction;

	@Inject(method = "isInWater", at = @At("HEAD"), cancellable = true)
	private void crescent$moonwaterIsWater(CallbackInfoReturnable<Boolean> result) {
		if (fluidInteraction != null && fluidInteraction.isInFluid(Moonwater.TAG)) result.setReturnValue(true);
	}
}
