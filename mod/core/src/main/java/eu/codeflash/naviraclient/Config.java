package eu.codeflash.naviraclient;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Profile und alle Einstellungen. Sie gelten in jeder Instanz, mit NaviraCORE auch auf anderen PCs.
 * Gespeichert wird nur, was vom Standard abweicht, und zwar neben dem Spiel in einem eigenen Thread.
 */
final class Config {
	/** Liest gespeicherte Werte, aus der Datei oder aus der Zwischenablage. */
	interface Reader {
		boolean flag(String key, boolean fallback);

		int number(String key, int fallback);

		String text(String key, String fallback);
	}

	static final String FIRST = "Standard";
	static final int MAX_PROFILES = 12;
	private static final String CODE = "NAVIRA1:";
	private static final long DELAY_NANOS = 1_500_000_000L;

	private static final Link.Store FILE = Link.settings();
	/** Beendet sich nach ein paar Sekunden ohne Arbeit selbst. */
	private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(1, 1, 5L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), task -> {
		Thread thread = new Thread(task, "Navira Client");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		return thread;
	});

	static {
		WORKER.allowCoreThreadTimeOut(true);
	}

	/** Deckkraft der Flächen hinter den Anzeigen in Prozent. */
	static int background = 75;
	static boolean shadow;
	static boolean notifications = true;
	static boolean animations = true;
	/** Knopf im Pausemenü. */
	static boolean pauseButton = true;

	static String profile = FIRST;
	/** Mit einem Stern markierte Funktionen, in jedem Profil dieselben. */
	static final java.util.Set<String> FAVORITES = new java.util.LinkedHashSet<>();
	static final List<String> PROFILES = new ArrayList<>();

	/** Was von diesem Profil in der Datei vom Standard abweicht. */
	private static final Map<String, Object> SAVED = new HashMap<>();
	private static boolean dirty;
	private static long changed;

	private Config() {
	}

	static void later(Runnable task) {
		WORKER.execute(task);
	}

	static void load() {
		PROFILES.clear();

		for (String name : FILE.text("profiles", FIRST).split("\n")) {
			if (validName(name) && !PROFILES.contains(name)) {
				PROFILES.add(name);
			}
		}

		if (PROFILES.isEmpty()) {
			PROFILES.add(FIRST);
		}

		profile = FILE.text("profile", PROFILES.get(0));

		if (!PROFILES.contains(profile)) {
			profile = PROFILES.get(0);
		}

		FAVORITES.clear();

		for (String id : FILE.text("favorites", "").split("\n")) {
			if (!id.isBlank()) {
				FAVORITES.add(id);
			}
		}

		background = Math.max(0, Math.min(100, FILE.number("background", 75)));
		shadow = FILE.flag("shadow", false);
		notifications = FILE.flag("notifications", true);
		animations = FILE.flag("animations", true);
		pauseButton = FILE.flag("pause", true);
		loadProfile();
	}

	private static void loadProfile() {
		SAVED.clear();
		apply(FILE, "p." + profile + ".");
		collect(false).forEach(SAVED::put);
	}

	private static void apply(Reader from, String prefix) {
		for (Module module : Client.MODULES) {
			String start = prefix + module.id + ".";
			module.key.load(from, start + "key");

			for (Setting setting : module.settings) {
				setting.load(from, start + setting.key);
			}

			if (module instanceof HudModule hud) {
				hud.place(from.text(start + "place", ""));
			}

			module.switchTo(from.flag(start + "on", module.initial));
			module.changed();
		}

		Client.rebuild();
	}

	/** Alle Werte des Profils oder nur die, die vom Standard abweichen. */
	private static Map<String, Object> collect(boolean all) {
		Map<String, Object> values = new HashMap<>();

		for (Module module : Client.MODULES) {
			if (all || module.on() != module.initial) {
				values.put(module.id + ".on", module.on());
			}

			if (all || !module.key.isDefault()) {
				values.put(module.id + ".key", module.key.value());
			}

			for (Setting setting : module.settings) {
				if (all || !setting.isDefault()) {
					values.put(module.id + "." + setting.key, setting.value());
				}
			}

			if (module instanceof HudModule hud && (all || !hud.placeIsDefault())) {
				values.put(module.id + ".place", hud.place());
			}
		}

		return values;
	}

	/** Eine Einstellung wurde geändert. Gespeichert wird gesammelt, etwas später. */
	static void touch() {
		dirty = true;
		changed = System.nanoTime();
	}

	static void tick() {
		if (dirty && System.nanoTime() - changed > DELAY_NANOS) {
			save();
		}
	}

	static void save() {
		if (!dirty) {
			return;
		}

		dirty = false;
		Map<String, Object> now = collect(false);
		Map<String, Object> write = new HashMap<>();
		String prefix = "p." + profile + ".";

		// Was wieder auf dem Standard steht, muss ebenfalls in die Datei, sonst gilt dort der alte Wert.
		if (!now.keySet().containsAll(SAVED.keySet())) {
			Map<String, Object> all = collect(true);
			SAVED.keySet().stream().filter(key -> !now.containsKey(key) && all.containsKey(key)).forEach(key -> write.put(prefix + key, all.get(key)));
		}

		now.forEach((key, value) -> {
			if (!value.equals(SAVED.get(key))) {
				write.put(prefix + key, value);
			}
		});
		SAVED.clear();
		SAVED.putAll(now);
		write.put("background", background);
		write.put("shadow", shadow);
		write.put("notifications", notifications);
		write.put("animations", animations);
		write.put("pause", pauseButton);
		later(() -> FILE.put(write));
	}

	/** Beim Beenden: sofort und vollständig. */
	static void finish() {
		save();
		WORKER.shutdown();

		try {
			WORKER.awaitTermination(3L, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** Übernimmt Änderungen aus einer anderen Instanz oder von einem anderen PC. */
	static void refresh() {
		if (!dirty && WORKER.getActiveCount() == 0 && WORKER.getQueue().isEmpty() && FILE.refresh()) {
			load();
		}
	}

	static void favorite(Module module) {
		if (!FAVORITES.remove(module.id)) {
			FAVORITES.add(module.id);
		}

		write("favorites", String.join("\n", FAVORITES));
	}

	static String read(String key, String fallback) {
		return FILE.text(key, fallback);
	}

	static void write(String key, String value) {
		later(() -> FILE.put(Map.of(key, value)));
	}

	// ---------------------------------------------------------------- Profile

	static boolean validName(String name) {
		return name.matches("[\\p{L}\\p{N} _-]{1,20}") && !name.isBlank();
	}

	static boolean select(String name) {
		String found = PROFILES.stream().filter(name::equalsIgnoreCase).findFirst().orElse(null);

		if (found == null) {
			return false;
		}

		if (!found.equals(profile)) {
			dirty = true;
			save();
			profile = found;
			write("profile", found);
			// Erst wenn alles gespeichert ist, gilt der Stand der Datei auch für das neue Profil.
			loadProfile();
		}

		return true;
	}

	/** Neues Profil als Kopie des jetzigen. */
	static boolean create(String name) {
		if (!validName(name) || PROFILES.size() >= MAX_PROFILES || PROFILES.stream().anyMatch(name::equalsIgnoreCase)) {
			return false;
		}

		dirty = true;
		save();
		PROFILES.add(name);
		profile = name;
		Map<String, Object> write = new HashMap<>();
		// Vollständig, denn unter diesem Namen könnte es früher schon ein Profil gegeben haben.
		collect(true).forEach((key, value) -> write.put("p." + name + "." + key, value));
		write.put("profiles", String.join("\n", PROFILES));
		write.put("profile", name);
		later(() -> FILE.put(write));
		return true;
	}

	static boolean delete(String name) {
		if (PROFILES.size() < 2 || !PROFILES.contains(name)) {
			return false;
		}

		if (name.equals(profile)) {
			select(PROFILES.get(PROFILES.get(0).equals(name) ? 1 : 0));
		}

		PROFILES.remove(name);
		write("profiles", String.join("\n", PROFILES));
		return true;
	}

	static void reset() {
		apply(new Values(Map.of()), "");
		touch();
	}

	/** Das Profil als Text zum Weitergeben. */
	static String export() {
		StringBuilder text = new StringBuilder();
		collect(false).forEach((key, value) -> text.append(key).append('\t').append(String.valueOf(value).replace('\n', ' ')).append('\n'));
		return CODE + Base64.getEncoder().encodeToString(text.toString().getBytes(StandardCharsets.UTF_8));
	}

	/** Übernimmt ein weitergegebenes Profil in das jetzige. */
	static boolean restore(String code) {
		String trimmed = code == null ? "" : code.strip();

		if (!trimmed.startsWith(CODE) || trimmed.length() > 100_000) {
			return false;
		}

		Map<String, String> values = new HashMap<>();

		try {
			String text = new String(Base64.getDecoder().decode(trimmed.substring(CODE.length())), StandardCharsets.UTF_8);

			for (String line : text.split("\n")) {
				int tab = line.indexOf('\t');

				if (tab > 0) {
					values.put(line.substring(0, tab), line.substring(tab + 1));
				}
			}
		} catch (IllegalArgumentException e) {
			return false;
		}

		apply(new Values(values), "");
		touch();
		return true;
	}

	private record Values(Map<String, String> values) implements Reader {
		@Override
		public boolean flag(String key, boolean fallback) {
			String value = this.values.get(key);
			return value == null ? fallback : Boolean.parseBoolean(value);
		}

		@Override
		public int number(String key, int fallback) {
			try {
				return Integer.parseInt(this.values.getOrDefault(key, ""));
			} catch (NumberFormatException e) {
				return fallback;
			}
		}

		@Override
		public String text(String key, String fallback) {
			return this.values.getOrDefault(key, fallback);
		}
	}
}
