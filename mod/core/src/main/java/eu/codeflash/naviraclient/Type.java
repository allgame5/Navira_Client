package eu.codeflash.naviraclient;

/** Schriftgrößen. Die Grundlinie liegt bei jeder Größe gleich tief, deshalb die Mitte aus der Größe. */
public enum Type {
	TINY(6F), SMALL(7F), NORMAL(8.5F), HEAD(11F), TITLE(15F);

	public final String font = name().toLowerCase(java.util.Locale.ROOT);
	/** Abstand von der Oberkante zur Mitte der Großbuchstaben. */
	final float middle;

	Type(float size) {
		this.middle = 7F - 0.35F * size;
	}
}
