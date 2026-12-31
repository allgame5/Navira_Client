package eu.codeflash.naviraclient;

import java.util.function.Consumer;

/** Einzeiliges Textfeld. */
final class Field {
	final String hint;
	private final int limit;
	private final Consumer<String> changed;
	private String text;
	private int cursor;
	private boolean all;

	Field(String text, String hint, int limit, Consumer<String> changed) {
		this.text = text;
		this.hint = hint;
		this.limit = limit;
		this.changed = changed;
		this.cursor = text.length();
	}

	String text() {
		return this.text;
	}

	void set(String text) {
		this.text = text.length() > this.limit ? text.substring(0, this.limit) : text;
		this.cursor = this.text.length();
		this.all = false;
	}

	private void change(String text, int cursor) {
		this.text = text;
		this.cursor = cursor;
		this.all = false;

		if (this.changed != null) {
			this.changed.accept(text);
		}
	}

	void typed(String input) {
		String clean = input.replaceAll("[\\p{Cntrl}§]", "");

		if (clean.isEmpty()) {
			return;
		}

		if (this.all) {
			this.text = "";
			this.cursor = 0;
		}

		int room = this.limit - this.text.length();
		clean = clean.length() > room ? clean.substring(0, Math.max(0, room)) : clean;
		change(this.text.substring(0, this.cursor) + clean + this.text.substring(this.cursor), this.cursor + clean.length());
	}

	/** {@code true}: Die Taste gehört zum Textfeld. */
	boolean key(String key, boolean control) {
		switch (key) {
			case "key.keyboard.backspace" -> {
				if (this.all || control) {
					change(this.all ? "" : this.text.substring(this.cursor), 0);
				} else if (this.cursor > 0) {
					change(this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor), this.cursor - 1);
				}
			}
			case "key.keyboard.delete" -> {
				if (this.all) {
					change("", 0);
				} else if (this.cursor < this.text.length()) {
					change(this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1), this.cursor);
				}
			}
			case "key.keyboard.left" -> move(Math.max(0, this.cursor - 1));
			case "key.keyboard.right" -> move(Math.min(this.text.length(), this.cursor + 1));
			case "key.keyboard.home" -> move(0);
			case "key.keyboard.end" -> move(this.text.length());
			case "key.keyboard.v" -> {
				if (control) {
					typed(Client.game().clipboard());
				}
			}
			case "key.keyboard.c" -> {
				if (control) {
					Client.game().setClipboard(this.text);
				}
			}
			case "key.keyboard.a" -> this.all = control && !this.text.isEmpty();
			default -> {
				return !key.equals("key.keyboard.escape") && !key.equals("key.keyboard.enter") && !key.equals("key.keyboard.keypad.enter") && !key.equals("key.keyboard.tab");
			}
		}

		return true;
	}

	private void move(int cursor) {
		this.cursor = cursor;
		this.all = false;
	}

	void paint(Gfx gfx, int x, int y, int width, int height, boolean focused, boolean hovered) {
		Ui.sprite(gfx, focused || hovered ? "field_hover" : "field", x, y, width, height);
		int space = width - 12;
		float middle = y + height / 2F;

		if (this.text.isEmpty() && !focused) {
			Ui.left(gfx, this.hint, Type.SMALL, x + 6, middle, space, Ui.OFF);
			return;
		}

		// Lange Texte: Nur das Ende rund um die Schreibmarke zeigen.
		int start = 0;

		while (start < this.cursor && Label.of(this.text.substring(start, this.cursor), Type.SMALL).width > space - 4) {
			start++;
		}

		int end = this.text.length();

		while (end > this.cursor && Label.of(this.text.substring(start, end), Type.SMALL).width > space) {
			end--;
		}

		Label shown = Label.of(this.text.substring(start, end), Type.SMALL);

		if (this.all && focused) {
			Ui.fill(gfx, x + 5, y + 3, shown.width + 2, height - 6, Ui.alpha(Theme.current().accent, 0.7F));
		}

		shown.left(gfx, x + 6, middle, Ui.INK, false);

		if (focused && System.nanoTime() / 500_000_000L % 2L == 0L) {
			Ui.fill(gfx, x + 6 + Label.of(this.text.substring(start, this.cursor), Type.SMALL).width, y + height / 2 - 4, 1, 8, Ui.INK);
		}
	}
}
