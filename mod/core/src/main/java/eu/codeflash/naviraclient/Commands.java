package eu.codeflash.naviraclient;

import java.util.Locale;

/** Eigene Befehle. Sie beginnen mit einem Punkt und gehen nie an den Server. */
final class Commands {
	private static final String LIST = ".help  .toggle <modul>  .bind <modul> <taste|none>  .profile <name>  .theme <name>  .wp add|remove|list <name>  .config export|import|reset  .hud  .menu  .friend <name>  .calc <rechnung>  .perf";

	private Commands() {
	}

	/** {@code true}: Das war ein eigener Befehl. */
	static boolean run(String message) {
		// „...“ oder „.“ allein ist eine gewöhnliche Nachricht.
		if (!message.matches("\\.[a-zA-Z]+( .*)?")) {
			return false;
		}

		String[] words = message.substring(1).strip().split("\\s+", 3);
		String rest = words.length > 1 ? message.substring(1).strip().substring(words[0].length()).strip() : "";

		switch (words[0].toLowerCase(Locale.ROOT)) {
			case "help", "hilfe" -> tell(LIST);
			case "toggle", "t" -> toggle(rest);
			case "bind" -> bind(words);
			case "profile", "profil" -> tell(rest.isEmpty() ? T.t("Profile: ", "Profiles: ") + String.join(", ", Config.PROFILES)
					: Config.select(rest) ? T.t("Profil geladen: ", "Profile loaded: ") + Config.profile : T.t("Dieses Profil gibt es nicht: ", "There is no such profile: ") + rest);
			case "theme", "design" -> theme(rest);
			case "wp", "waypoint" -> waypoint(words);
			case "config" -> config(rest);
			case "friend", "freund", "f" -> {
				if (rest.matches("[A-Za-z0-9_]{1,16}")) {
					Social.add(rest);
				} else {
					tell(".friend <name>");
				}
			}
			case "calc", "rechne" -> tell(rest + " = " + Calculator.solve(rest));
			case "hud" -> Client.next(() -> Client.editHud(null));
			case "menu" -> Client.next(Client::openMenu);
			case "perf", "leistung" -> {
				double[] measured = Client.measure();
				tell(T.t("Eigener Verbrauch seit der letzten Abfrage: ", "Own cost since the last query: ") + HudModules.decimal(measured[0] / 1000.0, 2) + T.t(" ms je Bild, ", " ms per frame, ")
						+ HudModules.decimal(measured[1] / 1000.0, 2) + T.t(" ms je Tick", " ms per tick"));
			}
			default -> tell(T.t("Unbekannter Befehl. ", "Unknown command. ") + LIST);
		}

		return true;
	}

	private static void tell(String text) {
		Client.game().tell(text);
	}

	private static Module find(String name) {
		Module module = Client.module(name);

		if (module == null) {
			tell(T.t("Diese Funktion gibt es nicht: ", "There is no such module: ") + name);
		}

		return module;
	}

	private static void toggle(String name) {
		Module module = find(name);

		if (module != null) {
			Client.set(module, !module.on());
			tell(module.name.get() + ": " + (module.on() ? T.t("an", "on") : T.t("aus", "off")));
		}
	}

	private static void bind(String[] words) {
		if (words.length < 3) {
			tell(".bind <modul> <taste|none>");
			return;
		}

		Module module = find(words[1]);

		if (module == null) {
			return;
		}

		String key = words[2].toLowerCase(Locale.ROOT);
		module.key.bound = key.equals("none") ? "" : key.startsWith("key.") ? key : "key.keyboard." + key;
		Config.touch();
		tell(module.name.get() + ": " + (module.key.bound.isEmpty() ? T.t("keine Taste", "no key") : Client.game().keyLabel(module.key.bound)));
	}

	private static void theme(String name) {
		Theme theme = Theme.find(name, null);

		if (theme == null) {
			StringBuilder names = new StringBuilder();

			for (Theme each : Theme.values()) {
				names.append(names.isEmpty() ? "" : ", ").append(each.title);
			}

			tell("Designs: " + names);
		} else {
			Theme.select(theme);
			tell("Design: " + theme.title);
		}
	}

	private static void waypoint(String[] words) {
		String action = words.length > 1 ? words[1].toLowerCase(Locale.ROOT) : "list";
		String name = words.length > 2 ? words[2] : "";

		switch (action) {
			case "add" -> {
				Waypoints.Waypoint point = Waypoints.add(name, 0);
				tell(point == null ? T.t("Es sind schon zu viele Orte.", "There are too many places.") : T.t("Gespeichert: ", "Saved: ") + describe(point));
			}
			case "remove", "del" -> {
				boolean removed = Waypoints.ALL.removeIf(point -> point.name.equalsIgnoreCase(name));

				if (removed) {
					Waypoints.save();
				}

				tell(removed ? T.t("Gelöscht: ", "Deleted: ") + name : T.t("Diesen Ort gibt es nicht: ", "There is no such place: ") + name);
			}
			default -> {
				if (Waypoints.ALL.isEmpty()) {
					tell(T.t("Hier sind noch keine Orte gespeichert.", "No places saved here yet."));
				}

				Waypoints.ALL.forEach(point -> tell(describe(point)));
			}
		}
	}

	private static String describe(Waypoints.Waypoint point) {
		return point.name + " (" + point.x + " " + point.y + " " + point.z + ")";
	}

	private static void config(String action) {
		switch (action.toLowerCase(Locale.ROOT)) {
			case "export" -> {
				Client.game().setClipboard(Config.export());
				tell(T.t("Profil in die Zwischenablage kopiert.", "Profile copied to the clipboard."));
			}
			case "import" -> tell(Config.restore(Client.game().clipboard()) ? T.t("Profil übernommen.", "Profile imported.") : T.t("In der Zwischenablage ist kein Navira-Profil.", "There is no Navira profile in the clipboard."));
			case "reset" -> {
				Config.reset();
				tell(T.t("Profil zurückgesetzt.", "Profile reset."));
			}
			default -> tell(".config export|import|reset");
		}
	}
}
