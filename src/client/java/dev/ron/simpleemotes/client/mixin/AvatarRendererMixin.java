package dev.ron.simpleemotes.client.mixin;

import dev.ron.simpleemotes.client.EmoteClient;
import dev.ron.simpleemotes.client.EmoteRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void simpleemotes$extract(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		EmoteClient.Active active = EmoteClient.get(entity.getUUID());
		EmoteRenderState s = (EmoteRenderState) state;
		if (active == null) {
			s.simpleemotes$set(null, 0f, 0f);
		} else {
			s.simpleemotes$set(active.emote, EmoteClient.elapsed(active, partialTick), EmoteClient.weight(active, partialTick));
		}
	}
}
