package eu.codeflash.naviraclient;

import java.util.List;

/** Anzeigen rund um Welt, Server und Spielfigur. */
final class StatusModules {
	private StatusModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new WorldTime());
		modules.add(new Session());
		modules.add(new Biome());
		modules.add(new Server());
		modules.add(new Players());
		modules.add(new Light());
		modules.add(new Rotation());
		modules.add(new Chunk());
		modules.add(new Hunger());
		modules.add(new Experience());
		modules.add(new Totems());
		modules.add(new Backpack());
	}

	static String two(long value) {
		return value < 10 ? "0" + value : String.valueOf(value);
	}

	private static final class WorldTime extends HudModule.Value {
		WorldTime() {
			super("worldtime", Category.HUD, Icon.MOON, false, 0, 2, 6, -70, "", false, T.of("Tag und Zeit", "World Time"), T.of("Tag und Uhrzeit in der Welt", "Day and time in the world"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			long time = Client.game().dayTime();
			// 6 Uhr ist bei Minecraft der Tick 0.
			long hour = (time / 1000 + 6) % 24;
			return two(hour) + ":" + two(time % 1000 * 60 / 1000);
		}

		@Override
		String unit() {
			return T.t("Tag ", "Day ") + (Client.game().dayTime() / 24000 + 1);
		}

		@Override
		int symbolTint() {
			long time = Client.game().dayTime() % 24000;
			return time > 13000 && time < 23000 ? accent() : Ui.YELLOW;
		}
	}

	private static final class Session extends HudModule.Value {
		private final long start = System.nanoTime();

		Session() {
			super("session", Category.HUD, Icon.CLOCK, false, 0, 2, 6, -86, "", false, T.of("Spielzeit", "Session Time"), T.of("Wie lange du schon spielst", "How long you have been playing"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			long minutes = (System.nanoTime() - this.start) / 60_000_000_000L;
			return minutes / 60 + ":" + two(minutes % 60);
		}

		@Override
		String unit() {
			return T.t("Std.", "h");
		}
	}

	private static final class Biome extends HudModule.Value {
		Biome() {
			super("biome", Category.HUD, Icon.LEAF, false, 0, 2, 6, -6, "", false, T.of("Biom", "Biome"), T.of("Name des Bioms, in dem du stehst", "Name of the biome you are in"));
		}

		@Override
		int every() {
			return 10;
		}

		@Override
		String value() {
			return Client.game().biome();
		}
	}

	private static final class Server extends HudModule.Value {
		Server() {
			super("server", Category.HUD, Icon.GLOBE, false, 0, 0, 110, 6, "", false, T.of("Server", "Server Address"), T.of("Adresse des Servers, auf dem du spielst", "Address of the server you play on"));
		}

		@Override
		int every() {
			return 40;
		}

		@Override
		String value() {
			String address = Client.game().serverAddress();
			return address.isEmpty() ? null : address;
		}

		@Override
		String example() {
			return "play.server.net";
		}
	}

	private static final class Players extends HudModule.Value {
		Players() {
			super("players", Category.HUD, Icon.USERS, false, 0, 0, 110, 22, "", false, T.of("Spieler online", "Player Count"), T.of("Wie viele Spieler auf dem Server sind", "How many players are on the server"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			int count = Client.game().players();
			return count < 0 ? null : String.valueOf(count);
		}

		@Override
		String unit() {
			return "online";
		}

		@Override
		String example() {
			return "42";
		}
	}

	private static final class Light extends HudModule.Value {
		Light() {
			super("light", Category.HUD, Icon.BULB, false, 0, 2, 6, -22, "", false, T.of("Lichtlevel", "Light Level"), T.of("Rot heißt: Hier können Monster entstehen", "Red means monsters can spawn here"));
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		String value() {
			return String.valueOf(Client.game().light());
		}

		@Override
		String unit() {
			return T.t("Licht", "light");
		}

		@Override
		int tint() {
			return Client.game().light() == 0 ? Ui.DANGER : Ui.INK;
		}

		@Override
		int symbolTint() {
			return Client.game().light() == 0 ? Ui.DANGER : Ui.YELLOW;
		}
	}

	private static final class Rotation extends HudModule.Value {
		Rotation() {
			super("rotation", Category.HUD, Icon.ROTATE, false, 0, 2, 6, -38, "", false, T.of("Blickwinkel", "Rotation"), T.of("Drehung und Neigung in Grad", "Yaw and pitch in degrees"));
		}

		@Override
		String value() {
			float yaw = ((Client.game().yaw() + 180F) % 360F + 360F) % 360F - 180F;
			return HudModules.decimal(yaw, 1) + " / " + HudModules.decimal(Client.game().pitch(), 1);
		}

		@Override
		String unit() {
			return "°";
		}
	}

	private static final class Chunk extends HudModule.Value {
		Chunk() {
			super("chunk", Category.HUD, Icon.GRID, false, 0, 2, 6, -54, "", false, T.of("Chunk", "Chunk Position"), T.of("Chunk und deine Stelle darin", "Chunk and your place in it"));
		}

		@Override
		int every() {
			return 4;
		}

		@Override
		String value() {
			return Math.floorDiv((int) Math.floor(Client.game().x()), 16) + " / " + Math.floorDiv((int) Math.floor(Client.game().z()), 16);
		}

		@Override
		String unit() {
			return T.t("bei ", "at ") + Math.floorMod((int) Math.floor(Client.game().x()), 16) + " " + Math.floorMod((int) Math.floor(Client.game().z()), 16);
		}
	}

	private static final class Hunger extends HudModule.Value {
		Hunger() {
			super("hunger", Category.HUD, Icon.APPLE, false, 0, 0, 110, 38, "", false, T.of("Hunger und Sättigung", "Hunger and Saturation"), T.of("Auch die Sättigung, die Minecraft versteckt", "Including the saturation Minecraft hides"));
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		String value() {
			return String.valueOf(Client.game().food());
		}

		@Override
		String unit() {
			return "+" + HudModules.decimal(Client.game().saturation(), 1);
		}

		@Override
		int tint() {
			return Client.game().food() <= 6 ? Ui.DANGER : Ui.INK;
		}

		@Override
		float progress() {
			return Client.game().saturation() / 20F;
		}
	}

	private static final class Experience extends HudModule.Value {
		Experience() {
			super("experience", Category.HUD, Icon.STAR, false, 0, 0, 110, 54, "", false, T.of("Erfahrung", "Experience"), T.of("Level und Weg bis zum nächsten", "Level and progress to the next"));
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		String value() {
			return String.valueOf(Client.game().level());
		}

		@Override
		String unit() {
			return "Level  " + Math.round(Client.game().experience() * 100F) + " %";
		}

		@Override
		int symbolTint() {
			return Ui.GREEN;
		}

		@Override
		float progress() {
			return Client.game().experience();
		}
	}

	private static final class Totems extends HudModule {
		private static final String ID = "minecraft:totem_of_undying";
		private final Setting.Toggle always = toggle("always", "Auch bei 0 zeigen", "Show at 0", true);
		private Label text;

		Totems() {
			super("totems", Category.HUD, Icon.TOTEM, false, 1, 2, 112, -26, T.of("Totem-Zähler", "Totem Counter"), T.of("Totems der Unsterblichkeit im Inventar", "Totems of undying in your inventory"));
			this.height = 20;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			int before = this.text == null ? 0 : Integer.parseInt(this.text.plain);
			int count = Client.game().countItem(ID);
			this.visible = this.always.on || count > 0;
			this.text = Label.update(this.text, String.valueOf(count), Type.NORMAL);
			this.width = 26 + this.text.width;

			if (count < before) {
				bump();
			}
		}

		@Override
		void sample() {
			refresh();
			this.visible = true;
		}

		@Override
		void paint(Gfx gfx) {
			gfx.item(ID, 3, 2);
			write(gfx, this.text, 21F, 10F, this.text != null && this.text.plain.equals("0") ? Ui.DANGER : Ui.INK);
		}
	}

	private static final class Backpack extends HudModule {
		private static final int SLOTS = 27;
		private final Setting.Toggle empty = toggle("empty", "Auch leer zeigen", "Show when empty", true);
		private final int[] filled = new int[SLOTS];
		private int count;

		Backpack() {
			super("inventory", Category.HUD, Icon.BOX, false, 2, 2, -110, -6, T.of("Inventar", "Inventory HUD"), T.of("Deine drei Reihen im Blick, ohne es zu öffnen", "See your three rows without opening them"));
			this.width = 9 * 18 + 6;
			this.height = 3 * 18 + 6;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			this.count = 0;

			for (int i = 0; i < SLOTS; i++) {
				if (Client.game().hasItem(Game.INVENTORY + 9 + i)) {
					this.filled[this.count++] = i;
				}
			}

			this.visible = this.empty.on || this.count > 0;
		}

		@Override
		void sample() {
			refresh();
			this.visible = true;
		}

		@Override
		void paint(Gfx gfx) {
			int line = look().track();

			// Feine Linien statt 27 einzelner Felder, das sind nur zehn Zeichenbefehle.
			for (int i = 1; i < 9; i++) {
				Ui.fill(gfx, 3 + i * 18, 5, 1, this.height - 10, Ui.alpha(line, 0.5F));
			}

			for (int i = 1; i < 3; i++) {
				Ui.fill(gfx, 5, 3 + i * 18, this.width - 10, 1, Ui.alpha(line, 0.5F));
			}

			for (int i = 0; i < this.count; i++) {
				gfx.item(Game.INVENTORY + 9 + this.filled[i], 4 + this.filled[i] % 9 * 18, 4 + this.filled[i] / 9 * 18, true);
			}
		}
	}
}
