package dev.ron.simpleemotes.client.mixin;

import dev.ron.simpleemotes.Emote;
import dev.ron.simpleemotes.client.EmoteRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements EmoteRenderState {
	@Unique private Emote simpleemotes$emote;
	@Unique private float simpleemotes$time;
	@Unique private float simpleemotes$weight;

	@Override
	public Emote simpleemotes$getEmote() {
		return simpleemotes$emote;
	}

	@Override
	public float simpleemotes$getTime() {
		return simpleemotes$time;
	}

	@Override
	public float simpleemotes$getWeight() {
		return simpleemotes$weight;
	}

	@Override
	public void simpleemotes$set(Emote emote, float time, float weight) {
		simpleemotes$emote = emote;
		simpleemotes$time = time;
		simpleemotes$weight = weight;
	}
}
