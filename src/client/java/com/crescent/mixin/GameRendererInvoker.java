package com.crescent.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
	@Invoker("setSpectatedEntityPostEffect")
	void crescent$setPostEffect(Identifier id);

	@Invoker("clearSpectatedEntityPostEffect")
	void crescent$clearPostEffect();
}
