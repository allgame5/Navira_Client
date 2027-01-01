package eu.codeflash.naviraclient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Eine Funktion der Mod, die sich einzeln an- und ausschalten lässt. */
public abstract class Module {
	enum Category {
		HUD(Icon.MONITOR, "HUD", "HUD"),
		PVP(Icon.SWORDS, "PvP", "PvP"),
		VISUALS(Icon.EYE, "Optik", "Visuals"),
		UTILITY(Icon.TOOL, "Nützliches", "Utility");

		final Icon icon;
		final T title;

		Category(Icon icon, String german, String english) {
			this.icon = icon;
			this.title = T.of(german, english);
		}
	}

	final String id;
	final Category category;
	final Icon icon;
	final T name;
	final T info;
	final boolean initial;
	final List<Setting> settings = new ArrayList<>();
	/** Schaltet die Funktion um. Funktionen zum Halten benutzen sie selbst, siehe {@link #pressed}. */
	final Setting.Key key;

	private boolean on;
	/** Für die weiche Bewegung des Schalters im Menü. */
	float shown;

	Module(String id, Category category, Icon icon, boolean initial, String key, T name, T info) {
		this.id = id;
		this.category = category;
		this.icon = icon;
		this.initial = initial;
		this.name = name;
		this.info = info;
		this.key = new Setting.Key("key", "Taste", "Key", key);
	}

	public final boolean on() {
		return this.on;
	}

	/** Nur über {@link Client#set}, damit die Listen der laufenden Funktionen stimmen. */
	final void switchTo(boolean on) {
		if (this.on != on) {
			this.on = on;

			if (on) {
				enabled();
			} else {
				disabled();
			}
		}
	}

	/** Eingeschaltet, auch beim Start und nach einem Profilwechsel. */
	void enabled() {
		changed();
	}

	void disabled() {
	}

	/** Eine Einstellung hat sich geändert. */
	void changed() {
	}

	/** Zwanzigmal in der Sekunde, nur eingeschaltet und in einer Welt. */
	void tick() {
	}

	/** Ob {@link #tick} gebraucht wird. Sonst kostet die Funktion im Spiel gar nichts. */
	boolean ticks() {
		return false;
	}

	/** Eine Taste wurde im Spiel gedrückt. {@code true}: Das war die Taste dieser Funktion. */
	boolean pressed(String key) {
		if (!key.equals(this.key.bound)) {
			return false;
		}

		Client.set(this, !this.on);
		Notifications.toggled(this);
		return true;
	}

	void released(String key) {
	}

	final Setting.Toggle toggle(String key, String german, String english, boolean initial) {
		return add(new Setting.Toggle(key, german, english, initial));
	}

	final Setting.Slider slider(String key, String german, String english, int min, int max, int step, int initial, IntFunction<String> format) {
		return add(new Setting.Slider(key, german, english, min, max, step, initial, format));
	}

	final Setting.Slider percent(String key, String german, String english, int min, int max, int initial) {
		return slider(key, german, english, min, max, 5, initial, value -> value + " %");
	}

	final Setting.Choice choice(String key, String german, String english, String... options) {
		return add(new Setting.Choice(key, german, english, options));
	}

	final Setting.Color color(String key, String german, String english, String initial) {
		return add(new Setting.Color(key, german, english, initial));
	}

	final Setting.Text text(String key, String german, String english, String initial, int limit) {
		return add(new Setting.Text(key, german, english, initial, limit));
	}

	final Setting.Key key(String key, String german, String english, String initial) {
		return add(new Setting.Key(key, german, english, initial));
	}

	private <S extends Setting> S add(S setting) {
		this.settings.add(setting);
		return setting;
	}

	/** Auswahl, die das Menü als Bilder zeigt, oder {@code null}. */
	Setting.Choice pictured;

	/** Zeichnet eine Möglichkeit von {@link #pictured} in die Mitte einer Kachel. */
	void picture(Gfx gfx, int index, int centerX, int centerY) {
	}

	/** Hat in den Einstellungen eine eigene Vorschau. */
	boolean previews;

	void preview(Gfx gfx, float x, float y) {
	}
}
