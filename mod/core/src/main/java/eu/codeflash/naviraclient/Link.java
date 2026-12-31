package eu.codeflash.naviraclient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * Verbindung zu NaviraCORE. Ist die Core-Mod da, klinkt sich der Client dort ein: Abgleich mit Launcher und anderen PCs,
 * Navira-Spieler erkennen. Fehlt sie, läuft er allein und benutzt dieselben Dateien, sodass beim Wechsel nichts verloren geht.
 */
public final class Link {
	/** Gespeicherte Werte einer Datei im gemeinsamen Ordner. */
	interface Store extends Config.Reader {
		/** {@code true}: Jemand anders hat etwas geändert. */
		boolean refresh();

		void put(Map<String, ?> values);
	}

	/** Wer gerade mit Navira spielt. */
	interface Players {
		boolean contains(UUID player);

		void watch(boolean show);

		void stop();
	}

	private static final Players NOBODY = new Players() {
		@Override
		public boolean contains(UUID player) {
			return false;
		}

		@Override
		public void watch(boolean show) {
		}

		@Override
		public void stop() {
		}
	};

	static final boolean CORE = exists("eu.codeflash.naviracore.NaviraCore");
	/** Erst NaviraCORE 1.1.0 kennt andere Spieler. */
	static final boolean KNOWS_PLAYERS = CORE && exists("eu.codeflash.naviracore.sync.Players");
	private static final Players PLAYERS = KNOWS_PLAYERS ? CorePlayers.create() : NOBODY;

	private Link() {
	}

	private static boolean exists(String name) {
		return Link.class.getClassLoader().getResource(name.replace('.', '/') + ".class") != null;
	}

	static Store settings() {
		return CORE ? CoreStore.settings() : new FileStore("mods/naviraclient.json");
	}

	static Store design() {
		return CORE ? CoreStore.design() : new FileStore("design.json");
	}

	static Players players() {
		return PLAYERS;
	}

	/** Spielt dieser Spieler gerade mit Navira? */
	public static boolean usesNavira(UUID player) {
		return PLAYERS.contains(player);
	}

	/** Ohne NaviraCORE: dieselbe Datei in derselben Form wie dort (SharedFolder, SettingsFile). */
	private static final class FileStore implements Store {
		private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

		private final Path file;
		private JsonObject known = new JsonObject();
		private long seen;

		FileStore(String name) {
			String custom = System.getenv("NAVIRA_SHARED_DIR");
			this.file = (custom == null || custom.isBlank() ? Path.of(System.getProperty("user.home"), ".navira") : Path.of(custom)).resolve(name);
			refresh();
		}

		private JsonObject read() {
			if (Files.isRegularFile(this.file)) {
				try (java.io.Reader reader = Files.newBufferedReader(this.file)) {
					JsonObject values = GSON.fromJson(reader, JsonObject.class);
					return values == null ? new JsonObject() : values;
				} catch (IOException | RuntimeException e) {
					System.err.println("[Navira Client] " + this.file + " nicht lesbar: " + e);
				}
			}

			return new JsonObject();
		}

		@Override
		public synchronized boolean refresh() {
			long now;

			try {
				now = Files.getLastModifiedTime(this.file).toMillis();
			} catch (IOException e) {
				now = 0L;
			}

			if (now == this.seen) {
				return false;
			}

			this.seen = now;
			JsonObject next = read();

			if (next.equals(this.known)) {
				return false;
			}

			this.known = next;
			return true;
		}

		private synchronized JsonPrimitive value(String key) {
			JsonElement value = this.known.get(key);
			return value instanceof JsonPrimitive primitive ? primitive : null;
		}

		@Override
		public boolean flag(String key, boolean fallback) {
			JsonPrimitive value = value(key);
			return value != null && value.isBoolean() ? value.getAsBoolean() : fallback;
		}

		@Override
		public int number(String key, int fallback) {
			JsonPrimitive value = value(key);
			return value != null && value.isNumber() ? value.getAsInt() : fallback;
		}

		@Override
		public String text(String key, String fallback) {
			JsonPrimitive value = value(key);
			return value != null && value.isString() ? value.getAsString() : fallback;
		}

		@Override
		public synchronized void put(Map<String, ?> values) {
			// Frisch lesen: Was eine andere Instanz inzwischen geschrieben hat, bleibt.
			JsonObject all = read();
			boolean changed = false;

			for (Map.Entry<String, ?> entry : values.entrySet()) {
				Object value = entry.getValue();
				JsonPrimitive next = value instanceof Boolean flag ? new JsonPrimitive(flag) : value instanceof Number number ? new JsonPrimitive(number) : new JsonPrimitive(String.valueOf(value));

				if (!next.equals(this.known.get(entry.getKey()))) {
					all.add(entry.getKey(), next);
					this.known.add(entry.getKey(), next);
					changed = true;
				}
			}

			if (!changed) {
				return;
			}

			try {
				Files.createDirectories(this.file.getParent());
				Path temp = Files.createTempFile(this.file.getParent(), "navira", ".tmp");

				try {
					Files.writeString(temp, GSON.toJson(all));
					replace(temp);
				} finally {
					Files.deleteIfExists(temp);
				}
			} catch (IOException e) {
				System.err.println("[Navira Client] " + this.file + " nicht gespeichert: " + e);
			}
		}

		/** Unter Windows scheitert das Ersetzen, solange jemand die Datei liest. Das dauert nur einen Moment. */
		private void replace(Path temp) throws IOException {
			for (int attempt = 0;; attempt++) {
				try {
					Files.move(temp, this.file, StandardCopyOption.REPLACE_EXISTING);
					return;
				} catch (IOException e) {
					if (attempt == 5) {
						throw e;
					}

					try {
						Thread.sleep(20L);
					} catch (InterruptedException interrupted) {
						Thread.currentThread().interrupt();
						throw e;
					}
				}
			}
		}
	}
}
