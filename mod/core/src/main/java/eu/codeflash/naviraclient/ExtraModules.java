package eu.codeflash.naviraclient;

import java.util.List;

/** Weitere Funktionen, wie man sie von anderen Clients kennt. */
final class ExtraModules {
	private ExtraModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new Tps());
		modules.add(new LowFps());
		modules.add(new Packs());
		modules.add(new WeatherInfo());
		modules.add(new Deaths());
		modules.add(new Distance());
		modules.add(new Note());
		modules.add(new Countdown());
		modules.add(new HeldItem());
		modules.add(new BlockInfo());
		modules.add(new ItemCooldown());
		modules.add(new UseBar());
		modules.add(new Elytra());
		modules.add(new Horse());
		modules.add(new FightStats());
		modules.add(new TotemWarning());
		modules.add(new ArrowWarning());
		modules.add(new LagWarning());
		modules.add(new FullWarning());
		modules.add(new ToolWarning());
		modules.add(new Hitboxes());
		modules.add(new TntTimer());
		modules.add(new LowFire());
		modules.add(new ClearView());
		modules.add(new NoTotemAnimation());
		modules.add(new QuietToasts());
		modules.add(new TabPing());
		modules.add(new FriendColors());
		modules.add(new FriendRequest());
		modules.add(new IdleFps());
		modules.add(new ChatFilter());
		modules.add(new ChatSound());
		modules.add(new JoinMessage());
		modules.add(new Pickup());
		modules.add(new BreakReminder());
		modules.add(new SharePosition());
		modules.add(new NightWarning());
	}

	/** Auffällige Zeile über dem Fadenkreuz, solange etwas nicht stimmt. */
	private abstract static class Warning extends HudModule {
		private final Setting.Toggle sound = toggle("sound", "Klang", "Sound", true);
		private Label text;
		private boolean warned;

		Warning(String id, Category category, Icon icon, int offsetY, T name, T info) {
			super(id, category, icon, false, 1, 1, 0, offsetY, name, info);
		}

		/** Was nicht stimmt, oder {@code null}. */
		abstract String problem();

		abstract String example();

		@Override
		int every() {
			return 10;
		}

		@Override
		void refresh() {
			String problem = problem();
			this.visible = problem != null;

			if (this.visible) {
				show(problem);

				if (!this.warned) {
					bump();

					if (this.sound.on && Client.game().inWorld()) {
						Client.game().sound("block.note_block.pling", 0.6F, 0.7F);
					}
				}
			}

			this.warned = this.visible;
		}

		private void show(String value) {
			this.text = Label.update(this.text, value, Type.NORMAL);
			this.width = this.text.width + 26;
		}

		@Override
		void sample() {
			String problem = problem();
			this.visible = true;
			show(problem == null ? example() : problem);
		}

		@Override
		void paint(Gfx gfx) {
			icon(gfx, this.icon, 6, 2, 10, Ui.YELLOW);
			write(gfx, this.text, 20F, ROW / 2F, Ui.INK);
		}
	}

	private static final class Tps extends HudModule.Value {
		Tps() {
			super("tps", Category.HUD, Icon.GAUGE, false, 2, 0, -110, 70, "", true, T.of("Server-TPS", "Server TPS"), T.of("Wie flüssig der Server läuft, 20 ist perfekt", "How smoothly the server runs, 20 is perfect"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			double tps = ServerClock.tps();
			return tps < 0.0 ? null : HudModules.decimal(tps, 1);
		}

		@Override
		String unit() {
			return "TPS";
		}

		@Override
		String example() {
			return HudModules.decimal(20.0, 1);
		}

		@Override
		float number() {
			return (float) Math.max(0.0, ServerClock.tps());
		}

		@Override
		int symbolTint() {
			double tps = ServerClock.tps();
			return tps < 0.0 || tps > 18.0 ? Ui.GREEN : tps > 12.0 ? Ui.YELLOW : Ui.DANGER;
		}
	}

	private static final class LowFps extends HudModule.Value implements Client.Overlay {
		private static final int SIZE = 500;
		private final long[] times = new long[SIZE];
		private final long[] sorted = new long[SIZE];
		private int next;
		private long before;

		LowFps() {
			super("lowfps", Category.HUD, Icon.GAUGE, false, 2, 0, -110, 86, "", false, T.of("FPS-Tief", "1 % Low FPS"), T.of("So schlecht sind die langsamsten 1 % der Bilder", "How bad the slowest 1 % of frames are"));
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			long now = System.nanoTime();

			if (this.before != 0L) {
				this.times[this.next++ % SIZE] = now - this.before;
			}

			this.before = now;
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			int count = Math.min(SIZE, this.next);

			if (count < 100) {
				return null;
			}

			System.arraycopy(this.times, 0, this.sorted, 0, count);
			java.util.Arrays.sort(this.sorted, 0, count);
			long sum = 0L;
			int worst = Math.max(1, count / 100);

			for (int i = count - worst; i < count; i++) {
				sum += this.sorted[i];
			}

			return String.valueOf(Math.round(1.0E9 * worst / Math.max(1L, sum)));
		}

		@Override
		String unit() {
			return "1 % FPS";
		}

		@Override
		String example() {
			return "96";
		}
	}

	private static final class Packs extends HudModule.Value {
		Packs() {
			super("packs", Category.HUD, Icon.LAYERS, false, 0, 2, 110, -84, "", false, T.of("Ressourcenpakete", "Resource Packs"), T.of("Welche Pakete gerade eingeschaltet sind", "Which packs are enabled right now"));
		}

		@Override
		int every() {
			return 40;
		}

		@Override
		String value() {
			String packs = Client.game().packs();
			return packs.isEmpty() ? null : packs.length() > 40 ? packs.substring(0, 39) + "…" : packs;
		}

		@Override
		String example() {
			return "Faithful 32x";
		}
	}

	private static final class WeatherInfo extends HudModule.Value {
		WeatherInfo() {
			super("weatherinfo", Category.HUD, Icon.CLOUD, false, 0, 2, 110, -68, "", false, T.of("Wetteranzeige", "Weather Display"), T.of("Klar, Regen oder Gewitter", "Clear, rain or thunder"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			return switch (Client.game().weather()) {
				case 1 -> T.t("Regen", "Rain");
				case 2 -> T.t("Gewitter", "Thunder");
				default -> T.t("Klar", "Clear");
			};
		}

		@Override
		int symbolTint() {
			return Client.game().weather() == 2 ? Ui.YELLOW : accent();
		}
	}

	private static final class Deaths extends HudModule.Value {
		private int count;
		private boolean dead;

		Deaths() {
			super("deaths", Category.HUD, Icon.SKULL, false, 2, 0, -110, 38, "", false, T.of("Todeszähler", "Death Counter"), T.of("Tode seit dem Spielstart", "Deaths since the game started"));
		}

		@Override
		void tick() {
			boolean now = Client.game().health() <= 0F;

			if (now && !this.dead) {
				this.count++;
				bump();
			}

			this.dead = now;
			super.tick();
		}

		@Override
		String value() {
			return String.valueOf(this.count);
		}

		@Override
		String unit() {
			return T.t("Tode", "deaths");
		}
	}

	private static final class Distance extends HudModule.Value {
		private double x, z, way;

		Distance() {
			super("distance", Category.HUD, Icon.PIN, false, 2, 0, -110, 54, "", false, T.of("Strecke", "Distance Travelled"), T.of("Wie weit du seit dem Spielstart gereist bist", "How far you have travelled since the game started"));
		}

		@Override
		void tick() {
			Game game = Client.game();
			double step = Math.hypot(game.x() - this.x, game.z() - this.z);
			this.x = game.x();
			this.z = game.z();
			// Teleportieren zählt nicht.
			this.way += step > 10.0 ? 0.0 : step;
			super.tick();
		}

		@Override
		int every() {
			return 10;
		}

		@Override
		String value() {
			return this.way < 1000.0 ? String.valueOf(Math.round(this.way)) : HudModules.decimal(this.way / 1000.0, 2);
		}

		@Override
		String unit() {
			return this.way < 1000.0 ? T.t("Blöcke", "blocks") : "km";
		}
	}

	private static final class Note extends HudModule.Value {
		private final Setting.Text text = text("text", "Text", "Text", "", 60);

		Note() {
			super("note", Category.HUD, Icon.TYPE, false, 0, 0, 130, 102, "", false, T.of("Notizzettel", "Sticky Note"), T.of("Ein eigener Text im HUD, etwa dein Ziel", "Your own text in the HUD, like your goal"));
		}

		@Override
		int every() {
			return 20;
		}

		@Override
		String value() {
			return this.text.text.isBlank() ? null : this.text.text.strip();
		}

		@Override
		String example() {
			return T.t("Diamanten suchen", "Find diamonds");
		}
	}

	private static final class Countdown extends HudModule.Value {
		private final Setting.Slider minutes = slider("minutes", "Dauer", "Duration", 1, 120, 1, 10, value -> value + " min");
		private final Setting.Key start = key("start", "Start und Abbruch", "Start and cancel", "");
		private long end;

		Countdown() {
			super("countdown", Category.UTILITY, Icon.TIMER, false, 1, 0, 0, 68, "", false, T.of("Countdown", "Countdown"), T.of("Meldet sich, wenn die Zeit um ist", "Tells you when the time is up"));
		}

		@Override
		boolean pressed(String key) {
			if (!on() || !key.equals(this.start.bound)) {
				return super.pressed(key);
			}

			this.end = this.end == 0L ? System.nanoTime() + this.minutes.number * 60_000_000_000L : 0L;
			bump();
			return true;
		}

		@Override
		void tick() {
			if (this.end != 0L && System.nanoTime() >= this.end) {
				this.end = 0L;
				Notifications.show(Icon.TIMER, "Countdown", T.t("Die Zeit ist um", "Time is up"), Ui.YELLOW);
				Client.game().sound("block.note_block.bell", 1F, 1F);
			}

			super.tick();
		}

		@Override
		String value() {
			long seconds = this.end == 0L ? this.minutes.number * 60L : Math.max(0L, (this.end - System.nanoTime()) / 1_000_000_000L + 1L);
			return seconds / 60 + ":" + StatusModules.two(seconds % 60);
		}

		@Override
		int symbolTint() {
			return this.end == 0L ? Ui.MUTED : Ui.GREEN;
		}
	}

	private static final class HeldItem extends HudModule {
		private Label name, amount;
		private String item = "";

		HeldItem() {
			super("helditem", Category.HUD, Icon.BOX, false, 1, 2, 0, -64, T.of("Item in der Hand", "Held Item"), T.of("Name und wie viele du insgesamt dabeihast", "Name and how many you carry in total"));
			this.height = 22;
		}

		@Override
		int every() {
			return 4;
		}

		@Override
		void refresh() {
			this.visible = Client.game().hasItem(Game.MAIN_HAND);

			if (this.visible) {
				this.item = Client.game().itemId(Game.MAIN_HAND);
				show(Client.game().itemName(Game.MAIN_HAND), Client.game().countItem(this.item));
			}
		}

		private void show(String title, int count) {
			this.name = Label.update(this.name, title, Type.NORMAL);
			this.amount = Label.update(this.amount, count + T.t(" dabei", " carried"), Type.TINY);
			this.width = 30 + Math.max(this.name.width, this.amount.width);
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				this.item = "minecraft:golden_apple";
				show(T.t("Goldener Apfel", "Golden Apple"), 12);
			}
		}

		@Override
		void paint(Gfx gfx) {
			gfx.item(this.item, 4, 3);
			write(gfx, this.name, 24F, 7.5F, Ui.INK);
			write(gfx, this.amount, 24F, 16F, Ui.MUTED);
		}
	}

	private static final class BlockInfo extends HudModule {
		private final Setting.Toggle code = toggle("id", "Technischer Name", "Technical name", true);
		private Label name, id;
		private String block = "";

		BlockInfo() {
			super("blockinfo", Category.HUD, Icon.SCAN, false, 1, 0, 0, 30, T.of("Block-Info", "Block Info"), T.of("Zeigt, welchen Block du gerade ansiehst", "Shows which block you are looking at"));
		}

		@Override
		void refresh() {
			this.block = Client.game().blockId();
			this.visible = !this.block.isEmpty();

			if (this.visible) {
				show(Client.game().blockName());
			}
		}

		private void show(String title) {
			this.name = Label.update(this.name, title, Type.NORMAL);
			this.id = this.code.on ? Label.update(this.id, this.block, Type.TINY) : null;
			this.width = 30 + Math.max(this.name.width, this.id == null ? 0 : this.id.width);
			this.height = 22;
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				this.block = "minecraft:diamond_ore";
				show(T.t("Diamanterz", "Diamond Ore"));
			}
		}

		@Override
		void paint(Gfx gfx) {
			gfx.item(this.block, 4, 3);
			write(gfx, this.name, 24F, this.id == null ? 11F : 7.5F, Ui.INK);
			write(gfx, this.id, 24F, 16F, Ui.MUTED);
		}
	}

	private static final class ItemCooldown extends HudModule {
		private Label text;
		private float part, shown;

		ItemCooldown() {
			super("itemcooldown", Category.PVP, Icon.TIMER, false, 1, 1, 0, 44, T.of("Item-Abklingzeit", "Item Cooldown"), T.of("Balken für Enderperle, Schild und Co.", "Bar for ender pearl, shield and more"));
			this.width = 70;
			this.height = 18;
		}

		@Override
		int every() {
			return 1;
		}

		@Override
		void refresh() {
			float now = Math.max(Client.game().cooldown(Game.MAIN_HAND), Client.game().cooldown(Game.OFF_HAND));
			this.visible = now > 0F;

			if (this.visible) {
				show(now, Client.game().itemName(Client.game().cooldown(Game.MAIN_HAND) > 0F ? Game.MAIN_HAND : Game.OFF_HAND));
			}
		}

		private void show(float now, String title) {
			this.part = now;
			this.text = Label.update(this.text, title, Type.SMALL);
			this.width = Math.max(70, this.text.width + 2 * PAD);
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				show(0.6F, T.t("Enderperle", "Ender Pearl"));
			}
		}

		@Override
		void paint(Gfx gfx) {
			this.shown = follow(this.shown, this.part, 24F);
			write(gfx, this.text, this.width / 2F - (this.text == null ? 0F : this.text.width / 2F), 6.5F, Ui.INK);
			bar(gfx, PAD, 12, this.width - 2 * PAD, 2, this.shown, 0F, accent());
		}
	}

	private static final class UseBar extends HudModule {
		private Label text;
		private float part, shown;

		UseBar() {
			super("usebar", Category.PVP, Icon.BOW, false, 1, 1, 0, 66, T.of("Spannen und Essen", "Draw and Eat Bar"), T.of("Wie weit der Bogen gespannt oder das Essen gegessen ist", "How far the bow is drawn or the food is eaten"));
			this.width = 70;
			this.height = 18;
		}

		@Override
		int every() {
			return 1;
		}

		@Override
		void refresh() {
			float now = Client.game().using();
			this.visible = now > 0F;

			if (this.visible) {
				show(now, Math.round(Client.game().using() * 100F) + " %");
			}
		}

		private void show(float now, String title) {
			this.part = now;
			this.text = Label.update(this.text, title, Type.SMALL);
			this.width = Math.max(70, this.text.width + 2 * PAD);
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				show(0.6F, "60 %");
			}
		}

		@Override
		void paint(Gfx gfx) {
			this.shown = follow(this.shown, this.part, 24F);
			write(gfx, this.text, this.width / 2F - (this.text == null ? 0F : this.text.width / 2F), 6.5F, Ui.INK);
			bar(gfx, PAD, 12, this.width - 2 * PAD, 2, this.shown, 0F, accent());
		}
	}

	private static final class Elytra extends HudModule {
		private final Label[] texts = new Label[3];
		private double x, y, z, speed;

		Elytra() {
			super("elytra", Category.HUD, Icon.FEATHER, false, 1, 1, 0, 90, T.of("Elytra-HUD", "Elytra HUD"), T.of("Tempo, Höhe und Neigung beim Fliegen", "Speed, height and pitch while flying"));
			this.height = 24;
		}

		@Override
		int every() {
			return 1;
		}

		@Override
		void refresh() {
			Game game = Client.game();
			double step = Math.sqrt((game.x() - this.x) * (game.x() - this.x) + (game.y() - this.y) * (game.y() - this.y) + (game.z() - this.z) * (game.z() - this.z));
			this.x = game.x();
			this.y = game.y();
			this.z = game.z();
			this.speed += ((step > 10.0 ? 0.0 : step) * 20.0 - this.speed) * 0.25;
			this.visible = game.gliding();

			if (this.visible) {
				show(this.speed, this.y, -game.pitch());
			}
		}

		private void show(double speed, double height, double pitch) {
			this.texts[0] = Label.update(this.texts[0], HudModules.decimal(speed, 1) + " b/s", Type.NORMAL);
			this.texts[1] = Label.update(this.texts[1], "Y " + Math.round(height), Type.NORMAL);
			this.texts[2] = Label.update(this.texts[2], Math.round(pitch) + "°", Type.NORMAL);
			this.width = 138;
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				show(31.4, 142.0, -4.0);
			}
		}

		@Override
		void paint(Gfx gfx) {
			String[] names = { T.t("Tempo", "Speed"), T.t("Höhe", "Height"), T.t("Neigung", "Pitch") };

			for (int i = 0; i < 3; i++) {
				Label name = Label.of(names[i], Type.TINY);
				float middle = 23F + 46F * i;
				write(gfx, name, middle - name.width / 2F, 7F, Ui.MUTED);
				write(gfx, this.texts[i], middle - (this.texts[i] == null ? 0F : this.texts[i].width / 2F), 16F, i == 0 ? accent() : Ui.INK);
			}
		}
	}

	private static final class Horse extends HudModule {
		private final double[] values = new double[3];
		private final Label[] texts = new Label[3];

		Horse() {
			super("horse", Category.HUD, Icon.HEART, false, 1, 1, -120, 30, T.of("Pferdewerte", "Horse Stats"), T.of("Tempo, Sprunghöhe und Leben des Pferds vor dir", "Speed, jump height and health of the horse ahead"));
			this.height = 40;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			this.visible = Client.game().horse(this.values);

			if (this.visible) {
				show();
			}
		}

		private void show() {
			this.texts[0] = Label.update(this.texts[0], HudModules.decimal(this.values[0], 1) + T.t(" Blöcke/s", " blocks/s"), Type.SMALL);
			this.texts[1] = Label.update(this.texts[1], HudModules.decimal(this.values[1], 1) + T.t(" Blöcke", " blocks"), Type.SMALL);
			this.texts[2] = Label.update(this.texts[2], HudModules.decimal(this.values[2] / 2.0, 1) + T.t(" Herzen", " hearts"), Type.SMALL);
			this.width = 20 + Math.max(this.texts[0].width, Math.max(this.texts[1].width, this.texts[2].width)) + PAD;
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				this.values[0] = 11.2;
				this.values[1] = 3.4;
				this.values[2] = 26.0;
				show();
			}
		}

		@Override
		void paint(Gfx gfx) {
			Icon[] icons = { Icon.ZAP, Icon.NEXT, Icon.HEART };

			for (int i = 0; i < 3; i++) {
				icon(gfx, icons[i], PAD, 4 + 12 * i, 8, accent());
				write(gfx, this.texts[i], 18F, 8F + 12F * i, Ui.INK);
			}
		}
	}

	private static final class FightStats extends HudModule.Value implements Combat.Listener {
		private int hits;
		private float dealt;

		FightStats() {
			super("fightstats", Category.PVP, Icon.SWORDS, false, 2, 0, -110, 102, "", false, T.of("Kampfstatistik", "Fight Stats"), T.of("Trefferquote und ausgeteilter Schaden", "Hit rate and damage dealt"));
		}

		@Override
		public void hit(Game.Target target) {
			this.hits++;
		}

		@Override
		public void damage(Game.Target target, float amount) {
			this.dealt += amount;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		String value() {
			return Combat.attacks == 0 ? "–" : Math.min(100, this.hits * 100 / Combat.attacks) + " %";
		}

		@Override
		String unit() {
			return HudModules.decimal(this.dealt / 2F, 1) + T.t(" Herzen", " hearts");
		}

		@Override
		String example() {
			return "72 %";
		}
	}

	private static final class TotemWarning extends Warning {
		TotemWarning() {
			super("totemwarning", Category.PVP, Icon.TOTEM, -64, T.of("Totem-Warnung", "Totem Warning"), T.of("Kein Totem in der Zweithand, obwohl du eins hast", "No totem in your offhand although you have one"));
		}

		@Override
		String problem() {
			String totem = "minecraft:totem_of_undying";
			return !Client.game().itemId(Game.OFF_HAND).equals(totem) && !Client.game().itemId(Game.MAIN_HAND).equals(totem) && Client.game().countItem(totem) > 0 ? example() : null;
		}

		@Override
		String example() {
			return T.t("Kein Totem in der Hand", "No totem in hand");
		}
	}

	private static final class ArrowWarning extends Warning {
		private final Setting.Slider limit = slider("limit", "Warnen unter", "Warn below", 1, 64, 1, 12, String::valueOf);

		ArrowWarning() {
			super("arrowwarning", Category.PVP, Icon.BOW, -80, T.of("Pfeil-Warnung", "Arrow Warning"), T.of("Sagt Bescheid, bevor dir die Pfeile ausgehen", "Tells you before you run out of arrows"));
		}

		@Override
		String problem() {
			String held = Client.game().itemId(Game.MAIN_HAND);

			if (!held.endsWith(":bow") && !held.endsWith(":crossbow")) {
				return null;
			}

			int arrows = Client.game().countArrows();
			return arrows >= this.limit.number ? null : arrows == 0 ? T.t("Keine Pfeile mehr", "No arrows left") : T.t("Nur noch ", "Only ") + arrows + T.t(arrows == 1 ? " Pfeil" : " Pfeile", arrows == 1 ? " arrow left" : " arrows left");
		}

		@Override
		String example() {
			return T.t("Nur noch 8 Pfeile", "Only 8 arrows left");
		}
	}

	private static final class LagWarning extends Warning {
		private final Setting.Slider after = slider("after", "Nach", "After", 2, 15, 1, 3, value -> value + " s");

		LagWarning() {
			super("lagwarning", Category.UTILITY, Icon.WIFI, -96, T.of("Lag-Warnung", "Lag Warning"), T.of("Zeigt, wenn der Server nicht mehr antwortet", "Shows when the server stops responding"));
		}

		@Override
		String problem() {
			double silent = ServerClock.silent();
			return Client.game().serverAddress().isEmpty() || silent < this.after.number ? null : T.t("Server antwortet nicht  ", "Server not responding  ") + HudModules.decimal(silent, 1) + " s";
		}

		@Override
		String example() {
			return T.t("Server antwortet nicht  3,2 s", "Server not responding  3.2 s");
		}
	}

	private static final class FullWarning extends Warning {
		private final Setting.Slider left = slider("left", "Ab so vielen freien Plätzen", "From this many free slots", 0, 9, 1, 0, String::valueOf);

		FullWarning() {
			super("fullwarning", Category.UTILITY, Icon.BOX, -112, T.of("Inventar voll", "Inventory Full"), T.of("Warnt, wenn kein Platz mehr frei ist", "Warns when no slot is free"));
		}

		@Override
		String problem() {
			int free = 0;

			for (int i = 0; i < 36; i++) {
				free += Client.game().hasItem(Game.INVENTORY + i) ? 0 : 1;
			}

			return free > this.left.number ? null : free == 0 ? example() : T.t("Nur noch ", "Only ") + free + T.t(" Plätze frei", " slots free");
		}

		@Override
		String example() {
			return T.t("Inventar ist voll", "Inventory is full");
		}
	}

	private static final class ToolWarning extends Warning {
		private final Setting.Slider limit = percent("limit", "Warnen unter", "Warn below", 5, 50, 10);

		ToolWarning() {
			super("toolwarning", Category.UTILITY, Icon.HAMMER, -128, T.of("Werkzeug-Warnung", "Tool Warning"), T.of("Bevor dein Werkzeug in der Hand zerbricht", "Before the tool in your hand breaks"));
		}

		@Override
		String problem() {
			int max = Client.game().itemMaxDamage(Game.MAIN_HAND);
			int left = max - Client.game().itemDamage(Game.MAIN_HAND);
			return max == 0 || left * 100 > max * this.limit.number ? null : T.t("Werkzeug fast kaputt  ", "Tool almost broken  ") + left;
		}

		@Override
		String example() {
			return T.t("Werkzeug fast kaputt  12", "Tool almost broken  12");
		}
	}

	private static final class Hitboxes extends Module {
		Hitboxes() {
			super("hitboxes", Category.PVP, Icon.FRAME, false, "", T.of("Hitboxen", "Hitboxes"), T.of("Rahmen um Lebewesen, wie mit F3 + B", "Boxes around entities, like F3 + B"));
		}

		@Override
		void changed() {
			if (on()) {
				Client.game().hitboxes(true);
			}
		}

		@Override
		void disabled() {
			Client.game().hitboxes(false);
		}
	}

	private static final class TntTimer extends Module implements Client.Overlay {
		private static final int MAX = 32;
		private final double[] places = new double[3 * MAX];
		private final int[] fuses = new int[MAX];
		private final Projector projector = new Projector();
		private int count;

		TntTimer() {
			super("tnt", Category.PVP, Icon.ZAP, false, "", T.of("TNT-Timer", "TNT Timer"), T.of("Sekunden bis zur Explosion über dem TNT", "Seconds until the explosion above the TNT"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			this.count = Client.game().tnt(this.places, this.fuses);
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (this.count == 0) {
				return;
			}

			this.projector.prepare(width, height);

			for (int i = 0; i < this.count; i++) {
				if (this.projector.project(this.places[3 * i], this.places[3 * i + 1] + 1.4, this.places[3 * i + 2])) {
					float seconds = this.fuses[i] / 20F;
					Label label = Label.of(HudModules.decimal(seconds, 1), Type.NORMAL);
					int x = Math.round(this.projector.x) - label.width / 2;
					int y = Math.round(this.projector.y);
					Ui.sprite(gfx, "hud", x - 5, y - 7, label.width + 10, 14);
					label.left(gfx, x, y, seconds > 2F ? Ui.INK : seconds > 1F ? Ui.YELLOW : Ui.DANGER, false);
				}
			}
		}
	}

	private static final class LowFire extends Module {
		private final Setting.Choice mode = choice("mode", "Feuer", "Fire", "low", "Niedrig", "Low", "none", "Aus", "Off");

		LowFire() {
			super("lowfire", Category.VISUALS, Icon.FLAME, false, "", T.of("Weniger Feuer", "Low Fire"), T.of("Freie Sicht, wenn du brennst", "A clear view while you burn"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.fire = this.mode.is("none") ? 2 : 1;
			}
		}

		@Override
		void disabled() {
			Hooks.fire = 0;
		}
	}

	private static final class ClearView extends Module {
		ClearView() {
			super("clearview", Category.VISUALS, Icon.EYE, false, "", T.of("Freie Sicht", "Clear View"), T.of("Kein Kürbisrand auf dem Bildschirm", "No pumpkin overlay on your screen"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.noPumpkin = true;
			}
		}

		@Override
		void disabled() {
			Hooks.noPumpkin = false;
		}
	}

	private static final class NoTotemAnimation extends Module {
		NoTotemAnimation() {
			super("nototem", Category.VISUALS, Icon.TOTEM, false, "", T.of("Keine Totem-Animation", "No Totem Animation"), T.of("Das Totem fliegt nicht mehr durchs Bild", "The totem no longer flies across the screen"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.noTotem = true;
			}
		}

		@Override
		void disabled() {
			Hooks.noTotem = false;
		}
	}

	private static final class QuietToasts extends Module {
		QuietToasts() {
			super("notoasts", Category.VISUALS, Icon.BELL, false, "", T.of("Ruhige Hinweise", "Quiet Toasts"), T.of("Keine Fenster zu Rezepten, Fortschritten und Tutorial", "No popups for recipes, advancements and tutorial"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.noToasts = true;
			}
		}

		@Override
		void disabled() {
			Hooks.noToasts = false;
		}
	}

	private static final class TabPing extends Module {
		TabPing() {
			super("tabping", Category.VISUALS, Icon.WIFI, false, "", T.of("Ping als Zahl", "Numeric Tab Ping"), T.of("Genauer Ping statt Balken in der Spielerliste", "Exact ping instead of bars in the player list"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.tabPing = true;
			}
		}

		@Override
		void disabled() {
			Hooks.tabPing = false;
		}
	}

	private static final class FriendColors extends Module {
		private final Setting.Color color = color("color", "Farbe", "Color", "#58D39B");
		private final Setting.Toggle heart = toggle("heart", "Herz vor dem Namen", "Heart before the name", true);

		FriendColors() {
			super("friendcolors", Category.VISUALS, Icon.USERS, true, "", T.of("Freunde hervorheben", "Highlight Friends"), T.of("Freunde aus NaviraSOCIALS in Farbe, über dem Kopf und im Tab", "Friends from NaviraSOCIALS in color, above heads and in tab"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.friendColor = this.color.argb();
				Hooks.friendHeart = this.heart.on;
			}
		}

		@Override
		void disabled() {
			Hooks.friendColor = 0;
		}
	}

	private static final class FriendRequest extends Module implements Client.Overlay {
		private static final double RANGE = 24.0;
		private static final String CLICK = "key.mouse.middle";
		private static final long ASK_NANOS = 20_000_000_000L;

		private final Setting.Toggle click = toggle("click", "Klick mit dem Mausrad auf Spieler", "Middle-click on players", true);
		private final Setting.Key send = key("send", "Anfrage schicken, annehmen oder Liste öffnen", "Send, accept or open the list", "key.keyboard.g");
		private final Setting.Toggle hint = toggle("hint", "Hinweis unter dem Fadenkreuz", "Hint below the crosshair", true);
		private final Setting.Toggle ask = toggle("ask", "Neue Anfragen gleich im Spiel annehmen", "Accept new requests right in the game", true);
		private final Game.Target target = new Game.Target();
		private final java.util.Set<String> asked = new java.util.HashSet<>();
		private Label cap, text;
		private int wait;
		/** Dessen Anfrage gerade unter dem Fadenkreuz steht. */
		private String from = "";
		private long until;

		FriendRequest() {
			super("friendrequest", Category.UTILITY, Icon.USERS, true, "", T.of("Freundschaftsanfrage", "Friend Request"), T.of("Mausrad-Klick auf einen Spieler genügt", "Just middle-click a player"));
		}

		@Override
		boolean pressed(String key) {
			boolean clicked = this.click.on && key.equals(CLICK);

			if (!on() || !clicked && !key.equals(this.send.bound)) {
				return super.pressed(key);
			}

			boolean found = !Client.game().serverAddress().isEmpty() && Client.game().lookingAt(this.target, RANGE);

			if (clicked) {
				// Mit dem Mausrad nimmt man sonst Blöcke auf. Nur wenn es wirklich passt, geht etwas raus.
				if (found && Social.reachable(this.target) && open(this.target.name)) {
					Social.add(this.target.name);
				}
			} else if (!this.from.isEmpty()) {
				Social.add(this.from);
				this.from = "";
			} else if (!found) {
				Client.openPlayers();
			} else if (Social.reachable(this.target) || !Social.looksUp()) {
				Social.add(this.target.name);
			} else {
				Notifications.show(Icon.USERS, this.target.name, T.t("Hat weder Navira Client noch NaviraSOCIALS", "Uses neither Navira Client nor NaviraSOCIALS"), Ui.YELLOW);
			}

			this.text = null;
			this.wait = 10;
			return true;
		}

		private static boolean open(String name) {
			Social.Relation relation = Social.of(name);
			return relation == Social.Relation.NONE || relation == Social.Relation.RECEIVED;
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			if (--this.wait > 0) {
				return;
			}

			this.wait = 4;
			this.text = null;

			if (!Social.ready()) {
				this.from = "";
				return;
			}

			for (String name : Social.waiting()) {
				if (this.ask.on && this.asked.add(name)) {
					this.from = name;
					this.until = System.nanoTime() + ASK_NANOS;
				}
			}

			if (!this.from.isEmpty() && (System.nanoTime() > this.until || Social.of(this.from) != Social.Relation.RECEIVED)) {
				this.from = "";
			}

			if (!this.from.isEmpty() && !this.send.bound.isEmpty()) {
				show(this.send.bound, T.t("Freundschaftsanfrage von " + this.from + " annehmen", "Accept friend request from " + this.from));
			} else if (this.hint.on && (this.click.on || !this.send.bound.isEmpty()) && !Client.game().serverAddress().isEmpty() && Client.game().lookingAt(this.target, RANGE) && Social.reachable(this.target) && open(this.target.name)) {
				boolean received = Social.of(this.target.name) == Social.Relation.RECEIVED;
				show(this.click.on ? CLICK : this.send.bound, this.target.name + (received ? T.t(": Anfrage annehmen", ": accept request") : T.t(" als Freund hinzufügen", ": send friend request")));
			}
		}

		private void show(String key, String what) {
			this.cap = Label.update(this.cap, key.equals(CLICK) ? T.t("Mausrad", "Middle click") : Client.game().keyLabel(key), Type.SMALL);
			this.text = Label.of(what, Type.SMALL);
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (this.text == null) {
				return;
			}

			int key = this.cap.width + 8;
			int wide = key + 6 + this.text.width + 10;
			int x = (width - wide) / 2;
			int y = height / 2 + 18;
			Ui.sprite(gfx, "hud", x, y, wide, 15);
			Ui.sprite(gfx, "tag", x + 2, y + 2, key, 11);
			this.cap.left(gfx, x + 6, y + 7.5F, Ui.WHITE, false);
			this.text.left(gfx, x + key + 7, y + 7.5F, Ui.INK, false);
		}
	}

	private static final class IdleFps extends Module {
		private final Setting.Slider limit = slider("limit", "Höchstens", "At most", 5, 60, 5, 15, value -> value + " FPS");

		IdleFps() {
			super("idlefps", Category.UTILITY, Icon.CPU, false, "", T.of("Sparmodus im Hintergrund", "Background Saver"), T.of("Weniger FPS, solange ein anderes Fenster vorn ist", "Fewer FPS while another window is in front"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.idleFps = this.limit.number;
			}
		}

		@Override
		void disabled() {
			Hooks.idleFps = 0;
		}
	}

	private static final class ChatFilter extends Module implements Client.Chat {
		private final Setting.Text words = text("words", "Wörter, mit Komma getrennt", "Words, separated by commas", "", 200);

		ChatFilter() {
			super("chatfilter", Category.UTILITY, Icon.CHAT, false, "", T.of("Chat-Filter", "Chat Filter"), T.of("Blendet Nachrichten mit bestimmten Wörtern aus", "Hides messages with certain words"));
		}

		@Override
		public boolean allow(String text) {
			String lower = text.toLowerCase(java.util.Locale.ROOT);

			for (String word : this.words.text.toLowerCase(java.util.Locale.ROOT).split(",")) {
				if (!word.isBlank() && lower.contains(word.strip())) {
					return false;
				}
			}

			return true;
		}
	}

	private static final class ChatSound extends Module implements Client.Chat {
		private final Setting.Toggle mention = toggle("mention", "Bei meinem Namen", "On my name", true);
		private final Setting.Toggle whisper = toggle("whisper", "Bei privaten Nachrichten", "On private messages", true);
		private final Setting.Slider volume = percent("volume", "Lautstärke", "Volume", 10, 100, 60);

		ChatSound() {
			super("chatsound", Category.UTILITY, Icon.VOLUME, false, "", T.of("Chat-Ton", "Chat Sound"), T.of("Klang, wenn dich jemand anschreibt oder erwähnt", "Sound when someone messages or mentions you"));
		}

		@Override
		public void received(String text) {
			String lower = text.toLowerCase(java.util.Locale.ROOT);
			String name = Client.game().playerName().toLowerCase(java.util.Locale.ROOT);
			int at = lower.indexOf(name);
			// Am Anfang steht der Absender, eigene Nachrichten zählen nicht.
			boolean mentioned = at > 0 && !lower.startsWith("<" + name) && lower.indexOf(": ") < at;

			if (this.mention.on && mentioned || this.whisper.on && (lower.contains("flüstert dir") || lower.contains("whispers to you") || lower.contains("-> me") || lower.contains("-> mir"))) {
				Client.game().sound("entity.experience_orb.pickup", this.volume.number / 100F, 1.2F);
			}
		}
	}

	private static final class JoinMessage extends Module {
		private final Setting.Text message = text("message", "Nachricht oder /Befehl", "Message or /command", "", 100);
		private final Setting.Text server = text("server", "Nur auf diesem Server (leer: alle)", "Only on this server (empty: all)", "", 60);
		private String before = "";
		private int wait;

		JoinMessage() {
			super("joinmessage", Category.UTILITY, Icon.MESSAGE, false, "", T.of("Beim Beitreten", "On Join"), T.of("Schickt einen Befehl oder Text, wenn du einen Server betrittst", "Sends a command or text when you join a server"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			String now = Client.game().serverAddress();

			if (!now.equals(this.before)) {
				this.before = now;
				this.wait = now.isEmpty() || !this.server.text.isBlank() && !now.toLowerCase(java.util.Locale.ROOT).contains(this.server.text.strip().toLowerCase(java.util.Locale.ROOT)) ? 0 : 60;
			}

			if (this.wait > 0 && --this.wait == 0 && !this.message.text.isBlank()) {
				String text = this.message.text.strip();

				if (text.startsWith("/")) {
					Client.game().sendCommand(text.substring(1));
				} else {
					Client.game().sendChat(text);
				}
			}
		}

		@Override
		void enabled() {
			// Beim Einschalten mitten im Spiel nicht sofort schreiben.
			this.before = Client.game().serverAddress();
		}
	}

	private static final class Pickup extends Module {
		private java.util.Map<String, Integer> known;
		private int wait;

		Pickup() {
			super("pickup", Category.UTILITY, Icon.PLUS, false, "", T.of("Aufgesammelt", "Pickup Notifier"), T.of("Zeigt, was gerade ins Inventar gekommen ist", "Shows what just went into your inventory"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void enabled() {
			this.known = null;
		}

		@Override
		void tick() {
			if (--this.wait > 0) {
				return;
			}

			this.wait = 10;

			// In Kisten verschieben ist kein Aufsammeln.
			if (Client.game().screenOpen()) {
				this.known = null;
				return;
			}

			java.util.Map<String, Integer> now = new java.util.HashMap<>();

			for (int i = 0; i < 36; i++) {
				if (Client.game().hasItem(Game.INVENTORY + i)) {
					now.merge(Client.game().itemName(Game.INVENTORY + i), Client.game().itemCount(Game.INVENTORY + i), Integer::sum);
				}
			}

			if (this.known != null) {
				now.forEach((name, count) -> {
					int more = count - this.known.getOrDefault(name, 0);

					if (more > 0) {
						Notifications.show(Icon.PLUS, name, "+" + more + "   " + count + T.t(" dabei", " carried"), Ui.GREEN);
					}
				});
			}

			this.known = now;
		}
	}

	private static final class BreakReminder extends Module {
		private final Setting.Slider minutes = slider("minutes", "Alle", "Every", 15, 180, 15, 60, value -> value + " min");
		private long since;

		BreakReminder() {
			super("breakreminder", Category.UTILITY, Icon.CLOCK, false, "", T.of("Pausen-Erinnerung", "Break Reminder"), T.of("Erinnert dich daran, kurz aufzustehen", "Reminds you to get up for a moment"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void enabled() {
			this.since = System.nanoTime();
		}

		@Override
		void tick() {
			if (System.nanoTime() - this.since > this.minutes.number * 60_000_000_000L) {
				this.since = System.nanoTime();
				Notifications.show(Icon.CLOCK, T.t("Kurze Pause?", "Short break?"), T.t("Du spielst schon ", "You have been playing for ") + this.minutes.number + T.t(" Minuten am Stück", " minutes straight"), Ui.YELLOW);
				Client.game().sound("block.note_block.chime", 0.7F, 1F);
			}
		}
	}

	private static final class SharePosition extends Module {
		private final Setting.Key share = key("share", "Position schreiben", "Post position", "");
		private final Setting.Text before = text("before", "Text davor, z. B. /msg Name", "Text before, e.g. /msg name", "", 60);
		private long last = System.nanoTime() - 2_000_000_000L;

		SharePosition() {
			super("shareposition", Category.UTILITY, Icon.PIN, false, "", T.of("Position teilen", "Share Position"), T.of("Schreibt deine Koordinaten auf Tastendruck in den Chat", "Posts your coordinates in chat with a key"));
		}

		@Override
		boolean pressed(String key) {
			if (!on() || !key.equals(this.share.bound)) {
				return super.pressed(key);
			}

			// Nicht aus Versehen den Chat fluten.
			if (System.nanoTime() - this.last > 2_000_000_000L) {
				this.last = System.nanoTime();
				Game game = Client.game();
				String text = this.before.text + (this.before.text.isBlank() || this.before.text.endsWith(" ") ? "" : " ") + (long) Math.floor(game.x()) + " " + (long) Math.floor(game.y()) + " " + (long) Math.floor(game.z());

				if (text.startsWith("/")) {
					game.sendCommand(text.substring(1));
				} else {
					game.sendChat(text);
				}
			}

			return true;
		}
	}

	private static final class NightWarning extends Module {
		private boolean night;

		NightWarning() {
			super("nightwarning", Category.UTILITY, Icon.MOON, false, "", T.of("Nacht-Hinweis", "Night Reminder"), T.of("Sagt Bescheid, sobald du schlafen kannst", "Tells you as soon as you can sleep"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			long time = Client.game().dayTime() % 24000L;
			boolean now = time >= 12542L && time < 23460L && Client.game().dimension().endsWith("overworld");

			if (now && !this.night) {
				Notifications.show(Icon.MOON, T.t("Es wird Nacht", "Night is falling"), T.t("Du kannst jetzt schlafen", "You can sleep now"), Theme.current().bright);
			}

			this.night = now;
		}
	}
}
