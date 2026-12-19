package dev.ron.simpleemotes.client.mixin;

import dev.ron.simpleemotes.client.EmoteAnimator;
import dev.ron.simpleemotes.client.EmoteRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// High priority so our TAIL inject runs after other animation mods (e.g. Not Enough Animations) and wins.
@Mixin(value = PlayerModel.class, priority = 2000)
public class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void simpleemotes$animate(AvatarRenderState state, CallbackInfo ci) {
		EmoteRenderState s = (EmoteRenderState) state;
		if (s.simpleemotes$getEmote() != null && s.simpleemotes$getWeight() > 0f) {
			if (dev.ron.simpleemotes.client.EmoteClient.logNextRender) {
				dev.ron.simpleemotes.client.EmoteClient.logNextRender = false;
				dev.ron.simpleemotes.client.EmoteClient.LOG.info("[emote] posing player model for {} (weight {})",
						s.simpleemotes$getEmote().id, s.simpleemotes$getWeight());
			}
			EmoteAnimator.apply((PlayerModel) (Object) this, s.simpleemotes$getEmote(), s.simpleemotes$getTime(), s.simpleemotes$getWeight());
		}
	}
}
