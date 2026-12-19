package dev.ron.simpleemotes.client;

import dev.ron.simpleemotes.Emote;

/** Duck interface mixed into AvatarRenderState to carry emote data from extraction to the model. */
public interface EmoteRenderState {
	Emote simpleemotes$getEmote();

	float simpleemotes$getTime();

	float simpleemotes$getWeight();

	void simpleemotes$set(Emote emote, float time, float weight);
}
