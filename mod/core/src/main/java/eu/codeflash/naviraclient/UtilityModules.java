package eu.codeflash.naviraclient;

import java.util.List;
import java.util.Locale;

/** Praktische Helfer. */
final class UtilityModules {
	static final AutoGg AUTO_GG = new AutoGg();
	static final Reconnect RECONNECT = new Reconnect();
	static final Zoom ZOOM = new Zoom();

	private UtilityModules() {
	}

	static void add(List<Module> modules) {
		modules.add(AUTO_GG);
		modules.add(RECONNECT);
		modules.add(new WaypointModule());
		modules.add(new Chat());
		modules.add(new AutoText());
		modules.add(new Screenshots());
		modules.add(new ArmorWarning());
		modules.add(ZOOM);
		modules.add(new Freelook());
		modules.add(new ItemCounter());
		modules.add(new Hold(true));
		modules.add(new Hold(false));
		modules.add(new LowHealth());
		modules.add(new Stopwatch());
		modules.add(new CopyCoordinates());
		modules.add(new Respawn());
	}

	/** Dauerhaft sprinten oder schleichen, ohne die Taste zu halten. */
	private static final class Hold extends HudModule {
		private final Setting.Toggle show = toggle("show", "Anzeige im HUD", "Show in HUD", true);
		private final int action;
		private Label text;

		Hold(boolean sprint) {
			super(sprint ? "togglesprint" : "togglesneak", Category.UTILITY, sprint ? Icon.RUN : Icon.DOWN, false, 0, 2, 6, sprint ? -118 : -102, sprint ? T.of("Dauersprint", "Toggle Sprint") : T.of("Dauerschleichen", "Toggle Sneak"),
					sprint ? T.of("Immer sprinten. Die Taste schaltet um", "Always sprint. The key switches it") : T.of("Immer schleichen. Die Taste schaltet um", "Always sneak. The key switches it"));
			this.action = sprint ? Game.SPRINT : Game.SNEAK;
		}

		@Override
		void tick() {
			super.tick();

			// In Menüs lässt Minecraft alle Tasten los, dabei soll es bleiben.
			if (!Client.game().screenOpen()) {
				Client.game().hold(this.action, true);
			}
		}

		@Override
		void disabled() {
			Client.game().hold(this.action, false);
		}

		@Override
		void refresh() {
			this.visible = this.show.on;
			this.text = Label.update(this.text, this.action == Game.SPRINT ? T.t("Sprint", "Sprint") : T.t("Schleichen", "Sneak"), Type.NORMAL);
			this.width = 2 * PAD + 12 + this.text.width;
		}

		@Override
		void sample() {
			refresh();
			this.visible = true;
		}

		@Override
		void paint(Gfx gfx) {
			icon(gfx, this.icon, PAD - 1, 3, 8, accent());
			write(gfx, this.text, PAD + 11, ROW / 2F, Ui.INK);
		}
	}

	private static final class LowHealth extends HudModule {
		private final Setting.Slider limit = slider("limit", "Warnen unter", "Warn below", 2, 16, 1, 7, value -> value / 2 + (value % 2 == 0 ? "" : T.t(",5", ".5")) + T.t(" Herzen", " hearts"));
		private final Setting.Toggle hunger = toggle("hunger", "Auch bei Hunger", "Also when hungry", true);
		private final Setting.Toggle sound = toggle("sound", "Herzschlag", "Heartbeat", true);
		private Label text;
		private boolean food;
		private int beat;

		LowHealth() {
			super("lowhealth", Category.UTILITY, Icon.HEART, false, 1, 1, 0, -40, T.of("Lebenswarnung", "Low Health Warning"), T.of("Warnt bei wenig Leben oder Hunger", "Warns when health or food is low"));
		}

		@Override
		void tick() {
			super.tick();

			if (this.visible && !this.food && this.sound.on && --this.beat <= 0) {
				this.beat = 20;
				Client.game().sound("entity.warden.heartbeat", 0.8F, 1.1F);
				bump();
			}
		}

		@Override
		void refresh() {
			float health = Client.game().health();
			boolean low = health > 0F && health < this.limit.number;
			this.food = !low && this.hunger.on && health > 0F && Client.game().food() <= 6;
			this.visible = low || this.food;

			if (this.visible) {
				show(this.food ? T.t("Du hast Hunger", "You are hungry") : T.t("Wenig Leben  ", "Low health  ") + HudModules.decimal(health / 2F, 1));
			}
		}

		private void show(String value) {
			this.text = Label.update(this.text, value, Type.NORMAL);
			this.width = this.text.width + 26;
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				show(T.t("Wenig Leben  ", "Low health  ") + HudModules.decimal(2.5, 1));
			}
		}

		@Override
		void paint(Gfx gfx) {
			icon(gfx, this.food ? Icon.APPLE : Icon.HEART, 6, 2, 10, this.food ? Ui.YELLOW : Ui.DANGER);
			write(gfx, this.text, 20F, ROW / 2F, Ui.INK);
		}
	}

	private static final class Stopwatch extends HudModule.Value {
		private final Setting.Key start = key("start", "Start und Stopp", "Start and stop", "key.keyboard.k");
		private final Setting.Key clear = key("clear", "Auf null", "Reset to zero", "");
		private long before;
		private long since;

		Stopwatch() {
			super("stopwatch", Category.UTILITY, Icon.TIMER, false, 1, 0, 0, 52, "", false, T.of("Stoppuhr", "Stopwatch"), T.of("Zeit messen auf Tastendruck", "Measure time with a key"));
		}

		@Override
		boolean pressed(String key) {
			if (on() && key.equals(this.start.bound)) {
				long now = System.nanoTime();

				if (this.since != 0L) {
					this.before += now - this.since;
					this.since = 0L;
				} else {
					this.since = now;
				}

				bump();
				return true;
			}

			if (on() && key.equals(this.clear.bound)) {
				this.before = 0L;
				this.since = this.since == 0L ? 0L : System.nanoTime();
				return true;
			}

			return super.pressed(key);
		}

		@Override
		String value() {
			long tenths = (this.before + (this.since == 0L ? 0L : System.nanoTime() - this.since)) / 100_000_000L;
			long seconds = tenths / 10;
			return (seconds >= 3600 ? seconds / 3600 + ":" + StatusModules.two(seconds / 60 % 60) : String.valueOf(seconds / 60)) + ":" + StatusModules.two(seconds % 60) + T.t(",", ".") + tenths % 10;
		}

		@Override
		int symbolTint() {
			return this.since == 0L ? Ui.MUTED : Ui.GREEN;
		}
	}

	private static final class CopyCoordinates extends Module {
		private final Setting.Choice format = choice("format", "Format", "Format", "plain", "X Y Z", "X Y Z", "named", "Mit Namen", "Named", "command", "/tp-Befehl", "/tp command");
		private final Setting.Key copy = key("copy", "Kopieren", "Copy", "key.keyboard.o");

		CopyCoordinates() {
			super("copycoords", Category.UTILITY, Icon.COPY, false, "", T.of("Koordinaten kopieren", "Copy Coordinates"), T.of("Deine Position auf Tastendruck in die Zwischenablage", "Your position to the clipboard with a key"));
		}

		@Override
		boolean pressed(String key) {
			if (!on() || !key.equals(this.copy.bound)) {
				return super.pressed(key);
			}

			Game game = Client.game();
			long x = (long) Math.floor(game.x()), y = (long) Math.floor(game.y()), z = (long) Math.floor(game.z());
			String text = this.format.is("named") ? "X: " + x + " Y: " + y + " Z: " + z : (this.format.is("command") ? "/tp @s " : "") + x + " " + y + " " + z;
			game.setClipboard(text);
			Notifications.show(Icon.COPY, T.t("Kopiert", "Copied"), text, Theme.current().bright);
			return true;
		}
	}

	private static final class Respawn extends Module {
		private final Setting.Slider delay = slider("delay", "Wartezeit", "Delay", 0, 10, 1, 1, value -> value + " s");
		private int dead;

		Respawn() {
			super("respawn", Category.UTILITY, Icon.REFRESH, false, "", T.of("Sofort wiederbeleben", "Auto Respawn"), T.of("Überspringt den Bildschirm nach dem Tod", "Skips the screen after death"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			if (Client.game().health() > 0F) {
				this.dead = 0;
			} else if (++this.dead == this.delay.number * 20 + 5) {
				Client.game().respawn();
			}
		}
	}

	static final class AutoGg extends Module {
		private static final String[] ENDINGS = { "game over", "winner", "1st killer", "victory", "won the game", "has won", "spiel ist vorbei", "gewonnen", "sieger", "gewinner", "runde beendet" };
		private static final long PAUSE_NANOS = 30_000_000_000L;
		private final Setting.Text answer = text("message", "Nachricht", "Message", "GG", 60);
		private final Setting.Text trigger = text("trigger", "Eigener Auslöser (Text im Chat)", "Custom trigger (text in chat)", "", 60);
		private final Setting.Slider delay = slider("delay", "Wartezeit", "Delay", 0, 50, 5, 10, value -> value / 10 + T.t(",", ".") + value % 10 + " s");
		private long last = System.nanoTime() - PAUSE_NANOS;
		private int wait = -1;

		AutoGg() {
			super("autogg", Category.UTILITY, Icon.MESSAGE, false, "", T.same("Auto GG"), T.of("Schreibt GG, wenn ein Spiel vorbei ist", "Writes GG when a game is over"));
		}

		void message(String text) {
			if (this.wait >= 0 || System.nanoTime() - this.last < PAUSE_NANOS || Client.game().serverAddress().isEmpty()) {
				return;
			}

			String lower = text.toLowerCase(Locale.ROOT);
			boolean over = !this.trigger.text.isBlank() && lower.contains(this.trigger.text.toLowerCase(Locale.ROOT));

			// Nachrichten von Spielern haben „Name: Text“, sie sollen nichts auslösen.
			if (!over && !lower.contains(": ") && !lower.contains("» ")) {
				for (String ending : ENDINGS) {
					over |= lower.contains(ending);
				}
			}

			if (over) {
				this.last = System.nanoTime();
				this.wait = this.delay.number * 2;
			}
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			if (this.wait >= 0 && this.wait-- == 0 && !this.answer.text.isBlank()) {
				Client.game().sendChat(this.answer.text);
			}
		}

		@Override
		void disabled() {
			this.wait = -1;
		}
	}

	static final class Reconnect extends Module {
		private static final int STABLE_TICKS = 200;
		private final Setting.Slider delay = slider("delay", "Wartezeit", "Delay", 3, 60, 1, 8, value -> value + " s");
		private final Setting.Slider tries = slider("tries", "Versuche", "Attempts", 1, 20, 1, 5, String::valueOf);
		private String address = "";
		private int tried;
		private int online;

		Reconnect() {
			super("reconnect", Category.UTILITY, Icon.REFRESH, false, "", T.of("Neu verbinden", "Auto Reconnect"), T.of("Verbindet sich nach einem Abbruch von selbst", "Reconnects by itself after a disconnect"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			if (++this.online % 20 == 1) {
				this.address = Client.game().serverAddress();
			}

			if (this.online > STABLE_TICKS) {
				this.tried = 0;
			}
		}

		int seconds() {
			this.online = 0;
			return on() && !this.address.isEmpty() && this.tried < this.tries.number ? this.delay.number : 0;
		}

		void connect() {
			this.tried++;
			Client.game().connect(this.address);
		}
	}

	private static final class WaypointModule extends Module implements Client.Overlay {
		private final Setting.Slider far = slider("far", "Sichtbar bis", "Visible up to", 0, 5000, 100, 0, value -> value == 0 ? T.t("Unbegrenzt", "Unlimited") : value + " m");
		private final Setting.Toggle distance = toggle("distance", "Entfernung", "Distance", true);
		private final Setting.Toggle death = toggle("death", "Todesort merken", "Remember place of death", true);
		private final Setting.Key add = key("add", "Ort hier speichern", "Save place here", "key.keyboard.m");
		private final Projector projector = new Projector();
		private boolean dead;

		WaypointModule() {
			super("waypoints", Category.UTILITY, Icon.FLAG, true, "", T.of("Wegpunkte", "Waypoints"), T.of("Orte speichern und in der Welt sehen", "Save places and see them in the world"));
		}

		@Override
		boolean pressed(String key) {
			if (on() && key.equals(this.add.bound)) {
				Waypoints.Waypoint point = Waypoints.add("", 0);
				Notifications.show(Icon.FLAG, T.t("Wegpunkt", "Waypoint"), point == null ? T.t("Es sind schon zu viele", "There are too many") : point.name + "  " + point.x + " " + point.y + " " + point.z,
						point == null ? Ui.DANGER : point.argb);
				return true;
			}

			return super.pressed(key);
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			boolean now = Client.game().health() <= 0F;

			if (now && !this.dead && this.death.on) {
				String name = T.t("Letzter Tod", "Last death");
				Waypoints.ALL.removeIf(point -> point.name.equals(name));
				Waypoints.add(name, 0xFFFF5C5C);
			}

			this.dead = now;
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (Waypoints.ALL.isEmpty()) {
				return;
			}

			String dimension = Client.game().dimension();
			this.projector.prepare(width, height);

			for (int i = 0; i < Waypoints.ALL.size(); i++) {
				Waypoints.Waypoint point = Waypoints.ALL.get(i);

				if (!point.shown || !point.dimension.equals(dimension) || !this.projector.project(point.x + 0.5, point.y + 1.5, point.z + 0.5)) {
					continue;
				}

				if (this.far.number > 0 && this.projector.distance > this.far.number) {
					continue;
				}

				// Nah und in der Mitte deutlich, sonst zurückhaltend.
				float off = Math.abs(this.projector.x - width / 2F) + Math.abs(this.projector.y - height / 2F);
				boolean aimed = off < 24F;
				String name = this.distance.on ? point.name + "  " + distance(this.projector.distance) : point.name;
				Label label = Label.of(aimed ? name : point.name, Type.SMALL);
				Ui.fade = this.projector.distance < 3.0 ? 0.25F : aimed ? 1F : 0.75F;
				gfx.push(this.projector.x, this.projector.y, 1F);
				int half = label.width / 2 + 10;
				Ui.sprite(gfx, "hud", -half, -7, 2 * half, 13);
				Icon.FLAG.paint(gfx, -half + 4, -4, 7, point.argb);
				label.left(gfx, -half + 14, -0.5F, Ui.INK, false);
				gfx.pop();
			}

			Ui.fade = 1F;
		}

		private static String distance(double meters) {
			return meters >= 1000.0 ? HudModules.decimal(meters / 1000.0, 1) + " km" : Math.round(meters) + " m";
		}
	}

	private static final class Chat extends Module {
		private final Setting.Toggle time = toggle("time", "Uhrzeit vor Nachrichten", "Time before messages", true);
		private final Setting.Toggle mention = toggle("mention", "Eigenen Namen hervorheben", "Highlight own name", true);
		private final Setting.Slider history = slider("history", "Verlauf", "History", 100, 1000, 100, 500, value -> value + T.t(" Zeilen", " lines"));

		Chat() {
			super("chat", Category.UTILITY, Icon.CHAT, false, "", T.of("Chat anpassen", "Chat Customizer"), T.of("Uhrzeit, Hervorhebung und längerer Verlauf", "Time, highlights and a longer history"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.chat = true;
				Hooks.chatTime = this.time.on;
				Hooks.chatMention = this.mention.on;
				Hooks.chatHistory = this.history.number;
			}
		}

		@Override
		void disabled() {
			Hooks.chat = Hooks.chatTime = Hooks.chatMention = false;
			Hooks.chatHistory = 100;
		}
	}

	private static final class AutoText extends Module {
		private static final int SLOTS = 5;
		private static final long PAUSE_NANOS = 1_000_000_000L;
		private final Setting.Text[] texts = new Setting.Text[SLOTS];
		private final Setting.Key[] keys = new Setting.Key[SLOTS];
		private long last = System.nanoTime() - PAUSE_NANOS;

		AutoText() {
			super("autotext", Category.UTILITY, Icon.TYPE, false, "", T.same("Auto Text"), T.of("Eigene Nachrichten oder /Befehle auf Tastendruck", "Your own messages or /commands on a key press"));

			for (int i = 0; i < SLOTS; i++) {
				this.texts[i] = text("text" + (i + 1), "Nachricht " + (i + 1), "Message " + (i + 1), i == 0 ? "gg" : "", 200);
				this.keys[i] = key("key" + (i + 1), "Taste " + (i + 1), "Key " + (i + 1), "");
			}
		}

		@Override
		boolean pressed(String key) {
			if (on()) {
				for (int i = 0; i < SLOTS; i++) {
					if (key.equals(this.keys[i].bound) && !this.texts[i].text.isBlank() && System.nanoTime() - this.last > PAUSE_NANOS) {
						this.last = System.nanoTime();
						String text = this.texts[i].text.strip();

						if (text.startsWith("/")) {
							Client.game().sendCommand(text.substring(1));
						} else {
							Client.game().sendChat(text);
						}

						return true;
					}
				}
			}

			return super.pressed(key);
		}
	}

	private static final class Screenshots extends Module {
		private final Setting.Key open = key("open", "Übersicht öffnen", "Open overview", "");

		Screenshots() {
			super("screenshots", Category.UTILITY, Icon.CAMERA, true, "", T.of("Screenshots", "Screenshot Manager"), T.of("Alle Bilder ansehen, öffnen und löschen", "View, open and delete all pictures"));
		}

		@Override
		boolean pressed(String key) {
			if (on() && key.equals(this.open.bound)) {
				Client.game().show(new Window(Window.Page.SCREENSHOTS));
				return true;
			}

			return super.pressed(key);
		}
	}

	private static final class ArmorWarning extends HudModule {
		private static final int[] SLOTS = { Game.HEAD, Game.CHEST, Game.LEGS, Game.FEET };
		private final Setting.Slider limit = percent("limit", "Warnen unter", "Warn below", 5, 50, 15);
		private final Setting.Toggle sound = toggle("sound", "Klang", "Sound", true);
		private Label text;
		private int warned;

		ArmorWarning() {
			super("armorwarning", Category.UTILITY, Icon.ALERT, false, 1, 0, 0, 36, T.of("Rüstungswarnung", "Armor Warning"), T.of("Meldet sich, bevor deine Rüstung zerbricht", "Tells you before your armor breaks"));
		}

		private static String part(int index) {
			return switch (index) {
				case 0 -> T.t("Helm", "Helmet");
				case 1 -> T.t("Brustplatte", "Chestplate");
				case 2 -> T.t("Hose", "Leggings");
				default -> T.t("Schuhe", "Boots");
			};
		}

		@Override
		int every() {
			return 10;
		}

		@Override
		void refresh() {
			Game game = Client.game();
			StringBuilder low = new StringBuilder();
			int found = 0;

			for (int i = 0; i < SLOTS.length; i++) {
				int max = game.hasItem(SLOTS[i]) ? game.itemMaxDamage(SLOTS[i]) : 0;

				if (max > 0) {
					int left = (max - game.itemDamage(SLOTS[i])) * 100 / max;

					if (left < this.limit.number) {
						found |= 1 << i;
						low.append(low.isEmpty() ? "" : ", ").append(part(i)).append(' ').append(left).append(" %");
					}
				}
			}

			if ((found & ~this.warned) != 0 && this.sound.on) {
				game.sound("block.note_block.pling", 0.6F, 0.6F);
			}

			this.warned = found;
			this.visible = found != 0;

			if (this.visible) {
				show(low.toString());
			}
		}

		private void show(String value) {
			this.text = Label.update(this.text, value, Type.NORMAL);
			this.width = this.text.width + 26;
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				show(part(1) + " 8 %");
			}
		}

		@Override
		void paint(Gfx gfx) {
			icon(gfx, Icon.ALERT, 6, 2, 10, Ui.YELLOW);
			write(gfx, this.text, 20F, ROW / 2F, Ui.INK);
		}
	}

	static final class Zoom extends Module {
		private final Setting.Slider factor = slider("factor", "Vergrößerung", "Magnification", 15, 100, 5, 40, value -> value / 10 + T.t(",", ".") + value % 10 + "x");
		private final Setting.Toggle wheel = toggle("wheel", "Mit dem Mausrad ändern", "Change with mouse wheel", true);
		private final Setting.Toggle smooth = toggle("smooth", "Weicher Übergang", "Smooth transition", true);
		private boolean active;
		private float now;

		Zoom() {
			super("zoom", Category.UTILITY, Icon.ZOOM, true, "key.keyboard.c", T.same("Zoom"), T.of("Stufenlos heranzoomen, solange du die Taste hältst", "Zoom smoothly while holding the key"));
		}

		@Override
		boolean pressed(String key) {
			if (!on() || !key.equals(this.key.bound)) {
				return false;
			}

			this.active = true;
			this.now = this.factor.number / 10F;
			Hooks.zoomSmooth = this.smooth.on && Config.animations;
			Hooks.zoomTarget = this.now;
			return true;
		}

		@Override
		void released(String key) {
			if (this.active && key.equals(this.key.bound)) {
				disabled();
			}
		}

		boolean scroll(double amount) {
			if (!this.active || !this.wheel.on) {
				return false;
			}

			this.now = Math.max(1.2F, Math.min(40F, this.now * (float) Math.pow(1.15, amount)));
			Hooks.zoomTarget = this.now;
			return true;
		}

		@Override
		void disabled() {
			this.active = false;
			Hooks.zoomTarget = 1F;
		}
	}

	private static final class Freelook extends Module {
		private final Setting.Choice mode = choice("mode", "Bedienung", "Operation", "hold", "Halten", "Hold", "toggle", "Umschalten", "Toggle");

		Freelook() {
			super("freelook", Category.UTILITY, Icon.ROTATE, false, "key.keyboard.left.alt", T.same("Freelook"),
					T.of("Umsehen, ohne die Laufrichtung zu ändern. Manche Server verbieten das", "Look around without turning. Some servers forbid this"));
		}

		@Override
		boolean pressed(String key) {
			if (!on() || !key.equals(this.key.bound)) {
				return false;
			}

			if (Hooks.freelook) {
				disabled();
			} else {
				Hooks.lookYaw = Client.game().yaw();
				Hooks.lookPitch = Client.game().pitch();
				Hooks.freelook = true;
				Client.game().thirdPerson(true);
			}

			return true;
		}

		@Override
		void released(String key) {
			if (this.mode.is("hold") && key.equals(this.key.bound)) {
				disabled();
			}
		}

		@Override
		void disabled() {
			if (Hooks.freelook) {
				Hooks.freelook = false;
				Client.game().thirdPerson(false);
			}
		}
	}

	private static final class ItemCounter extends HudModule {
		private static final int SLOTS = 4;
		private static final String[] INITIAL = { "minecraft:totem_of_undying", "minecraft:golden_apple", "minecraft:ender_pearl", "" };
		private final Setting.Text[] ids = new Setting.Text[SLOTS];
		private final Setting.Toggle empty = toggle("empty", "Auch bei 0 zeigen", "Show at 0", false);
		private final Label[] texts = new Label[SLOTS];
		private final String[] items = new String[SLOTS];
		private int count;

		ItemCounter() {
			super("itemcounter", Category.UTILITY, Icon.LAYERS, false, 0, 0, 74, 78, T.of("Item-Zähler", "Item Counter"), T.of("Zählt bis zu vier Gegenstände im Inventar", "Counts up to four items in your inventory"));

			for (int i = 0; i < SLOTS; i++) {
				this.ids[i] = text("item" + (i + 1), "Gegenstand " + (i + 1), "Item " + (i + 1), INITIAL[i], 60);
			}
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			fill(this.empty.on);
		}

		@Override
		void sample() {
			fill(true);
		}

		private void fill(boolean all) {
			this.count = 0;
			int widest = 0;

			for (Setting.Text setting : this.ids) {
				String id = setting.text.strip().toLowerCase(Locale.ROOT);

				if (id.isEmpty() || !Client.game().itemExists(id)) {
					continue;
				}

				int amount = Client.game().countItem(id);

				if (amount > 0 || all) {
					this.items[this.count] = id;
					this.texts[this.count] = Label.update(this.texts[this.count], String.valueOf(amount), Type.NORMAL);
					widest = Math.max(widest, this.texts[this.count].width);
					this.count++;
				}
			}

			this.visible = this.count > 0;

			if (!this.visible) {
				return;
			}

			this.width = 28 + widest;
			this.height = 18 * this.count + 4;
		}

		@Override
		void paint(Gfx gfx) {

			for (int i = 0; i < this.count; i++) {
				gfx.item(this.items[i], 4, 3 + 18 * i);
				write(gfx, this.texts[i], 23F, 11F + 18 * i, this.texts[i].plain.equals("0") ? Ui.DANGER : Ui.INK);
			}
		}
	}
}
