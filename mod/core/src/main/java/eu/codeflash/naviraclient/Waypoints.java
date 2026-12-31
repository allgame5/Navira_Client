package eu.codeflash.naviraclient;

import java.util.ArrayList;
import java.util.List;

/** Gespeicherte Orte, getrennt nach Server und Welt. */
final class Waypoints {
	static final int MAX = 64;
	private static final int[] COLORS = { 0xFF5B93FF, 0xFFFF9F43, 0xFF58D39B, 0xFFB07CFF, 0xFFFFD93D, 0xFF3DD6E8, 0xFFFF7AC6 };

	static final class Waypoint {
		String name;
		int x, y, z, argb;
		String dimension;
		boolean shown = true;
	}

	static final List<Waypoint> ALL = new ArrayList<>();
	private static String place = "";

	private Waypoints() {
	}

	/** Lädt die Orte der Welt, die gerade betreten wurde. */
	static void enter() {
		ALL.clear();
		Game game = Client.game();
		// Welten liegen nur auf diesem PC, Server gibt es überall. „local.“ gleicht NaviraCORE nicht ab.
		place = game.serverAddress().isEmpty() ? "local.w." + game.worldName() : "w." + game.serverAddress().toLowerCase(java.util.Locale.ROOT);

		for (String line : Config.read(place, "").split("\n")) {
			String[] parts = line.split("\t");

			if (parts.length != 7) {
				continue;
			}

			try {
				Waypoint point = new Waypoint();
				point.name = parts[0];
				point.x = Integer.parseInt(parts[1]);
				point.y = Integer.parseInt(parts[2]);
				point.z = Integer.parseInt(parts[3]);
				point.dimension = parts[4];
				point.argb = 0xFF000000 | Integer.parseInt(parts[5], 16);
				point.shown = parts[6].equals("1");
				ALL.add(point);
			} catch (NumberFormatException e) {
				// Eine kaputte Zeile soll die anderen Orte nicht verstecken.
			}
		}
	}

	static void save() {
		StringBuilder text = new StringBuilder();

		for (Waypoint point : ALL) {
			text.append(point.name).append('\t').append(point.x).append('\t').append(point.y).append('\t').append(point.z).append('\t').append(point.dimension)
					.append('\t').append(String.format("%06X", point.argb & 0xFFFFFF)).append('\t').append(point.shown ? '1' : '0').append('\n');
		}

		Config.write(place, text.toString());
	}

	/** Merkt sich, wo der Spieler gerade steht. {@code null}: Es sind schon zu viele Orte. */
	static Waypoint add(String name, int argb) {
		if (ALL.size() >= MAX) {
			return null;
		}

		Game game = Client.game();
		Waypoint point = new Waypoint();
		String clean = name.replaceAll("[\\t\\n]", " ").strip();
		point.name = clean.isEmpty() ? T.t("Ort ", "Place ") + (ALL.size() + 1) : clean.substring(0, Math.min(24, clean.length()));
		point.x = (int) Math.floor(game.x());
		point.y = (int) Math.floor(game.y());
		point.z = (int) Math.floor(game.z());
		point.dimension = game.dimension();
		point.argb = argb != 0 ? argb : COLORS[ALL.size() % COLORS.length];
		ALL.add(point);
		save();
		return point;
	}

	static void nextColor(Waypoint point) {
		int index = 0;

		for (int i = 0; i < COLORS.length; i++) {
			if (COLORS[i] == point.argb) {
				index = i + 1;
			}
		}

		point.argb = COLORS[index % COLORS.length];
		save();
	}
}
