package eu.codeflash.naviraclient;

import java.util.ArrayDeque;

/** Kurze Hinweise oben rechts. */
final class Notifications {
	private static final int MAX = 4;
	private static final int TICKS = 60;
	private static final float SLIDE = 0.22F;

	private static final class Note {
		Icon icon;
		String title, text;
		int argb, left;
		long since;
	}

	private static final ArrayDeque<Note> NOTES = new ArrayDeque<>();

	private Notifications() {
	}

	static void show(Icon icon, String title, String text, int argb) {
		if (!Config.notifications) {
			return;
		}

		// Derselbe Hinweis noch einmal, etwa beim schnellen Umschalten: ersetzen statt stapeln.
		NOTES.removeIf(note -> note.title.equals(title));

		while (NOTES.size() >= MAX) {
			NOTES.removeFirst();
		}

		Note note = new Note();
		note.icon = icon;
		note.title = title;
		note.text = text;
		note.argb = argb;
		note.left = TICKS;
		note.since = System.nanoTime();
		NOTES.add(note);
	}

	static void toggled(Module module) {
		show(module.icon, module.name.get(), module.on() ? T.t("Eingeschaltet", "Enabled") : T.t("Ausgeschaltet", "Disabled"), module.on() ? Theme.current().bright : Ui.MUTED);
	}

	static void tick() {
		if (!NOTES.isEmpty()) {
			for (Note note : NOTES) {
				note.left--;
			}

			NOTES.removeIf(note -> note.left <= 0);
		}
	}

	static void paint(Gfx gfx, int width) {
		if (NOTES.isEmpty()) {
			return;
		}

		int y = 6;

		for (Note note : NOTES) {
			float in = Config.animations ? Ease.out((System.nanoTime() - note.since) / 1.0E9F / SLIDE) : 1F;
			float out = Config.animations ? Ease.smooth(note.left / 6F) : 1F;
			Label title = Label.of(note.title, Type.NORMAL);
			Label text = Label.of(note.text, Type.SMALL);
			int wide = Math.min(180, Math.max(title.width, text.width) + 36);
			Ui.fade = in * out;
			gfx.push(width - 6 - wide + (1F - in) * 24F, y, 1F);
			Ui.sprite(gfx, "hud", 0, 0, wide, 28);
			note.icon.paint(gfx, 9, 8, 12, note.argb);
			title.left(gfx, 28, 10F, wide - 34, Ui.INK);
			text.left(gfx, 28, 20F, wide - 34, Ui.MUTED);
			gfx.pop();
			y += Math.round(31F * out);
		}

		Ui.fade = 1F;
	}
}
