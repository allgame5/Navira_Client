package eu.codeflash.naviraclient;

import java.util.List;

/** Änderungen am Aussehen der Welt. Sie setzen nur Werte in {@link Hooks}, gezeichnet wird im Adapter. */
final class VisualModules {
	static final Badge BADGE = new Badge();

	private VisualModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new Fullbright());
		modules.add(new Nametags());
		modules.add(BADGE);
		modules.add(new CustomTime());
		modules.add(new Weather());
		modules.add(new Particles());
		modules.add(new ItemPhysics());
		modules.add(new DamageTint());
		modules.add(new Fog());
		modules.add(new BlockOverlay());
		modules.add(new Wings());
		modules.add(new NoHurtCam());
		modules.add(new CleanHud());
	}

	private static final class Fullbright extends Module {
		private final Setting.Slider strength = percent("strength", "Helligkeit", "Brightness", 10, 100, 100);

		Fullbright() {
			super("fullbright", Category.VISUALS, Icon.SUN, false, "", T.same("Fullbright"), T.of("Höhlen und Nächte hell sehen", "See caves and nights brightly"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.brightness = 1.0 + 14.0 * this.strength.number / 100.0;
			}
		}

		@Override
		void disabled() {
			Hooks.brightness = 0.0;
		}
	}

	private static final class Nametags extends Module {
		private final Setting.Toggle health = toggle("health", "Leben anzeigen", "Show health", true);
		private final Setting.Toggle own = toggle("own", "Eigenen Namen zeigen", "Show own name", true);
		private final Setting.Toggle colored = toggle("colored", "Eigene Farbe", "Custom color", false);
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);

		Nametags() {
			super("nametags", Category.VISUALS, Icon.TAG, false, "", T.of("Namensschilder", "Custom Nametags"), T.of("Leben, Farbe und dein eigener Name", "Health, color and your own name"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.nametags = true;
				Hooks.nametagHealth = this.health.on;
				Hooks.nametagOwn = this.own.on;
				Hooks.nametagColor = this.colored.on ? this.color.argb() : 0;
			}
		}

		@Override
		void disabled() {
			Hooks.nametags = Hooks.nametagHealth = Hooks.nametagOwn = false;
			Hooks.nametagColor = 0;
		}
	}

	/** Navira-Logo bei allen, die gerade mit dem Client spielen. Wer das ist, weiß NaviraCORE. */
	static final class Badge extends Module {
		private static final int CELL = 96;
		/** Reihenfolge wie in tools/icons.py. */
		private final Setting.Choice look = choice("look", "Form", "Shape", "square", "Kachel", "Tile", "logo", "Logo", "Logo", "round", "Kreis", "Circle", "plain", "Buchstabe", "Letter",
				"shield", "Schild", "Shield", "hexagon", "Sechseck", "Hexagon", "ring", "Rahmen", "Frame", "star", "Stern", "Star", "crown", "Krone", "Crown", "gem", "Diamant", "Gem",
				"heart", "Herz", "Heart", "vanilla", "Vanilla", "Vanilla");
		private static final boolean[] LETTER = { true, true, true, false, true, true, false, false, false, false, true, true };
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);
		private final Setting.Choice place = choice("place", "Platz", "Position", "before", "Vor dem Namen", "Before the name", "after", "Dahinter", "After it");
		private final Setting.Toggle tab = toggle("tab", "In der Spielerliste (Tab)", "In the player list (tab)", true);
		private final Setting.Toggle tag = toggle("tag", "Über den Spielern", "Above players", true);
		private final Setting.Toggle chat = toggle("chat", "Vor Nachrichten im Chat", "Before messages in chat", true);
		private final Setting.Choice names = choice("names", "Namen der Navira-Spieler", "Names of Navira players", "normal", "Wie sie sind", "As they are", "color", "In Logofarbe", "Logo color", "gradient", "Verlauf", "Gradient");
		private final Setting.Color second = color("second", "Zweite Farbe im Verlauf", "Second gradient color", "#B07CFF");
		private final Setting.Toggle show = toggle("show", "Anderen zeigen, dass ich Navira nutze", "Show others that I use Navira", true);

		Badge() {
			super("badge", Category.VISUALS, Icon.USER, true, "", T.of("Navira-Logo", "Navira Badge"), T.of("Zeigt, wer auch mit Navira spielt", "Shows who else plays with Navira"));
			this.previews = true;
			this.pictured = this.look;
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.badge = this.look.index;
				Hooks.badgeLetter = LETTER[this.look.index];
				Hooks.badgeColor = this.color.argb();
				Hooks.badgeAfter = this.place.is("after");
				Hooks.badgeTab = this.tab.on;
				Hooks.badgeName = this.tag.on;
				Hooks.badgeOwn = this.show.on;
				Hooks.badgeChat = this.chat.on;
				Hooks.badgeNames = this.names.index;
				Hooks.badgeSecond = this.second.argb();
			}
		}

		@Override
		void disabled() {
			Hooks.badge = -1;
			Hooks.badgeTab = Hooks.badgeName = Hooks.badgeOwn = Hooks.badgeChat = false;
			Link.players().stop();
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			// Das Design kann sich ändern, ohne dass diese Einstellungen es tun.
			Hooks.badgeColor = this.color.argb();

			// Allein in der eigenen Welt braucht es keine Verbindung.
			if (!Client.game().serverAddress().isEmpty()) {
				Link.players().watch(this.show.on);
			}
		}

		@Override
		void preview(Gfx gfx, float x, float y) {
			String[] names = { Client.game().playerName(), "Steve", "Alex" };

			for (int i = 0; i < names.length; i++) {
				int top = Math.round(y) - 25 + i * 17;
				Ui.fill(gfx, Math.round(x) - 125, top, 112, 16, 0x66000000);
				line(gfx, names[i], this.tab.on && (i == 2 || i == 0 && this.show.on), x - 120F, top + 8F, false);
			}

			line(gfx, "Alex", this.tag.on, x + 70F, y, true);

			if (!Link.KNOWS_PLAYERS) {
				Ui.center(gfx, T.t("Andere Spieler erkennt der Client nur mit NaviraCORE ab 1.1.0", "Other players are only recognized with NaviraCORE 1.1.0 or newer"), Type.SMALL, x, y + 36F, 300, Ui.WHITE);
			}
		}

		/** Das Logo, wie es gerade eingestellt ist. */
		void logo(Gfx gfx, int x, int y, int size) {
			badge(gfx, this.look.index, x, y, size);
		}

		@Override
		void picture(Gfx gfx, int index, int centerX, int centerY) {
			badge(gfx, index, centerX - 10, centerY - 10, 20);
		}

		private void badge(Gfx gfx, int index, int x, int y, int size) {
			int count = this.look.keys.length;
			gfx.part("textures/gui/badge.png", x, y, size, size, index * CELL, 0F, CELL, CELL, count * CELL, 2 * CELL, Ui.faded(this.color.argb()));

			if (LETTER[index]) {
				gfx.part("textures/gui/badge.png", x, y, size, size, index * CELL, CELL, CELL, CELL, count * CELL, 2 * CELL, Ui.faded(Hooks.letter(this.color.argb())));
			}
		}

		private void line(Gfx gfx, String name, boolean logo, float x, float middle, boolean plate) {
			Label label = Label.of(name, plate ? Type.HEAD : Type.NORMAL);
			int size = plate ? 12 : 9;
			int wide = label.width + (logo ? size + 3 : 0);
			float left = plate ? x - wide / 2F : x;

			if (plate) {
				Ui.fill(gfx, Math.round(left) - 4, Math.round(middle) - 9, wide + 8, 18, 0x66000000);
			}

			if (logo) {
				int at = Math.round(this.place.is("after") ? left + label.width + 3 : left);
				badge(gfx, this.look.index, at, Math.round(middle - size / 2F), size);
			}

			float start = logo && !this.place.is("after") ? left + size + 3 : left;

			if (!logo || this.names.index == 0) {
				label.left(gfx, start, middle, Ui.WHITE, false);
				return;
			}

			for (int i = 0; i < name.length(); i++) {
				Label letter = Label.of(name.substring(i, i + 1), plate ? Type.HEAD : Type.NORMAL);
				letter.left(gfx, start, middle, Hooks.blend(this.color.argb(), this.second.argb(), this.names.index == 1 ? 0F : (float) i / Math.max(1, name.length() - 1)), false);
				start += Label.of(name.substring(0, i + 1), letter.type).width - (i == 0 ? 0 : Label.of(name.substring(0, i), letter.type).width);
			}
		}
	}

	private static final class NoHurtCam extends Module {
		NoHurtCam() {
			super("nohurtcam", Category.VISUALS, Icon.EYE, false, "", T.of("Ruhige Kamera", "No Hurt Cam"), T.of("Kein Wackeln, wenn du Schaden nimmst", "No camera shake when you take damage"));
		}

		@Override
		void changed() {
			Hooks.noHurtCam = on();
		}

		@Override
		void disabled() {
			Hooks.noHurtCam = false;
		}
	}

	private static final class CleanHud extends Module {
		private final Setting.Toggle scoreboard = toggle("scoreboard", "Scoreboard ausblenden", "Hide scoreboard", true);
		private final Setting.Toggle boss = toggle("boss", "Bossleiste ausblenden", "Hide boss bar", false);

		CleanHud() {
			super("cleanhud", Category.VISUALS, Icon.LAYERS, false, "", T.of("Aufgeräumtes HUD", "Clean HUD"), T.of("Scoreboard und Bossleiste ausblenden", "Hide the scoreboard and boss bar"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.hideScoreboard = this.scoreboard.on;
				Hooks.hideBossBar = this.boss.on;
			}
		}

		@Override
		void disabled() {
			Hooks.hideScoreboard = Hooks.hideBossBar = false;
		}
	}

	private static final class CustomTime extends Module {
		private final Setting.Slider hour = slider("time", "Uhrzeit", "Time of day", 0, 95, 1, 48, quarter -> (quarter / 4 < 10 ? "0" : "") + quarter / 4 + ":" + (quarter % 4 == 0 ? "00" : quarter % 4 * 15));

		CustomTime() {
			super("time", Category.VISUALS, Icon.MOON, false, "", T.of("Tageszeit", "Custom Time"), T.of("Eigene Tageszeit, nur für dich", "Your own time of day, only for you"));
		}

		@Override
		void changed() {
			if (on()) {
				// 6 Uhr ist bei Minecraft der Tick 0.
				Hooks.time = (this.hour.number * 250L + 18000L) % 24000L;
			}
		}

		@Override
		void disabled() {
			Hooks.time = -1L;
		}
	}

	private static final class Weather extends Module {
		private final Setting.Choice weather = choice("weather", "Wetter", "Weather", "clear", "Klar", "Clear", "rain", "Regen", "Rain", "thunder", "Gewitter", "Thunder");

		Weather() {
			super("weather", Category.VISUALS, Icon.CLOUD, false, "", T.of("Wetter", "Custom Weather"), T.of("Eigenes Wetter, nur für dich", "Your own weather, only for you"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.rain = this.weather.is("clear") ? 0F : 1F;
				Hooks.thunder = this.weather.is("thunder") ? 1F : 0F;
			}
		}

		@Override
		void disabled() {
			Hooks.rain = Hooks.thunder = -1F;
		}
	}

	private static final class Particles extends Module {
		private final Setting.Slider amount = percent("amount", "Menge", "Amount", 0, 100, 50);
		private final Setting.Slider size = percent("size", "Größe", "Size", 50, 250, 100);

		Particles() {
			super("particles", Category.VISUALS, Icon.SPARKLES, false, "", T.of("Partikel", "Particle Customizer"), T.of("Menge und Größe der Partikel", "Amount and size of particles"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.particleAmount = this.amount.number / 100F;
				Hooks.particleSize = this.size.number / 100F;
			}
		}

		@Override
		void disabled() {
			Hooks.particleAmount = Hooks.particleSize = 1F;
		}
	}

	private static final class ItemPhysics extends Module {
		ItemPhysics() {
			super("itemphysics", Category.VISUALS, Icon.BOX, false, "", T.of("Item-Physik", "Item Physics"), T.of("Gegenstände liegen auf dem Boden, statt zu schweben", "Items lie on the ground instead of floating"));
		}

		@Override
		void enabled() {
			Hooks.itemPhysics = true;
		}

		@Override
		void disabled() {
			Hooks.itemPhysics = false;
		}
	}

	private static final class DamageTint extends Module implements Client.Overlay {
		private final Setting.Color color = color("color", "Farbe", "Color", "#FF5C5C");
		private final Setting.Slider strength = percent("strength", "Stärke", "Strength", 10, 100, 60);
		private final Setting.Toggle low = toggle("low", "Bei wenig Leben dauerhaft", "Permanent at low health", true);
		private float hurt;

		DamageTint() {
			super("damagetint", Category.VISUALS, Icon.FRAME, false, "", T.of("Schadensfarbe", "Damage Tint"), T.of("Färbt den Bildschirmrand, wenn du Schaden nimmst", "Colors the screen edge when you take damage"));
		}

		@Override
		boolean ticks() {
			return true;
		}

		@Override
		void tick() {
			float now = Client.game().hurtTime() / 10F;
			float health = Client.game().health();
			this.hurt = Math.max(Ease.clamp(now), this.low.on && health > 0F && health <= 6F ? 0.45F : 0F);
		}

		@Override
		public void overlay(Gfx gfx, int width, int height) {
			if (this.hurt > 0F) {
				Ui.image(gfx, "textures/gui/edge.png", 0, 0, width, height, Ui.alpha(this.color.argb(), this.hurt * this.strength.number / 100F));
			}
		}
	}

	private static final class Fog extends Module {
		private final Setting.Slider distance = slider("distance", "Sichtweite im Nebel", "Fog distance", 0, 200, 5, 0, value -> value == 0 ? T.t("Kein Nebel", "No fog") : value + " %");
		private final Setting.Toggle colored = toggle("colored", "Eigene Farbe", "Custom color", false);
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);

		Fog() {
			super("fog", Category.VISUALS, Icon.WAVES, false, "", T.of("Nebel", "Custom Fog"), T.of("Nebel entfernen, verschieben oder färben", "Remove, move or color the fog"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.fogDistance = this.distance.number / 100F;
				Hooks.fogColor = this.colored.on ? this.color.argb() : 0;
			}
		}

		@Override
		void disabled() {
			Hooks.fogDistance = 1F;
			Hooks.fogColor = 0;
		}
	}

	private static final class BlockOverlay extends Module {
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);
		private final Setting.Slider strength = percent("strength", "Deckkraft", "Opacity", 10, 100, 100);
		private final Setting.Slider width = slider("width", "Linienbreite", "Line width", 10, 50, 5, 20, value -> value / 10 + T.t(",", ".") + value % 10);

		BlockOverlay() {
			super("blockoverlay", Category.VISUALS, Icon.SCAN, false, "", T.of("Block-Markierung", "Block Overlay"), T.of("Rahmen um den anvisierten Block. Die Breite wirkt ab 1.21.11", "Outline of the targeted block. Width works from 1.21.11"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.blockOutline = Ui.alpha(this.color.argb(), this.strength.number / 100F);
				Hooks.blockOutlineWidth = this.width.number / 10F;
			}
		}

		@Override
		boolean ticks() {
			return true;
		}

		/** Die Farbe des Designs kann sich jederzeit ändern. */
		@Override
		void tick() {
			changed();
		}

		@Override
		void disabled() {
			Hooks.blockOutline = 0;
		}
	}

	private static final class Wings extends Module {
		private final Setting.Color color = color("color", "Farbe", "Color", Setting.Color.THEME);
		private final Setting.Slider speed = percent("speed", "Flügelschlag", "Flapping", 0, 300, 100);

		Wings() {
			super("wings", Category.VISUALS, Icon.FEATHER, false, "", T.of("Flügel", "Cosmetic Wings"), T.of("Flügel für deine Figur. Andere Spieler sehen sie nicht", "Wings for your character. Other players do not see them"));
		}

		@Override
		void changed() {
			if (on()) {
				Hooks.wings = this.color.argb();
				Hooks.wingsSpeed = this.speed.number / 100F;
			}
		}

		@Override
		void disabled() {
			Hooks.wings = 0;
		}
	}
}
