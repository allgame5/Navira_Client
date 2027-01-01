package eu.codeflash.naviraclient;

/** Symbole in textures/gui/icons.png, in dieser Reihenfolge zeilenweise in einem Raster. Erzeugt von tools/icons.py. */
public enum Icon {
	GAUGE, MOUSE, KEYBOARD, SHIELD, FLASK, PIN, WIFI, ZAP,
	CLOCK, COMPASS, CPU, HAMMER, DROP, FLAME, HEART, CROSSHAIR,
	RULER, TIMER, VOLUME, TARGET, SKULL, BOW, SUN, TAG,
	MOON, CLOUD, SPARKLES, BOX, FRAME, WAVES, SCAN, FEATHER,
	MESSAGE, REFRESH, FLAG, CHAT, TYPE, CAMERA, ALERT, ZOOM,
	ROTATE, LAYERS, SEARCH, SLIDERS, PALETTE, USER, BACK, PLUS,
	TRASH, COPY, PASTE, MOVE, CHECK, CLOSE, MONITOR, SWORDS,
	FOLDER, EYE, TERMINAL, DOT, OPEN, UNDO, TOOL, BELL,
	NEXT, LEAF, GLOBE, USERS, TOTEM, GRID, BULB, APPLE,
	STAR, RUN, DOWN;

	private static final int COLUMNS = 8;
	private static final int ROWS = (values().length + COLUMNS - 1) / COLUMNS;

	void paint(Gfx gfx, int x, int y, int size, int argb) {
		int color = Ui.faded(argb);

		if (color >>> 24 > 1) {
			gfx.part("textures/gui/icons.png", x, y, size, size, ordinal() % COLUMNS * size, ordinal() / COLUMNS * size, size, size, COLUMNS * size, ROWS * size, color);
		}
	}
}
