package eu.codeflash.naviraclient;

import java.util.List;

/** Anzeigen für den Kampf. Sie zeigen nur, was der Client ohnehin weiß, und greifen nicht in den Kampf ein. */
final class PvpModules {
	private PvpModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new HitColor());
		modules.add(new Combo());
		modules.add(new Damage());
		modules.add(new Crosshair());
		modules.add(new Reach());
		modules.add(new Cooldown());
		modules.add(new HitSound());
		modules.add(new TargetHud());
		modules.add(new Kills());
		modules.add(new Arrows());
	}

	private static final class HitColor extends Module {
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);
		private final Setting.Slider strength = percent("strength", "Stärke", "Strength", 10, 90, 45);

		HitColor() {
			super("hitcolor", Category.PVP, Icon.DROP, false, "", T.of("Trefferfarbe", "Hit Color"), T.of("Getroffene Gegner in deiner Farbe", "Hit opponents in your color"));
		}

		@Override
		void changed() {
			if (on()) {
				// Der Alphawert sagt Minecraft, wie viel vom Gegner sichtbar bleibt.
				Hooks.hitColor = Math.round(255F * (1F - this.strength.number / 100F)) << 24 | this.color.argb() & 0xFFFFFF;
			}
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			changed();
		}

		@Override
		void disabled() {
			Hooks.hitColor = 0;
		}
	}

	private static final class Combo extends HudModule.Value implements Combat.Listener {
		private final Setting.Toggle always = toggle("always", "Auch bei 0 zeigen", "Show at 0", false);

		Combo() {
			super("combo", Category.PVP, Icon.FLAME, false, 1, 1, 0, 24, "", false, T.of("Combo-Zähler", "Combo Counter"), T.of("Treffer in Folge, bis du selbst getroffen wirst", "Hits in a row until you get hit"));
		}

		@Override
		String unit() {
			return "Combo";
		}

		@Override
		public void hit(Game.Target target) {
			bump();
		}

		@Override
		int every() {
			return 1;
		}

		@Override
		String value() {
			return Combat.combo == 0 && !this.always.on ? null : String.valueOf(Combat.combo);
		}

		@Override
		String example() {
			return "3";
		}

		@Override
		int tint() {
			return Combat.combo >= 3 ? accent() : Ui.INK;
		}
	}

	private static final class Damage extends Module implements Client.Overlay, Combat.Listener {
		private static final int SIZE = 12;
		private static final float SECONDS = 1.1F;
		private final Setting.Color color = color("color", "Farbe", "Color", "#FF5C5C");
		private final Setting.Slider size = percent("size", "Größe", "Size", 60, 200, 100);
		private final double[][] places = new double[SIZE][3];
		private final long[] since = new long[SIZE];
		private final Label[] texts = new Label[SIZE];
		private final Projector projector = new Projector();
		private int next;
		private int alive;

		Damage() {
			super("damage", Category.PVP, Icon.HEART, false, "", T.of("Schadensanzeige", "Damage Indicator"), T.of("Zeigt den Schaden als Zahl am Gegner", "Shows damage as a number on the opponent"));
		}

		@Override
		public void damage(Game.Target target, float amount) {
			int index = this.next++ % SIZE;
			this.places[index][0] = target.x + (Math.random() - 0.5) * 0.6;
			this.places[index][1] = target.y + target.height * 0.95;
			this.places[index][2] = target.z + (Math.random() - 0.5) * 0.6;
			this.since[index] = System.nanoTime();
			this.texts[index] = Label.update(null, HudModules.decimal(amount, 1), Type.HEAD);
			this.alive = SIZE;
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (this.alive == 0) {
				return;
			}

			this.projector.prepare(width, height);
			int left = 0;

			for (int i = 0; i < SIZE; i++) {
				float age = (System.nanoTime() - this.since[i]) / 1.0E9F / SECONDS;

				if (this.texts[i] == null || age >= 1F) {
					this.texts[i] = null;
					continue;
				}

				left++;

				if (this.projector.project(this.places[i][0], this.places[i][1] + age * 0.7, this.places[i][2])) {
					float jump = Ease.clamp(age * SECONDS / 0.18F);
					float zoom = this.size.number / 100F * (Config.animations ? 1.5F - 0.5F * Ease.out(jump) : 1F);
					gfx.push(this.projector.x - this.texts[i].width * zoom / 2F, this.projector.y, zoom);
					this.texts[i].left(gfx, 0F, 0F, Ui.alpha(this.color.argb(), 1F - Ease.smooth(age * 2F - 1F)), true);
					gfx.pop();
				}
			}

			this.alive = left;
		}
	}

	private static final class Crosshair extends Module implements Client.Overlay {
		private final Setting.Choice shape = choice("shape", "Form", "Shape", "cross", "Kreuz", "Cross", "dot", "Punkt", "Dot", "circle", "Kreis", "Circle", "t", "T-Form", "T shape");
		private final Setting.Slider size = slider("size", "Länge", "Length", 1, 20, 1, 8, String::valueOf);
		private final Setting.Slider thickness = slider("thickness", "Dicke", "Thickness", 1, 8, 1, 2, String::valueOf);
		private final Setting.Slider gap = slider("gap", "Lücke", "Gap", 0, 16, 1, 5, String::valueOf);
		private final Setting.Toggle dot = toggle("dot", "Punkt in der Mitte", "Center dot", false);
		private final Setting.Toggle outline = toggle("outline", "Umrandung", "Outline", true);
		private final Setting.Color color = color("color", "Farbe", "Color", "#FFFFFF");
		private final Setting.Toggle react = toggle("react", "Farbe wechseln beim Zielen", "Change color when aiming", true);
		private final Setting.Color aimed = color("aimed", "Farbe beim Zielen", "Color when aiming", "#FF5C5C");
		private final Game.Target target = new Game.Target();
		private boolean aiming;

		Crosshair() {
			super("crosshair", Category.PVP, Icon.CROSSHAIR, false, "", T.of("Fadenkreuz", "Crosshair Customizer"), T.of("Form, Größe und Farbe selbst bestimmen", "Choose shape, size and color"));
			this.previews = true;
		}

		@Override
		void enabled() {
			Hooks.crosshair = true;
		}

		@Override
		void disabled() {
			Hooks.crosshair = false;
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			this.aiming = this.react.on && Client.game().aimedAt(this.target);
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (Client.game().crosshair()) {
				paint(gfx, width / 2F, height / 2F, this.aiming);
			}
		}

		@Override
		void preview(Gfx gfx, float x, float y) {
			// Links normal, rechts beim Zielen auf einen Gegner.
			gfx.push(this.react.on ? x - 60F : x, y, 2F);
			paint(gfx, 0F, 0F, false);
			gfx.pop();

			if (this.react.on) {
				gfx.push(x + 60F, y, 2F);
				paint(gfx, 0F, 0F, true);
				gfx.pop();
			}
		}

		/** In halben GUI-Einheiten, damit auch feine Linien möglich sind. */
		void paint(Gfx gfx, float x, float y, boolean aiming) {
			int argb = aiming ? this.aimed.argb() : this.color.argb();
			gfx.push(x, y, 0.5F);

			if (this.outline.on) {
				shape(gfx, 1, 0xB4000000);
			}

			shape(gfx, 0, argb);
			gfx.pop();
		}

		private void shape(Gfx gfx, int more, int argb) {
			int thick = this.thickness.number;
			int from = -thick / 2;
			int space = this.gap.number;
			int length = this.size.number;

			if (this.shape.is("circle")) {
				int radius = space + length / 2;
				int parts = Math.max(12, radius * 4);

				for (int i = 0; i < parts; i++) {
					double angle = Math.PI * 2.0 * i / parts;
					int px = (int) Math.round(Math.cos(angle) * radius);
					int py = (int) Math.round(Math.sin(angle) * radius);
					gfx.fill(px + from - more, py + from - more, px + from + thick + more, py + from + thick + more, argb);
				}
			} else if (!this.shape.is("dot")) {
				gfx.fill(-space - length + from + thick - more, from - more, -space + from + more, from + thick + more, argb);
				gfx.fill(space + from + thick - more, from - more, space + length + from + more, from + thick + more, argb);
				gfx.fill(from - more, space + from + thick - more, from + thick + more, space + length + from + more, argb);

				if (!this.shape.is("t")) {
					gfx.fill(from - more, -space - length + from + thick - more, from + thick + more, -space + from + more, argb);
				}
			}

			if (this.dot.on || this.shape.is("dot")) {
				gfx.fill(from - more, from - more, from + thick + more, from + thick + more, argb);
			}
		}
	}

	private static final class Reach extends HudModule.Value implements Combat.Listener {
		private final Setting.Toggle range = toggle("range", "Sonst mögliche Reichweite zeigen", "Otherwise show possible range", false);

		Reach() {
			super("reach", Category.PVP, Icon.RULER, false, 1, 1, 0, 40, "", false, T.of("Reichweite", "Reach Display"), T.of("Entfernung deines letzten Schlags", "Distance of your last hit"));
		}

		@Override
		String unit() {
			return T.t("Blöcke", "blocks");
		}

		@Override
		String value() {
			if (Combat.reach >= 0.0 && Combat.sinceReach < 60) {
				return HudModules.decimal(Combat.reach, 2);
			}

			return this.range.on ? HudModules.decimal(Client.game().reach(), 2) : null;
		}

		@Override
		String example() {
			return HudModules.decimal(2.87, 2);
		}
	}

	private static final class Cooldown extends HudModule {
		private final Setting.Toggle always = toggle("always", "Immer zeigen", "Always show", false);

		Cooldown() {
			super("cooldown", Category.PVP, Icon.TIMER, false, 1, 1, 0, 14, T.of("Angriffs-Abklingzeit", "Attack Cooldown"), T.of("Balken bis zum nächsten vollen Schlag", "Bar until the next full hit"));
			this.width = 40;
			this.height = 4;
		}

		@Override
		int every() {
			return 1;
		}

		@Override
		void refresh() {
			this.visible = this.always.on || Client.game().attackCooldown() < 1F;
		}

		@Override
		void sample() {
			this.visible = true;
		}

		@Override
		void paint(Gfx gfx) {
			float part = Ease.clamp(Client.game().attackCooldown());
			Ui.fill(gfx, 0, 0, this.width, this.height, 0xA00B0E14);
			Ui.fill(gfx, 1, 1, Math.round((this.width - 2) * part), this.height - 2, part >= 1F ? Ui.GREEN : accent());
		}

		@Override
		boolean boxed() {
			return false;
		}
	}

	private static final class HitSound extends Module implements Combat.Listener {
		private final Setting.Choice sound = choice("sound", "Klang", "Sound", "entity.experience_orb.pickup", "Erfahrung", "Experience", "block.note_block.pling", "Pling", "Pling",
				"block.note_block.hat", "Klick", "Click", "entity.arrow.hit_player", "Pfeil", "Arrow", "block.amethyst_block.hit", "Amethyst", "Amethyst");
		private final Setting.Slider volume = percent("volume", "Lautstärke", "Volume", 5, 100, 50);
		private final Setting.Slider pitch = percent("pitch", "Tonhöhe", "Pitch", 50, 200, 120);
		private final Setting.Toggle rising = toggle("rising", "Höher mit jeder Combo", "Higher with each combo", false);
		private final Setting.Toggle kill = toggle("kill", "Eigener Klang beim Kill", "Extra sound on kill", true);

		HitSound() {
			super("hitsound", Category.PVP, Icon.VOLUME, false, "", T.of("Trefferklang", "Hit Sound"), T.of("Spielt einen Klang bei jedem Treffer", "Plays a sound on every hit"));
		}

		@Override
		public void hit(Game.Target target) {
			float pitch = this.pitch.number / 100F + (this.rising.on ? Math.min(8, Combat.combo) * 0.06F : 0F);
			Client.game().sound(String.valueOf(this.sound.value()), this.volume.number / 100F, Math.min(2F, pitch));
		}

		@Override
		public void killed(Game.Target target) {
			if (this.kill.on) {
				Client.game().sound("entity.player.levelup", this.volume.number / 100F, 1.4F);
			}
		}
	}

	private static final class TargetHud extends HudModule {
		private static final int KEEP_TICKS = 30;
		private static final int FACE = 24;
		private final Setting.Toggle players = toggle("players", "Nur Spieler", "Players only", false);
		private final Setting.Toggle face = toggle("face", "Kopf zeigen", "Show head", true);
		private final Setting.Toggle details = toggle("details", "Entfernung und Rüstung", "Distance and armor", true);
		private final Setting.Toggle compare = toggle("compare", "Vergleich mit deinem Leben", "Compare with your health", true);
		private final Game.Target target = new Game.Target();
		private Label name, health, more, lead;
		private int keep;
		private int seen = -1;
		private float part, shown, trail;
		private float ahead;

		TargetHud() {
			super("target", Category.PVP, Icon.TARGET, false, 1, 1, 100, 34, T.of("Ziel-Anzeige", "Target HUD"), T.of("Kopf, Leben und Rüstung des Gegners", "Head, health and armor of the opponent"));
		}

		@Override
		void refresh() {
			Game game = Client.game();
			boolean found = game.aimedAt(this.target) && (!this.players.on || this.target.player);

			if (found) {
				this.keep = KEEP_TICKS / every();
			} else if (this.keep > 0) {
				this.keep--;
				found = game.entity(this.target.id, this.target) && (!this.players.on || this.target.player);
			}

			this.visible = found;

			if (found) {
				layout();
			}
		}

		@Override
		void sample() {
			refresh();

			if (!this.visible) {
				this.visible = true;
				this.target.id = -2;
				this.target.name = "Navira";
				this.target.health = 13F;
				this.target.maxHealth = 20F;
				this.target.distance = 2.6F;
				this.target.armor = 15;
				this.target.skin = "minecraft:textures/entity/player/wide/steve.png";
				layout();
			}
		}

		private void layout() {
			this.part = Ease.clamp(this.target.health / Math.max(1F, this.target.maxHealth));

			if (this.seen != this.target.id) {
				// Neuer Gegner: Der Balken soll nicht vom vorigen herüberlaufen.
				this.seen = this.target.id;
				this.shown = this.trail = this.part;
			}

			this.name = Label.update(this.name, this.target.name, Type.NORMAL);
			this.health = Label.update(this.health, HudModules.decimal(this.target.health, 1), Type.NORMAL);
			this.more = Label.update(this.more, HudModules.decimal(this.target.distance, 1) + " m  ·  " + this.target.armor + T.t(" Rüstung", " armor"), Type.TINY);
			this.ahead = Client.game().health() - this.target.health;
			this.lead = Label.update(this.lead, (this.ahead > 0F ? "+" : "") + HudModules.decimal(this.ahead, 1), Type.TINY);
			int start = start();
			this.width = Math.max(118, Math.min(210, start + 14 + this.name.width + this.health.width + 14));
			this.height = this.details.on ? 34 : 26;
		}

		private int start() {
			return this.face.on ? FACE + 10 : 7;
		}

		@Override
		void paint(Gfx gfx) {
			if (this.name == null) {
				return;
			}

			this.shown = follow(this.shown, this.part, 16F);
			this.trail = this.trail < this.shown ? this.shown : follow(this.trail, this.shown, 3.5F);
			int color = Ui.health(this.part);
			int start = start();
			int top = this.details.on ? 5 : 1;

			if (this.face.on) {
				if (this.target.skin.isEmpty()) {
					Ui.fill(gfx, 5, top, FACE, FACE, look().track());
					icon(gfx, Icon.TARGET, 11, top + 6, 12, accent());
				} else {
					// Gesicht und darüber die zweite Schicht mit Haaren oder Helm.
					int tint = Ui.faded(this.target.hurtTime > 0 ? 0xFFFF9C9C : 0xFFFFFFFF);
					gfx.part(this.target.skin, 5, top, FACE, FACE, 8F, 8F, 8, 8, 64, 64, tint);
					gfx.part(this.target.skin, 5, top, FACE, FACE, 40F, 8F, 8, 8, 64, 64, tint);
				}
			}

			this.name.left(gfx, start, 9F, this.width - start - this.health.width - 12, ink(Ui.INK));
			write(gfx, this.health, this.width - 7 - this.health.width, 9F, color);
			bar(gfx, start, 16, this.width - start - 7, 4, this.shown, this.trail, color);

			if (this.details.on) {
				write(gfx, this.more, start, 27F, Ui.MUTED);

				if (this.compare.on) {
					write(gfx, this.lead, this.width - 7 - this.lead.width, 27F, this.ahead > 0F ? Ui.GREEN : this.ahead < 0F ? Ui.DANGER : Ui.MUTED);
				}
			}
		}
	}

	private static final class Kills extends HudModule.Value implements Combat.Listener {
		private final Setting.Toggle players = toggle("players", "Nur Spieler", "Players only", false);
		private int count;

		Kills() {
			super("kills", Category.PVP, Icon.SKULL, false, 2, 0, -6, 54, "Kills", false, T.of("Kill-Zähler", "Kill Counter"), T.of("Besiegte Gegner seit dem Spielstart", "Defeated opponents since the game started"));
		}

		@Override
		public void killed(Game.Target target) {
			if (!this.players.on || target.player) {
				this.count++;
				bump();
			}
		}

		@Override
		String value() {
			return String.valueOf(this.count);
		}
	}

	private static final class Arrows extends HudModule {
		private final Setting.Toggle bow = toggle("bow", "Nur mit Bogen oder Armbrust", "Only with bow or crossbow", true);
		private Label text;

		Arrows() {
			super("arrows", Category.PVP, Icon.BOW, false, 1, 2, 112, -4, T.of("Pfeilzähler", "Arrow Counter"), T.of("Verfügbare Pfeile im Inventar", "Available arrows in your inventory"));
			this.height = 20;
		}

		@Override
		int every() {
			return 5;
		}

		@Override
		void refresh() {
			this.visible = !this.bow.on || shoots(Client.game().itemId(Game.MAIN_HAND)) || shoots(Client.game().itemId(Game.OFF_HAND));

			if (this.visible) {
				count();
			}
		}

		private static boolean shoots(String id) {
			return id.endsWith(":bow") || id.endsWith(":crossbow");
		}

		private void count() {
			this.text = Label.update(this.text, String.valueOf(Client.game().countArrows()), Type.NORMAL);
			int amount = this.text.width;
			this.width = 26 + amount;
		}

		@Override
		void sample() {
			this.visible = true;
			count();
		}

		@Override
		void paint(Gfx gfx) {
			gfx.item("minecraft:arrow", 3, 2);
			write(gfx, this.text, 21F, 10F, this.text != null && this.text.plain.equals("0") ? Ui.DANGER : Ui.INK);
		}
	}
}
