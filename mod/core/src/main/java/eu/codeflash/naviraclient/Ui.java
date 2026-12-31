package eu.codeflash.naviraclient;

import java.util.HashMap;
import java.util.Map;

/** Farben und Bausteine im Stil des Navira Launchers, mit denselben Flächen wie NaviraMENUS. */
final class Ui {
	static final int INK = 0xFFEEF2FA;
	static final int SOFT = 0xFFC9D2E6;
	static final int MUTED = 0xFFA3AEC4;
	static final int OFF = 0xFF5F697D;
	static final int WHITE = 0xFFFFFFFF;
	static final int GREEN = 0xFF58D39B;
	static final int YELLOW = 0xFFFFCF5C;
	static final int DANGER = 0xFFFF7A7A;
	static final int LINE = 0x14FFFFFF;

	private static final String HUD = "textures/gui/ui/hud.png";
	private static final String HUD_KEY = "textures/gui/ui/hud_key.png";
	private static final String HUD_BUTTON = "textures/gui/ui/hud_button.png";
	private static final String HUD_BAR = "textures/gui/ui/hud_bar.png";

	/** Deckkraft für alles, was gerade gezeichnet wird. */
	static float fade = 1F;

	/** Größe in GUI-Einheiten und Breite des Rands, der beim Vergrößern gleich bleibt. */
	private record Sprite(String path, int width, int height, int edge) {
	}

	private static final Map<String, Sprite> SPRITES = new HashMap<>();

	static {
		add("card", 88, 50, 6);
		add("chip", 64, 13, 4);
		add("danger", 96, 20, 5);
		add("danger_hover", 96, 20, 5);
		add("field", 96, 20, 5);
		add("field_hover", 96, 20, 5);
		add("hud", 64, 14, 4);
		add("inset", 64, 12, 4);
		add("panel", 128, 64, 7);
		add("pill", 96, 16, 5);
		add("primary", 96, 20, 5);
		add("primary_hover", 96, 20, 5);
		add("ring", 88, 50, 6);
		add("ring_hover", 88, 50, 6);
		add("ring_on", 88, 50, 7);
		add("soft", 96, 20, 5);
		add("soft_hover", 96, 20, 5);
		add("tag", 64, 13, 4);
		add("window", 128, 64, 8);
		add("track", 64, 3, 0);
		add("track_fill", 64, 3, 0);
	}

	private Ui() {
	}

	private static void add(String name, int width, int height, int edge) {
		SPRITES.put(name, new Sprite("textures/gui/ui/" + name + ".png", width, height, edge));
	}

	static int faded(int argb) {
		return fade >= 1F ? argb : Math.round((argb >>> 24) * fade) << 24 | argb & 0xFFFFFF;
	}

	static int alpha(int argb, float alpha) {
		return Math.round((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
	}

	static void fill(Gfx gfx, int x, int y, int width, int height, int argb) {
		int color = faded(argb);

		if (color >>> 24 > 1) {
			gfx.fill(x, y, x + width, y + height, color);
		}
	}

	private static int tint(String sprite) {
		return switch (sprite) {
			case "primary", "tag", "track_fill" -> Theme.current().accent;
			case "primary_hover" -> Theme.current().hover;
			case "ring_on" -> Theme.current().bright;
			default -> 0xFFFFFFFF;
		};
	}

	static void sprite(Gfx gfx, String name, int x, int y, int width, int height) {
		sprite(gfx, name, x, y, width, height, tint(name));
	}

	/** Fläche mit Rundungen, die sich beim Vergrößern nicht verzerren. */
	static void sprite(Gfx gfx, String name, int x, int y, int width, int height, int tint) {
		int argb = faded(tint);

		if (argb >>> 24 < 2 || width <= 0 || height <= 0) {
			return;
		}

		Sprite sprite = SPRITES.get(name);
		int edge = Math.min(sprite.edge, Math.min(width, height) / 2);

		if (edge == 0) {
			gfx.part(sprite.path, x, y, width, height, 0F, 0F, width, height, width, height, argb);
			return;
		}

		int innerWidth = width - 2 * edge;
		int innerHeight = height - 2 * edge;

		for (int row = 0; row < 3; row++) {
			int partY = row == 0 ? 0 : row == 1 ? edge : height - edge;
			int partHeight = row == 1 ? innerHeight : edge;
			int v = row == 0 ? 0 : row == 1 ? edge : sprite.height - edge;
			int sourceHeight = row == 1 ? sprite.height - 2 * edge : edge;

			if (partHeight > 0) {
				gfx.part(sprite.path, x, y + partY, edge, partHeight, 0F, v, edge, sourceHeight, sprite.width, sprite.height, argb);

				if (innerWidth > 0) {
					gfx.part(sprite.path, x + edge, y + partY, innerWidth, partHeight, edge, v, sprite.width - 2 * edge, sourceHeight, sprite.width, sprite.height, argb);
				}

				gfx.part(sprite.path, x + width - edge, y + partY, edge, partHeight, sprite.width - edge, v, edge, sourceHeight, sprite.width, sprite.height, argb);
			}
		}
	}

	/**
	 * Fläche hinter einer Anzeige, mit so wenigen Zeichenbefehlen wie möglich: Häufige Größen haben ein eigenes Bild und
	 * brauchen nur einen, einzeilige Anzeigen drei. Nur der Rest wird aus neun Teilen gebaut.
	 */
	static void surface(Gfx gfx, int x, int y, int width, int height, int argb) {
		String whole = height == 19 && width == 19 ? HUD_KEY : height == 19 && width == 29 ? HUD_BUTTON : height == 12 && width == 61 ? HUD_BAR : null;

		if (whole != null) {
			gfx.part(whole, x, y, width, height, 0F, 0F, width, height, width, height, argb);
		} else if (height == HudModule.ROW && width > 8) {
			gfx.part(HUD, x, y, 4, height, 0F, 0F, 4, height, 64, height, argb);
			gfx.part(HUD, x + 4, y, width - 8, height, 4F, 0F, 56, height, 64, height, argb);
			gfx.part(HUD, x + width - 4, y, 4, height, 60F, 0F, 4, height, 64, height, argb);
		} else {
			sprite(gfx, "hud", x, y, width, height, argb);
		}
	}

	/** Ganzes Bild ohne feste Ränder. */
	static void image(Gfx gfx, String path, int x, int y, int width, int height, int argb) {
		gfx.part(path, x, y, width, height, 0F, 0F, width, height, width, height, faded(argb));
	}

	static void left(Gfx gfx, String text, Type type, float x, float middle, int space, int argb) {
		Label.of(text, type).left(gfx, x, middle, space, argb);
	}

	static void center(Gfx gfx, String text, Type type, float center, float middle, int space, int argb) {
		Label label = Label.of(text, type);
		label.left(gfx, center - Math.min(space, label.width) / 2F, middle, space, argb);
	}

	static void right(Gfx gfx, String text, Type type, float right, float middle, int space, int argb) {
		Label label = Label.of(text, type);
		label.left(gfx, right - Math.min(space, label.width), middle, space, argb);
	}

	/** Umbricht an Leerzeichen auf höchstens {@code lines} Zeilen. */
	static java.util.List<String> wrap(String text, Type type, int width, int lines) {
		java.util.List<String> result = new java.util.ArrayList<>();
		StringBuilder line = new StringBuilder();

		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;

			if (!line.isEmpty() && Label.of(next, type).width > width) {
				if (result.size() == lines - 1) {
					result.add(line + " …");
					return result;
				}

				result.add(line.toString());
				line.setLength(0);
				line.append(word);
			} else {
				line.setLength(0);
				line.append(next);
			}
		}

		result.add(line.toString());
		return result;
	}

	static void toggle(Gfx gfx, int x, int y, float on) {
		image(gfx, "textures/gui/ui/switch_off.png", x, y, 20, 11, alpha(WHITE, 1F - on));
		image(gfx, "textures/gui/ui/switch_on.png", x, y, 20, 11, alpha(Theme.current().accent, on));

		if (on > 0F) {
			image(gfx, "textures/gui/ui/switch_dot.png", x + 2 + Math.round(9F * on), y + 2, 7, 7, alpha(WHITE, on));
		}
	}

	/** Farbe von Grün über Gelb nach Rot, {@code part} von 1 bis 0. */
	static int health(float part) {
		return part > 0.5F ? GREEN : part > 0.25F ? YELLOW : DANGER;
	}
}
