package eu.codeflash.naviraclient;

import java.util.HashMap;
import java.util.Map;

/** Text samt Breite. Wird nur neu angelegt, wenn sich der Inhalt ändert, nicht in jedem Bild. */
public final class Label {
	private static final int CACHE = 600;
	private static final Map<Type, Map<String, Label>> LABELS = new HashMap<>();

	public final String plain;
	final Type type;
	final Object text;
	public final int width;

	private Label(String plain, Type type) {
		this.plain = plain;
		this.type = type;
		this.text = Client.game().text(plain, type);
		this.width = plain.isEmpty() ? 0 : Client.game().width(this.text);
	}

	/** Für Oberflächen, die immer dieselben Texte zeigen. */
	public static Label of(String plain, Type type) {
		Map<String, Label> labels = LABELS.computeIfAbsent(type, key -> new HashMap<>());

		if (labels.size() > CACHE) {
			labels.clear();
		}

		return labels.computeIfAbsent(plain, key -> new Label(key, type));
	}

	/** Für Anzeigen mit wechselndem Wert: Bleibt der Text gleich, bleibt auch das Objekt. */
	public static Label update(Label before, String plain, Type type) {
		return before != null && before.type == type && before.plain.equals(plain) ? before : new Label(plain, type);
	}

	/** Zeichnet mittig zu {@code middle}. */
	public void left(Gfx gfx, float x, float middle, int argb, boolean shadow) {
		int color = Ui.faded(argb);

		// Fast durchsichtigen Text zeichnen ältere Versionen voll deckend.
		if (this.width > 0 && color >>> 24 > 7) {
			gfx.text(this.text, x, Math.round((middle - this.type.middle) * 2F) / 2F, 1F, color, shadow);
		}
	}

	/** Wie {@link #left}, aber verkleinert, wenn der Platz nicht reicht. */
	public void left(Gfx gfx, float x, float middle, int space, int argb) {
		if (this.width <= space) {
			left(gfx, x, middle, argb, false);
			return;
		}

		float scale = Math.max(0.55F, (float) space / this.width);
		int color = Ui.faded(argb);

		if (color >>> 24 > 7) {
			gfx.text(this.text, x, middle - this.type.middle * scale, scale, color, false);
		}
	}
}
