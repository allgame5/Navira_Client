package eu.codeflash.naviraclient;

/** Schriftgrößen. Die Grundlinie liegt bei jeder Größe gleich tief, deshalb die Mitte aus der Größe. */
public enum Type {
	TINY(6F), SMALL(7F), NORMAL(8.5F), HEAD(11F), TITLE(15F),
	/** Die Schrift von Minecraft, für die Stile im Vanilla-Look. */
	PIXEL("minecraft:default", 3.5F);

	public final String font;
	/** Abstand von der Oberkante zur Mitte der Großbuchstaben. */
	final float middle;

	Type(float size) {
		this.font = name().toLowerCase(java.util.Locale.ROOT);
		this.middle = 7F - 0.35F * size;
	}

	Type(String font, float middle) {
		this.font = font;
		this.middle = middle;
	}
}
