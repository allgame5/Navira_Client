package eu.codeflash.naviraclient;

/** Eine Oberfläche, die der Adapter als Bildschirm zeigt. Koordinaten in GUI-Einheiten. */
public interface View {
	void frame(Gfx gfx, float mouseX, float mouseY);

	/** {@code button}: 0 links, 1 rechts, sonst weitere Maustasten. */
	void click(float x, float y, int button);

	void release();

	void scroll(float x, float y, float amount);

	/** Taste nach Namen, etwa „key.keyboard.escape“. {@code true}: schon verarbeitet. */
	boolean key(String key, boolean control);

	void typed(String text);

	void closed();
}
