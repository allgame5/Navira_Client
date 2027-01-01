package eu.codeflash.naviraclient;

import java.util.Locale;

/**
 * Aussehen einer Anzeige. Jeder Stil ist ein Bild mit drei Ebenen (Fläche, Akzent, volle Form) in fünf Größen, gezeichnet
 * von tools/icons.py. So braucht eine Fläche meist nur einen oder drei Zeichenbefehle je Ebene.
 */
enum Look {
	NAVIRA("Navira", "Navira", true, false, 0, 0, 0, false),
	GLASS("Glas", "Glass", true, false, 0, 1, 1, true),
	STRIPE("Streifen", "Stripe", true, true, 0, 3, 0, false),
	NEON("Neon", "Neon", true, true, 4, 1, 1, false),
	GRADIENT("Verlauf", "Gradient", true, true, 4, 1, 1, false),
	OUTLINE("Kontur", "Outline", true, true, 0, 1, 1, true),
	PILL("Pille", "Pill", true, true, 0, 3, 3, false),
	MINIMAL("Minimal", "Minimal", false, true, 0, 0, 0, true),
	CYBER("Cyber", "Cyber", true, true, 0, 2, 2, false),
	LIGHT("Hell", "Light", true, false, 4, 1, 1, false),
	VANILLA("Vanilla", "Vanilla", true, false, 0, 0, 0, true),
	INVENTORY("Inventar", "Inventory", true, false, 0, 1, 1, false),
	TOOLTIP("Tooltip", "Tooltip", true, false, 0, 1, 1, true),
	SOFT("Weich", "Soft", true, false, 4, 1, 1, false),
	TOPBAR("Kopfleiste", "Top Bar", true, true, 0, 0, 0, false),
	CORNERS("Ecken", "Corners", true, true, 0, 1, 1, true),
	GLOW("Glut", "Glow", true, true, 0, 1, 1, false),
	GOLD("Gold", "Gold", true, false, 0, 1, 1, false),
	ICE("Eis", "Ice", true, false, 0, 1, 1, true),
	MIDNIGHT("Mitternacht", "Midnight", true, false, 0, 1, 1, false);

	private static final int SHEET_WIDTH = 128;
	private static final int LAYER = 70;
	private static final int MARGIN = 4;
	private static final int EDGE = 8;

	final String key = name().toLowerCase(Locale.ROOT);
	final T title;
	private final String path = "textures/gui/look/" + this.key + ".png";
	private final boolean base;
	private final boolean accented;
	/** So weit reichen Leuchten oder Schatten über die Fläche hinaus. */
	private final int outset;
	/** Zusätzlicher Platz links und rechts vom Inhalt. */
	final int left, right;
	/** Text braucht einen Schatten, weil die Fläche durchsichtig ist. */
	final boolean shadow;
	/** Sieht aus wie Minecraft selbst, auch die Schrift. */
	final boolean pixel;
	/** Helle Fläche mit dunkler Schrift. */
	final boolean bright;

	Look(String german, String english, boolean base, boolean accented, int outset, int left, int right, boolean shadow) {
		this.title = T.of(german, english);
		this.base = base;
		this.accented = accented;
		this.outset = outset;
		this.left = left;
		this.right = right;
		this.shadow = shadow;
		this.pixel = this.key.equals("vanilla") || this.key.equals("inventory") || this.key.equals("tooltip");
		this.bright = this.key.equals("light") || this.key.equals("inventory");
	}

	static String[] options() {
		String[] options = new String[3 * values().length];

		for (Look look : values()) {
			options[3 * look.ordinal()] = look.key;
			options[3 * look.ordinal() + 1] = look.title.german();
			options[3 * look.ordinal() + 2] = look.title.english();
		}

		return options;
	}

	/** Zeichnet die Fläche. {@code opacity} wirkt nur auf sie, nicht auf den Text. */
	void paint(Gfx gfx, int x, int y, int width, int height, int accent, float opacity) {
		if (this.base) {
			layer(gfx, 0, this.outset, x, y, width, height, Ui.faded(Ui.alpha(0xFFFFFFFF, opacity)));
		}

		if (this.accented) {
			layer(gfx, 1, this == NEON ? this.outset : 0, x, y, width, height, Ui.faded(Ui.alpha(accent, this == GRADIENT ? opacity : Math.min(1F, 0.35F + opacity))));
		}
	}

	/** Volle Form in einer Farbe, etwa für eine gedrückte Taste. */
	void shape(Gfx gfx, int x, int y, int width, int height, int argb) {
		layer(gfx, 2, 0, x, y, width, height, Ui.faded(argb));
	}

	private void layer(Gfx gfx, int layer, int out, int x, int y, int width, int height, int argb) {
		if (argb >>> 24 < 2 || width <= 0 || height <= 0) {
			return;
		}

		int top = layer * LAYER + MARGIN - out;
		int left = MARGIN - out;

		if (width == 19 && height == 19) {
			gfx.part(this.path, x - out, y - out, 19 + 2 * out, 19 + 2 * out, 48 + left, 22 + top, 19 + 2 * out, 19 + 2 * out, SHEET_WIDTH, 3 * LAYER, argb);
		} else if (width == 29 && height == 19) {
			gfx.part(this.path, x - out, y - out, 29 + 2 * out, 19 + 2 * out, 75 + left, 22 + top, 29 + 2 * out, 19 + 2 * out, SHEET_WIDTH, 3 * LAYER, argb);
		} else if (width == 61 && height == 12) {
			gfx.part(this.path, x - out, y - out, 61 + 2 * out, 12 + 2 * out, 56 + left, top, 61 + 2 * out, 12 + 2 * out, SHEET_WIDTH, 3 * LAYER, argb);
		} else if (height == HudModule.ROW && width >= 2 * EDGE) {
			row(gfx, x, y - out, width, height + 2 * out, out, left, top, 48, height + 2 * out, argb);
		} else {
			int edge = Math.min(EDGE, height / 2);
			row(gfx, x, y - out, width, edge + out, out, left, 22 + top, 40, edge + out, argb);

			if (height > 2 * edge) {
				row(gfx, x, y + edge, width, height - 2 * edge, out, left, 22 + top + out + EDGE, 40, 40 - 2 * EDGE, argb);
			}

			row(gfx, x, y + height - edge, width, edge + out, out, left, 22 + top + out + 40 - edge, 40, edge + out, argb);
		}
	}

	/** Eine Zeile aus linkem Rand, Mitte und rechtem Rand. {@code u}, {@code v}: Ecke der Vorlage samt Überstand. */
	private void row(Gfx gfx, int x, int y, int width, int height, int out, int u, int v, int sourceWidth, int sourceHeight, int argb) {
		int edge = Math.min(EDGE, width / 2);
		gfx.part(this.path, x - out, y, edge + out, height, u, v, edge + out, sourceHeight, SHEET_WIDTH, 3 * LAYER, argb);

		if (width > 2 * edge) {
			gfx.part(this.path, x + edge, y, width - 2 * edge, height, u + out + edge, v, sourceWidth - 2 * edge, sourceHeight, SHEET_WIDTH, 3 * LAYER, argb);
		}

		gfx.part(this.path, x + width - edge, y, edge + out, height, u + out + sourceWidth - edge, v, edge + out, sourceHeight, SHEET_WIDTH, 3 * LAYER, argb);
	}

	/** Passt eine Textfarbe an die Fläche an, die Deckkraft bleibt. */
	int ink(int argb, int accent) {
		int rgb = argb & 0xFFFFFF;
		int alpha = argb & 0xFF000000;

		if (this.bright) {
			if (rgb == (Ui.INK & 0xFFFFFF) || rgb == 0xFFFFFF) {
				return alpha | (this.pixel ? 0x3F3F3F : 0x161B26);
			}

			if (rgb == (Ui.MUTED & 0xFFFFFF)) {
				return alpha | 0x5B6478;
			}

			if (rgb == (Ui.OFF & 0xFFFFFF)) {
				return alpha | 0xA9B2C4;
			}

			// Helle Farben sind auf Weiß nicht lesbar.
			return alpha | (int) ((rgb >> 16 & 255) * 0.66F) << 16 | (int) ((rgb >> 8 & 255) * 0.66F) << 8 | (int) ((rgb & 255) * 0.72F);
		}

		// Ohne dunklen Grund braucht auch die Beschriftung mehr Kraft.
		if (this.shadow && rgb == (Ui.MUTED & 0xFFFFFF)) {
			return alpha | 0xE2E8F4;
		}

		if (this == ICE && rgb == (accent & 0xFFFFFF)) {
			return alpha | 0xFFFFFF;
		}

		if (this == GRADIENT) {
			if (rgb == (accent & 0xFFFFFF)) {
				return alpha | 0xFFFFFF;
			}

			if (rgb == (Ui.MUTED & 0xFFFFFF) || rgb == (Ui.OFF & 0xFFFFFF)) {
				return Ui.alpha(alpha | 0xFFFFFF, 0.78F);
			}

			if (rgb != (Ui.INK & 0xFFFFFF)) {
				// Grün, Gelb und Rot aufhellen, damit sie sich vom Verlauf abheben.
				return alpha | 255 - (255 - (rgb >> 16 & 255)) / 2 << 16 | 255 - (255 - (rgb >> 8 & 255)) / 2 << 8 | 255 - (255 - (rgb & 255)) / 2;
			}
		}

		return argb;
	}

	int track() {
		return this.bright ? 0x24101318 : this == GRADIENT ? 0x40000000 : 0x2BFFFFFF;
	}
}
