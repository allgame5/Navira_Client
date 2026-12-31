package eu.codeflash.naviraclient;

/** Die wenigen Zeichenbefehle, die die Mod braucht. Der Adapter jeder Minecraft-Version setzt sie um. */
public interface Gfx {
	void fill(int x1, int y1, int x2, int y2, int argb);

	/** Ausschnitt einer Textur, weich skaliert. {@code path}: Datei unter assets, „minecraft:…“ oder eine hochgeladene Textur. */
	void part(String path, int x, int y, int width, int height, float u, float v, int partWidth, int partHeight, int textureWidth, int textureHeight, int argb);

	/** {@code text} kommt von {@link Game#text}. */
	void text(Object text, float x, float y, float scale, int argb, boolean shadow);

	/** Gegenstand aus einem Platz des Spielers, siehe {@link Game#HEAD}. */
	void item(int slot, int x, int y, boolean decorations);

	/** Gegenstand nach seiner ID, etwa „minecraft:arrow“. */
	void item(String id, int x, int y);

	/** Verschiebt und vergrößert alles bis {@link #pop}. */
	void push(float x, float y, float scale);

	void pop();

	/** Begrenzt das Zeichnen auf eine Fläche in GUI-Einheiten, unabhängig von {@link #push}. */
	void clip(int x1, int y1, int x2, int y2);

	void unclip();
}
