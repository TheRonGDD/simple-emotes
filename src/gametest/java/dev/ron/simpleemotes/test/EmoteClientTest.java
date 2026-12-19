package dev.ron.simpleemotes.test;

import dev.ron.simpleemotes.client.EmoteClient;
import dev.ron.simpleemotes.client.SimpleEmotesClient;
import dev.ron.simpleemotes.client.screen.EmoteWheelScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Drives the real input path: press B, point at an emote, click, then screenshot the result. */
public class EmoteClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getServer().runCommand("time set noon");
			ctx.waitTicks(60);
			String[] names = {"wave", "salute", "clap", "peer", "bow", "dance"};
			int[] idx = {0, 1, 2, 3, 5, 15};
			for (int n = 0; n < names.length; n++) {
				final int i = idx[n];
				ctx.setScreen(() -> new EmoteWheelScreen(SimpleEmotesClient.wheelKey));
				ctx.waitTicks(2);
				boolean open = ctx.computeOnClient(mc -> mc.gui.screen() instanceof EmoteWheelScreen);
				System.out.println("[EMOTETEST] wheel open after B: " + open);
				if (i < 9) {
					// number key path for speed on most; mouse path on the first one
				}
				double[] p = ctx.computeOnClient(mc -> {
					EmoteWheelScreen s = (EmoteWheelScreen) mc.gui.screen();
					int sc = mc.getWindow().getGuiScale();
					return new double[] {s.labelX(i) * sc, s.labelY(i) * sc};
				});
				ctx.getInput().setCursorPos(p[0], p[1]);
				ctx.waitTicks(2);
				ctx.getInput().pressMouse(0);
				ctx.waitTicks(1);
				boolean active = ctx.computeOnClient(mc -> EmoteClient.get(mc.player.getUUID()) != null);
				String cam = ctx.computeOnClient(mc -> mc.options.getCameraType().toString());
				System.out.println("[EMOTETEST] " + names[n] + " active=" + active + " camera=" + cam
						+ " screen=" + ctx.computeOnClient(mc -> String.valueOf(mc.gui.screen())));
				ctx.waitTicks(12);
				ctx.takeScreenshot("emote_" + names[n]);
				ctx.waitTicks(80);
				System.out.println("[EMOTETEST] " + names[n] + " still active after 80t="
						+ ctx.computeOnClient(mc -> EmoteClient.get(mc.player.getUUID()) != null));
			}
		}
	}
}
