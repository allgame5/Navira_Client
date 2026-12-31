package eu.codeflash.naviraclient;

import java.time.LocalTime;
import java.util.List;

/** Anzeigen rund um das eigene Spiel. */
final class HudModules {
	static final Cps CPS = new Cps();

	private HudModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new Fps());
		modules.add(CPS);
		modules.add(new Keystrokes());
		modules.add(new Armor());
		modules.add(new Potions());
		modules.add(new Coordinates());
		modules.add(new Ping());
		modules.add(new Speed());
		modules.add(new Clock());
		modules.add(new Direction());
		modules.add(new Memory());
		modules.add(new Durability());
	}

	/** Zahl mit einer oder zwei Nachkommastellen, ohne den Umweg über String.format. */
	static String decimal(double value, int digits) {
		long factor = digits == 2 ? 100 : 10;
		long rounded = Math.round(Math.abs(value) * factor);
		String rest = String.valueOf(rounded % factor);
		return (value < 0 && rounded > 0 ? "-" : "") + rounded / factor + T.t(",", ".") + (digits == 2 && rest.length() < 2 ? "0" : "") + rest;
	}

	private static final class Fps extends HudModule.Value {
		Fps() {
			super("fps", Category.HUD, Icon.GAUGE, true, 0, 0, 6, 6, "FPS", true, T.of("FPS-Anzeige", "FPS Counter"), T.of("Bilder pro Sekunde", "Frames per second"));
		}

		@Override
		int every() {
			return 10;
		}

		@Override
		String value() {
			return String.valueOf(Client.game().fps());
		}

		@Override
		float number() {
			return Client.game().fps();
		}

		@Override
		String example() {
			return "240";
		}
	}

	static final class Cps extends HudModule {
		private static final int SIZE = 64;
		private final long[][] clicks = new long[2][SIZE];
		private final int[] next = new int[2];
		private final Setting.Choice shows = choice("show", "Tasten", "Buttons", "both", "Beide", "Both", "left", "Links", "Left", "right", "Rechts", "Right");
		private final Setting.Toggle symbol = toggle("symbol", "Symbol", "Icon", true);
		private Label text, unit;

		Cps() {
			super("cps", Category.HUD, Icon.MOUSE, true, 0, 0, 6, 22, T.of("CPS-Anzeige", "CPS Counter"), T.of("Klicks pro Sekunde, links und rechts", "Clicks per second, left and right"));
		}

		@Override
		boolean pressed(String key) {
			int button = key.equals("key.mouse.left") ? 0 : key.equals("key.mouse.right") ? 1 : -1;

			if (button >= 0) {
				this.clicks[button][this.next[button]++ % SIZE] = System.nanoTime();
			}

			return super.pressed(key);
		}

		int count(int button) {
			long now = System.nanoTime();
			int count = 0;

			for (long click : this.clicks[button]) {
				if (click != 0L && now - click < 1_000_000_000L) {
					count++;
				}
			}

			return count;
		}

		@Override
		void refresh() {
			String value = this.shows.is("left") ? String.valueOf(count(0)) : this.shows.is("right") ? String.valueOf(count(1)) : count(0) + " | " + count(1);
			this.text = Label.update(this.text, value, Type.NORMAL);
			this.unit = Label.update(this.unit, "CPS", Type.SMALL);
			this.width = 2 * PAD + (this.symbol.on ? 11 : 0) + this.text.width + 3 + this.unit.width;
		}

		@Override
		void paint(Gfx gfx) {
			if (this.text == null) {
				return;
			}

			int x = PAD;

			if (this.symbol.on) {
				icon(gfx, this.icon, x - 1, 3, 8, accent());
				x += 11;
			}

			write(gfx, this.text, x, ROW / 2F, Ui.INK);
			write(gfx, this.unit, x + this.text.width + 3, ROW / 2F + 0.5F, Ui.MUTED);
		}
	}

	private static final class Keystrokes extends HudModule {
		private static final int KEY = 19;
		private static final int GAP = 2;
		private static final float SECONDS = 0.08F;
		private final Setting.Toggle mouse = toggle("mouse", "Maustasten", "Mouse buttons", true);
		private final Setting.Toggle cps = toggle("cps", "CPS auf den Maustasten", "CPS on mouse buttons", false);
		private final Setting.Toggle space = toggle("space", "Leertaste", "Space bar", true);
		private final Setting.Toggle sneak = toggle("sneak", "Shift", "Shift", true);
		private final float[] glow = new float[8];
		private Label left, right;

		Keystrokes() {
			super("keystrokes", Category.HUD, Icon.KEYBOARD, true, 0, 0, 6, 78, T.of("Tastenanzeige", "Keystrokes"), T.of("WASD, Shift, Leertaste und Maustasten", "WASD, shift, space and mouse buttons"));
		}

		@Override
		void refresh() {
			this.width = 3 * KEY + 2 * GAP;
			this.height = 2 * KEY + GAP + (this.mouse.on ? KEY + GAP : 0) + (this.space.on ? 12 + GAP : 0) + (this.sneak.on ? 12 + GAP : 0);
			this.left = Label.update(this.left, this.cps.on ? HudModules.CPS.count(0) + " CPS" : "LMB", this.cps.on ? Type.TINY : Type.SMALL);
			this.right = Label.update(this.right, this.cps.on ? HudModules.CPS.count(1) + " CPS" : "RMB", this.cps.on ? Type.TINY : Type.SMALL);
		}

		@Override
		void paint(Gfx gfx) {
			float step = Config.animations ? Math.min(1F, delta / SECONDS) : 1F;

			for (int i = 0; i < this.glow.length; i++) {
				this.glow[i] = Ease.clamp(this.glow[i] + (Client.game().held(i) ? step : -step));
			}

			button(gfx, Game.FORWARD, KEY + GAP, 0, KEY, KEY, Label.of("W", Type.NORMAL));
			int y = KEY + GAP;
			button(gfx, Game.LEFT, 0, y, KEY, KEY, Label.of("A", Type.NORMAL));
			button(gfx, Game.BACK, KEY + GAP, y, KEY, KEY, Label.of("S", Type.NORMAL));
			button(gfx, Game.RIGHT, 2 * (KEY + GAP), y, KEY, KEY, Label.of("D", Type.NORMAL));
			y += KEY + GAP;

			if (this.mouse.on && this.left != null) {
				int half = (this.width - GAP) / 2;
				button(gfx, Game.ATTACK, 0, y, half, KEY, this.left);
				button(gfx, Game.USE, this.width - half, y, half, KEY, this.right);
				y += KEY + GAP;
			}

			if (this.space.on) {
				button(gfx, Game.JUMP, 0, y, this.width, 12, null);
				y += 12 + GAP;
			}

			if (this.sneak.on) {
				button(gfx, Game.SNEAK, 0, y, this.width, 12, Label.of("Shift", Type.SMALL));
			}
		}

		private void button(Gfx gfx, int action, int x, int y, int width, int height, Label label) {
			float glow = Ease.smooth(this.glow[action]);
			// Gedrückte Tasten geben ein wenig nach.
			float zoom = 1F - 0.07F * glow;
			gfx.push(x + width * (1F - zoom) / 2F, y + height * (1F - zoom) / 2F, zoom);
			box(gfx, 0, 0, width, height);

			if (glow > 0F) {
				pressed(gfx, 0, 0, width, height, glow);
			}

			if (label != null) {
				float left = (width - label.width) / 2F;

				if (glow < 1F) {
					write(gfx, label, left, height / 2F, Ui.INK);
				}

				if (glow > 0F) {
					label.left(gfx, left, height / 2F, Ui.alpha(look() == Look.GRADIENT || look() == Look.MINIMAL ? 0xFF10141E : Ui.WHITE, glow), false);
				}
			} else {
				Ui.fill(gfx, width / 2 - 9, height / 2, 18, 1, glow > 0.5F ? Ui.WHITE : ink(Ui.INK));
			}

			gfx.pop();
		}

		@Override
		boolean boxed() {
			return false;
		}
	}

	/** Gegenstände des Spielers untereinander oder nebeneinander, mit Haltbarkeit. */
	private abstract static class Gear extends HudModule {
		private final int[] slots;
		private final Label[] texts;
		private final int[] colors;
		private final boolean[] there;
		final Setting.Choice layout;
		final Setting.Choice number;

		Gear(String id, Icon icon, boolean initial, int offsetY, int[] slots, T name, T info) {
			super(id, Category.HUD, icon, initial, 2, 2, -6, offsetY, name, info);
			this.slots = slots;
			this.texts = new Label[slots.length];
			this.colors = new int[slots.length];
			this.there = new boolean[slots.length];
			this.layout = choice("layout", "Anordnung", "Layout", "column", "Untereinander", "Vertical", "row", "Nebeneinander", "Horizontal");
			this.number = choice("number", "Haltbarkeit", "Durability", "left", "Zahl", "Number", "percent", "Prozent", "Percent", "none", "Nur Balken", "Bar only");
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			fill(false);
		}

		@Override
		void sample() {
			fill(false);

			if (!this.visible) {
				fill(true);
			}
		}

		private void fill(boolean example) {
			Game game = Client.game();
			int count = 0;
			int widest = 0;

			for (int i = 0; i < this.slots.length; i++) {
				this.there[i] = example || game.hasItem(this.slots[i]) && (!onlyDamageable() || game.itemMaxDamage(this.slots[i]) > 0);

				if (!this.there[i]) {
					continue;
				}

				count++;
				int max = example ? 100 : game.itemMaxDamage(this.slots[i]);
				int left = example ? 100 : max - game.itemDamage(this.slots[i]);
				String text = max <= 0 || this.number.is("none") ? "" : this.number.is("percent") ? left * 100 / max + " %" : String.valueOf(left);
				this.texts[i] = Label.update(this.texts[i], text, Type.SMALL);
				this.colors[i] = max <= 0 ? Ui.INK : Ui.health((float) left / max);
				widest = Math.max(widest, this.texts[i].width);
			}

			this.visible = count > 0;

			if (count == 0) {
				return;
			}

			if (this.layout.is("row")) {
				this.width = count * 18 + 6;
				this.height = widest > 0 ? 30 : 22;
			} else {
				this.width = 24 + (widest > 0 ? widest + 5 : 0);
				this.height = count * 18 + 4;
			}
		}

		abstract boolean onlyDamageable();

		@Override
		void paint(Gfx gfx) {
			int place = 0;

			for (int i = 0; i < this.slots.length; i++) {
				if (!this.there[i]) {
					continue;
				}

				if (this.layout.is("row")) {
					gfx.item(this.slots[i], 4 + place * 18, 3, true);

					if (this.texts[i] != null) {
						float zoom = Math.min(1F, 16F / Math.max(1, this.texts[i].width));
						gfx.push(4 + place * 18 + 8F - this.texts[i].width * zoom / 2F, 20F, zoom);
						write(gfx, this.texts[i], 0F, 3.5F / zoom, this.colors[i]);
						gfx.pop();
					}
				} else {
					gfx.item(this.slots[i], 4, 3 + place * 18, true);
					write(gfx, this.texts[i], 24, 11F + place * 18, this.colors[i]);
				}

				place++;
			}
		}
	}

	private static final class Armor extends Gear {
		Armor() {
			super("armor", Icon.SHIELD, true, -6, new int[] { Game.HEAD, Game.CHEST, Game.LEGS, Game.FEET }, T.of("Rüstung", "Armor HUD"), T.of("Getragene Rüstung mit Haltbarkeit", "Worn armor with durability"));
		}

		@Override
		boolean onlyDamageable() {
			return false;
		}
	}

	private static final class Durability extends Gear {
		Durability() {
			super("durability", Icon.HAMMER, false, -88, new int[] { Game.MAIN_HAND, Game.OFF_HAND }, T.of("Haltbarkeit", "Durability HUD"), T.of("Haltbarkeit der Gegenstände in der Hand", "Durability of held items"));
		}

		@Override
		boolean onlyDamageable() {
			return true;
		}
	}

	private static final class Potions extends HudModule {
		private static final int MAX = 10;
		private static final int LINE = 18;
		private final Setting.Toggle icons = toggle("icons", "Symbole", "Icons", true);
		private final Setting.Toggle only = toggle("only", "Symbole von Minecraft ausblenden", "Hide Minecraft icons", true);
		private final Game.Effect[] effects = new Game.Effect[MAX];
		private final Label[] names = new Label[MAX];
		private final Label[] times = new Label[MAX];
		private final String[] paths = new String[MAX];
		/** Längste gesehene Dauer je Effekt, damit der Balken weiß, wo voll ist. */
		private final java.util.Map<String, Integer> longest = new java.util.HashMap<>();
		private final float[] parts = new float[MAX];
		private int count;

		Potions() {
			super("potions", Category.HUD, Icon.FLASK, true, 2, 1, -6, -16, T.of("Trankeffekte", "Potion HUD"), T.of("Aktive Effekte mit Restzeit", "Active effects with time left"));

			for (int i = 0; i < MAX; i++) {
				this.effects[i] = new Game.Effect();
			}
		}

		@Override
		void changed() {
			super.changed();
			Hooks.hideEffects = on() && this.only.on;
		}

		@Override
		void disabled() {
			Hooks.hideEffects = false;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			int found = Client.game().effects(this.effects);
			this.visible = found > 0;

			if (found > 0) {
				this.count = found;
				layout();
			} else {
				this.longest.clear();
			}
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				this.count = 2;
				this.longest.put("minecraft:speed", 1800);
				this.longest.put("minecraft:strength", 1800);
				example(0, "minecraft:speed", T.t("Schnelligkeit", "Speed"), 2, 1640, 0xFF33EBFF);
				example(1, "minecraft:strength", T.t("Stärke", "Strength"), 1, 820, 0xFFFFC700);
				layout();
			}
		}

		private void example(int index, String id, String name, int level, int ticks, int color) {
			Game.Effect effect = this.effects[index];
			effect.id = id;
			effect.name = name;
			effect.level = level;
			effect.ticks = ticks;
			effect.color = color;
		}

		private void layout() {
			int widest = 0;

			for (int i = 0; i < this.count; i++) {
				Game.Effect effect = this.effects[i];
				this.names[i] = Label.update(this.names[i], effect.level > 1 ? effect.name + " " + effect.level : effect.name, Type.SMALL);
				this.times[i] = Label.update(this.times[i], time(effect.ticks), Type.SMALL);
				String path = "minecraft:textures/mob_effect/" + effect.id.substring(effect.id.indexOf(':') + 1) + ".png";

				if (!path.equals(this.paths[i])) {
					this.paths[i] = path;
				}

				int most = this.longest.merge(effect.id, effect.ticks, Math::max);
				this.parts[i] = effect.ticks < 0 || most <= 0 ? 1F : (float) effect.ticks / most;
				widest = Math.max(widest, this.names[i].width + this.times[i].width + 8);
			}

			this.width = Math.max(76, widest + (this.icons.on ? 30 : 16));
			this.height = this.count * LINE + 4;
		}

		private static String time(int ticks) {
			if (ticks < 0) {
				return "∞";
			}

			int seconds = ticks / 20;
			return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
		}

		@Override
		void paint(Gfx gfx) {
			int text = this.icons.on ? 23 : 9;

			for (int i = 0; i < this.count; i++) {
				int y = 2 + i * LINE;

				if (this.icons.on && this.effects[i].id.startsWith("minecraft:")) {
					Ui.image(gfx, this.paths[i], 5, y + 2, 14, 14, Ui.WHITE);
				} else {
					Ui.fill(gfx, 5, y + 3, 1, LINE - 6, this.effects[i].color);
				}

				boolean ending = this.effects[i].ticks >= 0 && this.effects[i].ticks < 200;
				write(gfx, this.names[i], text, y + 6.5F, Ui.INK);
				write(gfx, this.times[i], this.width - 6 - this.times[i].width, y + 6.5F, ending ? Ui.DANGER : Ui.MUTED);
				bar(gfx, text, y + 13, this.width - 6 - text, 2, this.parts[i], 0F, ending ? Ui.DANGER : this.effects[i].color);
			}
		}
	}

	private static final class Coordinates extends HudModule {
		private final Setting.Choice layout = choice("layout", "Anordnung", "Layout", "column", "Untereinander", "Vertical", "row", "Nebeneinander", "Horizontal");
		private final Setting.Toggle nether = toggle("nether", "Nether-Koordinaten", "Nether coordinates", false);
		private final Setting.Toggle facing = toggle("facing", "Blickrichtung", "Facing", true);
		private final Setting.Toggle biome = toggle("biome", "Biom", "Biome", false);
		private static final String[] AXES = { "X", "Y", "Z" };
		private final Label[] values = new Label[3];
		private Label other, place, view;

		Coordinates() {
			super("coordinates", Category.HUD, Icon.PIN, true, 0, 0, 6, 38, T.of("Koordinaten", "Coordinates"), T.of("Deine Position als XYZ", "Your position as XYZ"));
		}

		@Override
		void refresh() {
			Game game = Client.game();
			double[] position = { game.x(), game.y(), game.z() };
			boolean row = this.layout.is("row");
			int widest = 0;
			int sum = PAD;

			for (int i = 0; i < 3; i++) {
				this.values[i] = Label.update(this.values[i], String.valueOf((long) Math.floor(position[i])), Type.NORMAL);
				widest = Math.max(widest, this.values[i].width);
				sum += 9 + this.values[i].width + 5;
			}

			this.width = row ? sum : 2 * PAD + 9 + widest;
			this.height = row ? ROW : 36;
			this.view = this.facing.on ? Label.update(this.view, Direction.name(Math.round(Direction.angle(game.yaw()) / 45F) % 8), row ? Type.NORMAL : Type.HEAD) : null;

			if (this.view != null) {
				this.width += this.view.width + (row ? 2 : 12);
			}

			if (this.biome.on) {
				this.place = Label.update(this.place, game.biome(), Type.SMALL);
				this.width = Math.max(this.width, 2 * PAD + this.place.width);
				this.height += 10;
			} else {
				this.place = null;
			}

			if (this.nether.on && !game.dimension().endsWith("the_end")) {
				boolean inNether = game.dimension().endsWith("the_nether");
				double factor = inNether ? 8.0 : 0.125;
				String text = (inNether ? T.t("Oberwelt ", "Overworld ") : "Nether ") + (long) Math.floor(position[0] * factor) + " / " + (long) Math.floor(position[2] * factor);
				this.other = Label.update(this.other, text, Type.SMALL);
				this.width = Math.max(this.width, 2 * PAD + this.other.width);
				this.height += 10;
			} else {
				this.other = null;
			}
		}

		@Override
		void paint(Gfx gfx) {
			boolean row = this.layout.is("row");
			int x = PAD;

			for (int i = 0; i < 3 && this.values[i] != null; i++) {
				float middle = row ? ROW / 2F : 7.5F + i * 10.5F;
				write(gfx, Label.of(AXES[i], Type.NORMAL), x, middle, accent());
				write(gfx, this.values[i], x + 9, middle, Ui.INK);
				x += row ? 9 + this.values[i].width + 5 : 0;
			}

			if (this.view != null) {
				write(gfx, this.view, this.width - PAD - this.view.width, row ? ROW / 2F : 18F, accent());
			}

			float below = this.height - 6.5F;

			if (this.other != null) {
				write(gfx, this.other, PAD, below, Ui.MUTED);
				below -= 10F;
			}

			write(gfx, this.place, PAD, below, Ui.MUTED);
		}
	}

	private static final class Ping extends HudModule.Value {
		Ping() {
			super("ping", Category.HUD, Icon.WIFI, true, 2, 0, -6, 6, "ms", true, T.same("Ping"), T.of("Verzögerung zum Server", "Delay to the server"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			int ping = Client.game().ping();
			return ping < 0 ? null : String.valueOf(ping);
		}

		@Override
		float number() {
			return Math.max(0, Client.game().ping());
		}

		@Override
		String example() {
			return "24";
		}

		/** Das Symbol zeigt auf einen Blick, wie gut die Verbindung ist. */
		@Override
		int symbolTint() {
			int ping = Client.game().ping();
			return ping < 100 ? Ui.GREEN : ping < 200 ? Ui.YELLOW : Ui.DANGER;
		}

		@Override
		int tint() {
			int ping = Client.game().ping();
			return ping < 100 ? Ui.INK : ping < 200 ? Ui.YELLOW : Ui.DANGER;
		}
	}

	private static final class Speed extends HudModule.Value {
		private static final int SPAN = 10;
		private final double[] steps = new double[SPAN];
		private double beforeX, beforeZ;
		private int next;
		private float now;

		Speed() {
			super("speed", Category.HUD, Icon.ZAP, false, 2, 0, -6, 70, "", true, T.of("Geschwindigkeit", "Speed Display"), T.of("Blöcke pro Sekunde", "Blocks per second"));
		}

		@Override
		String unit() {
			return T.t("Blöcke/s", "blocks/s");
		}

		@Override
		void tick() {
			Game game = Client.game();
			double step = Math.hypot(game.x() - this.beforeX, game.z() - this.beforeZ);
			this.beforeX = game.x();
			this.beforeZ = game.z();
			// Teleportieren ist keine Geschwindigkeit.
			this.steps[this.next++ % SPAN] = step > 10.0 ? 0.0 : step;
			super.tick();
		}

		@Override
		String value() {
			double sum = 0.0;

			for (double step : this.steps) {
				sum += step;
			}

			this.now = (float) (sum * 20.0 / SPAN);
			return decimal(this.now, 1);
		}

		@Override
		float number() {
			return this.now;
		}
	}

	private static final class Clock extends HudModule.Value {
		private final Setting.Toggle seconds = toggle("seconds", "Sekunden", "Seconds", false);
		private final Setting.Choice hours = choice("format", "Format", "Format", "24", "24 Stunden", "24 hours", "12", "12 Stunden", "12 hours");

		Clock() {
			super("clock", Category.HUD, Icon.CLOCK, false, 2, 0, -6, 22, "", false, T.of("Uhrzeit", "Clock"), T.of("Die echte Uhrzeit", "The real time"));
		}

		@Override
		int every() {
			return 10;
		}

		@Override
		String unit() {
			return this.hours.is("12") ? LocalTime.now().getHour() < 12 ? "AM" : "PM" : "";
		}

		@Override
		String value() {
			LocalTime now = LocalTime.now();
			int hour = this.hours.is("12") ? (now.getHour() + 11) % 12 + 1 : now.getHour();
			return two(hour) + ":" + two(now.getMinute()) + (this.seconds.on ? ":" + two(now.getSecond()) : "");
		}

		private static String two(int value) {
			return value < 10 ? "0" + value : String.valueOf(value);
		}
	}

	private static final class Direction extends HudModule {
		private static final int SPAN = 75;
		private final Setting.Choice style = choice("style", "Aussehen", "Style", "strip", "Kompassleiste", "Compass strip", "text", "Text", "Text");
		private Label text;

		Direction() {
			super("direction", Category.HUD, Icon.COMPASS, false, 1, 0, 0, 6, T.of("Himmelsrichtung", "Direction HUD"), T.of("Kompass mit deiner Blickrichtung", "Compass with your view direction"));
		}

		private static String name(int eighth) {
			return switch (eighth) {
				case 0 -> "S";
				case 1 -> "SW";
				case 2 -> "W";
				case 3 -> "NW";
				case 4 -> "N";
				case 5 -> T.t("NO", "NE");
				case 6 -> T.t("O", "E");
				default -> T.t("SO", "SE");
			};
		}

		@Override
		void refresh() {
			boolean strip = this.style.is("strip");
			float yaw = angle(Client.game().yaw());
			this.text = Label.update(this.text, strip ? Math.round(yaw + 180F) % 360 + "°" : name(Math.round(yaw / 45F) % 8), strip ? Type.TINY : Type.NORMAL);
			this.width = strip ? 150 : 2 * PAD + this.text.width;
			this.height = strip ? 22 : ROW;
		}

		private static float angle(float yaw) {
			return (yaw % 360F + 360F) % 360F;
		}

		@Override
		void paint(Gfx gfx) {

			if (!this.style.is("strip")) {
				write(gfx, this.text, PAD, ROW / 2F, Ui.INK);
				return;
			}

			float yaw = angle(Client.game().yaw());

			for (int mark = 0; mark < 24; mark++) {
				float away = mark * 15F - yaw;
				away -= Math.round(away / 360F) * 360F;

				if (Math.abs(away) > SPAN - 6) {
					continue;
				}

				float x = this.width / 2F + away * (this.width / 2F - 6F) / SPAN;
				float near = Ease.clamp((SPAN - Math.abs(away)) / 30F);

				if (mark % 3 == 0) {
					Label label = Label.of(name(mark / 3), mark % 6 == 0 ? Type.NORMAL : Type.SMALL);
					write(gfx, label, x - label.width / 2F, 8F, Ui.alpha(mark == 12 ? accent() : mark % 6 == 0 ? Ui.INK : Ui.MUTED, near));
				} else {
					Ui.fill(gfx, Math.round(x), 6, 1, 4, ink(Ui.alpha(Ui.OFF, near)));
				}
			}

			String dimension = Client.game().dimension();

			// Wegpunkte als farbige Punkte in ihrer Richtung.
			for (int i = 0; i < Waypoints.ALL.size(); i++) {
				Waypoints.Waypoint point = Waypoints.ALL.get(i);

				if (point.shown && point.dimension.equals(dimension)) {
					float away = angle((float) Math.toDegrees(Math.atan2(Client.game().x() - point.x - 0.5, point.z + 0.5 - Client.game().z()))) - yaw;
					away -= Math.round(away / 360F) * 360F;

					if (Math.abs(away) <= SPAN - 6) {
						Ui.image(gfx, "textures/gui/dot.png", Math.round(this.width / 2F + away * (this.width / 2F - 6F) / SPAN) - 1, 1, 3, 3, point.argb);
					}
				}
			}

			Ui.fill(gfx, this.width / 2, 13, 1, 2, ink(accent()));

			if (this.text != null) {
				write(gfx, this.text, this.width / 2F - this.text.width / 2F + 0.5F, 18.5F, Ui.MUTED);
			}
		}
	}

	private static final class Memory extends HudModule.Value {
		private final Setting.Choice format = choice("format", "Anzeige", "Display", "size", "Verbrauch", "Usage", "percent", "Prozent", "Percent");

		private float part;

		Memory() {
			super("memory", Category.HUD, Icon.CPU, false, 2, 0, -6, 38, "RAM", true, T.of("Arbeitsspeicher", "Memory HUD"), T.of("RAM-Verbrauch von Minecraft", "RAM used by Minecraft"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			Runtime runtime = Runtime.getRuntime();
			long used = runtime.totalMemory() - runtime.freeMemory();
			this.part = (float) used / runtime.maxMemory();

			if (this.format.is("percent")) {
				return used * 100L / runtime.maxMemory() + " %";
			}

			return decimal(used / 1073741824.0, 1) + " / " + decimal(runtime.maxMemory() / 1073741824.0, 1) + " GB";
		}

		@Override
		float number() {
			return this.part;
		}

		@Override
		float progress() {
			return this.part;
		}
	}
}
