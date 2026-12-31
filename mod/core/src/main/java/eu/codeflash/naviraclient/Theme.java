package eu.codeflash.naviraclient;

import java.util.Locale;
import java.util.Map;

import eu.codeflash.naviracore.NaviraCore;
import eu.codeflash.naviracore.SettingsFile;

/** Das Design teilen sich alle Navira-Mods und der Launcher. Farben wie in NaviraMENUS. */
public enum Theme {
	WINTER(0xFF2F6FED, 0xFF3D7DFA, 0xFF5B93FF, "Winter", "Winter"),
	AUTUMN(0xFFD9502E, 0xFFE8623F, 0xFFFF9064, "Herbst", "Autumn"),
	BAMBOO(0xFF2F9246, 0xFF3BA554, 0xFF6BD583, "Bambus", "Bamboo"),
	CORAL(0xFF8A4FE0, 0xFF9A62EE, 0xFFBE94FF, "Koralle", "Coral"),
	CITY(0xFF128A9C, 0xFF1A9EB2, 0xFF4FD6E8, "Tiefe Stadt", "Deep City");

	private static final SettingsFile DESIGN = NaviraCore.design();
	private static Theme current = WINTER;

	public final String key = name().toLowerCase(Locale.ROOT);
	final T title;
	final int accent;
	final int hover;
	final int bright;

	Theme(int accent, int hover, int bright, String german, String english) {
		this.accent = accent;
		this.hover = hover;
		this.bright = bright;
		this.title = T.of(german, english);
	}

	/** Helle Farbe des Designs ohne Deckkraft. */
	public int color() {
		return this.bright & 0xFFFFFF;
	}

	public static Theme current() {
		return current;
	}

	static void load() {
		current = find(DESIGN.text("theme", WINTER.key), WINTER);
	}

	/** {@code true}: Der Launcher oder eine andere Mod hat das Design geändert. */
	static boolean refresh() {
		if (!DESIGN.refresh()) {
			return false;
		}

		load();
		return true;
	}

	static void select(Theme theme) {
		current = theme;
		Config.later(() -> DESIGN.put(Map.of("theme", theme.key)));
	}

	static Theme find(String name, Theme fallback) {
		for (Theme theme : values()) {
			if (theme.key.equalsIgnoreCase(name) || theme.title.german().equalsIgnoreCase(name) || theme.title.english().equalsIgnoreCase(name)) {
				return theme;
			}
		}

		return fallback;
	}
}
