package eu.codeflash.naviraclient;

import java.util.List;

/** Änderungen am Aussehen der Welt. Sie setzen nur Werte in {@link Hooks}, gezeichnet wird im Adapter. */
final class VisualModules {
	private VisualModules() {
	}

	static void add(List<Module> modules) {
		modules.add(new Fullbright());
		modules.add(new Nametags());
		modules.add(new CustomTime());
		modules.add(new Weather());
		modules.add(new Particles());
		modules.add(new ItemPhysics());
		modules.add(new DamageTint());
		modules.add(new Fog());
		modules.add(new BlockOverlay());
		modules.add(new Wings());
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
