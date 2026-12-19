package dev.ron.simpleemotes.client.screen;

import dev.ron.simpleemotes.Emote;
import dev.ron.simpleemotes.client.EmoteClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Compact radial picker: two elliptical rings around the cursor's start point. Hold the key and release
 * over an emote, or click one.
 */
public class EmoteWheelScreen extends Screen {
	private static final int INNER_COUNT = 8;
	private static final int LABEL_H = 12;
	// Ellipses (wider than tall) keep wide labels from colliding while staying tight vertically.
	private static final float INNER_RX = 88, INNER_RY = 40;
	private static final float OUTER_RX = 152, OUTER_RY = 80;
	/** Mouse must be this far from the centre before release-to-pick counts, so a quick tap does nothing. */
	private static final double DEAD_ZONE = 22;

	private final KeyMapping openKey;
	private final int[] cx = new int[Emote.values().length];
	private final int[] cy = new int[Emote.values().length];
	private final int[] halfW = new int[Emote.values().length];
	private int hovered = -1;

	public EmoteWheelScreen(KeyMapping openKey) {
		super(Component.translatable("simpleemotes.wheel.title"));
		this.openKey = openKey;
	}

	@Override
	protected void init() {
		Emote[] emotes = Emote.values();
		int centerX = width / 2, centerY = height / 2;
		int outerCount = emotes.length - INNER_COUNT;
		EmoteClient.LOG.info("[emote] wheel opened, gui {}x{}", width, height);
		for (int i = 0; i < emotes.length; i++) {
			boolean inner = i < INNER_COUNT;
			int idx = inner ? i : i - INNER_COUNT;
			int count = inner ? INNER_COUNT : outerCount;
			// Start at the top, go clockwise; outer ring offset half a slot so labels interleave.
			float angle = -Mth.PI / 2f + (idx + (inner ? 0f : 0.5f)) * (Mth.TWO_PI / count);
			cx[i] = centerX + Math.round(Mth.cos(angle) * (inner ? INNER_RX : OUTER_RX));
			cy[i] = centerY + Math.round(Mth.sin(angle) * (inner ? INNER_RY : OUTER_RY));
			halfW[i] = font.width(label(emotes[i])) / 2 + 5;
		}
	}

	private static Component label(Emote e) {
		Component c = Component.translatable(e.translationKey());
		return e.loop ? c.copy().append(" \u221E") : c;
	}

	private int pick(double mx, double my) {
		double cdx = mx - width / 2.0, cdy = my - height / 2.0;
		if (cdx * cdx + cdy * cdy < DEAD_ZONE * DEAD_ZONE) return -1;
		int best = -1;
		double bestD = 30 * 30;
		for (int i = 0; i < cx.length; i++) {
			double dx = mx - cx[i], dy = my - cy[i];
			if (Math.abs(dx) <= halfW[i] && Math.abs(dy) <= LABEL_H / 2.0 + 2) return i;
			double d = dx * dx + dy * dy;
			if (d < bestD) {
				bestD = d;
				best = i;
			}
		}
		return best;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		// Hover is computed from the live cursor every frame rather than relying on move events.
		hovered = pick(g.mouseX(), g.mouseY());
		Emote[] emotes = Emote.values();
		int centerX = width / 2, centerY = height / 2;

		for (int i = 0; i < emotes.length; i++) {
			boolean hot = i == hovered;
			int x0 = cx[i] - halfW[i], x1 = cx[i] + halfW[i];
			int y0 = cy[i] - LABEL_H / 2 - 1, y1 = cy[i] + LABEL_H / 2 + 1;
			g.fill(x0, y0, x1, y1, hot ? 0xF0F0C040 : 0xC0202030);
			g.outline(x0, y0, x1 - x0, y1 - y0, hot ? 0xFFFFFFFF : 0x60FFFFFF);
			g.centeredText(font, label(emotes[i]), cx[i], cy[i] - 4, hot ? 0xFF101010 : 0xFFFFFFFF);
		}

		Component center = hovered >= 0
				? Component.translatable(emotes[hovered].translationKey())
				: Component.translatable("simpleemotes.wheel.title");
		g.centeredText(font, center, centerX, centerY - 4, 0xFFFFE070);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// Pick on press: some mod setups swallow the release event inside screens. A click no longer
		// cancels emotes, so closing the screen with the button still down is harmless.
		int i = pick(event.x(), event.y());
		EmoteClient.LOG.info("[emote] wheel click button={} at {},{} -> {}", event.button(), event.x(), event.y(), i);
		// Any button picks: swapped or left-handed mouse setups report the primary click as button 1.
		if (event.button() <= 2) {
			if (i < 0) i = hovered;
			if (i >= 0) {
				choose(i);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (openKey.matches(event)) {
			EmoteClient.LOG.info("[emote] wheel key released, hovered={}", hovered);
			if (hovered >= 0) choose(hovered);
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (openKey.matches(event)) {
			onClose();
			return true;
		}
		int key = event.key();
		if (key >= 49 && key <= 57) { // 1-9
			choose(key - 49);
			return true;
		}
		return super.keyPressed(event);
	}

	private void choose(int i) {
		onClose();
		EmoteClient.playLocal(Emote.values()[i]);
	}

	public int labelX(int i) {
		return cx[i];
	}

	public int labelY(int i) {
		return cy[i];
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
