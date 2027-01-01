package eu.codeflash.naviraclient;

import java.util.Set;

/** Fertige Zusammenstellungen. Jede legt ihr eigenes Profil an, das bisherige bleibt unverändert. */
enum Presets {
	PVP(Icon.SWORDS, "PvP", "PvP", "Kampf im Blick", "Made for fights", "fps", "cps", "keystrokes", "armor", "potions", "ping", "combo", "reach", "target", "arrows", "totems", "hitcolor", "togglesprint", "lowhealth", "nohurtcam", "lowfire", "itemcooldown", "crosshair"),
	SURVIVAL(Icon.LEAF, "Survival", "Survival", "Welt und Vorräte", "World and supplies", "fps", "coordinates", "biome", "light", "worldtime", "armor", "durability", "potions", "hunger", "fullwarning", "toolwarning", "nightwarning", "blockinfo", "fullbright", "horse", "elytra"),
	BUILD(Icon.BOX, "Bauen", "Building", "Blöcke und Licht", "Blocks and light", "coordinates", "blockinfo", "light", "fullbright", "time", "weather", "blockoverlay", "helditem", "inventory", "direction", "rotation", "chunk"),
	MINIMAL(Icon.EYE, "Minimal", "Minimal", "Fast nichts im Bild", "Almost nothing on screen", "fps", "ping");

	/** Gehört immer dazu. */
	private static final Set<String> BASE = Set.of("zoom", "badge", "waypoints", "screenshots", "friendrequest", "friendcolors");

	final Icon icon;
	final T title, info;
	private final Set<String> modules;

	Presets(Icon icon, String german, String english, String infoGerman, String infoEnglish, String... modules) {
		this.icon = icon;
		this.title = T.of(german, english);
		this.info = T.of(infoGerman, infoEnglish);
		this.modules = Set.of(modules);
	}

	boolean active() {
		return Config.profile.equalsIgnoreCase(this.title.get());
	}

	/** {@code false}: Es gibt schon zu viele Profile. */
	boolean use() {
		String name = this.title.get();

		// Beim zweiten Mal gilt, was man an diesem Profil inzwischen geändert hat.
		if (Config.select(name)) {
			return true;
		}

		if (!Config.create(name)) {
			return false;
		}

		for (Module module : Client.MODULES) {
			module.switchTo(this.modules.contains(module.id) || BASE.contains(module.id));
		}

		Client.rebuild();
		Config.touch();
		return true;
	}
}
