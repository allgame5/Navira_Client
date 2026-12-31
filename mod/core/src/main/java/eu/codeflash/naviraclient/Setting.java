package eu.codeflash.naviraclient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Eine Einstellung einer Funktion: Anzeige, Wert und wie er gespeichert wird. */
public abstract class Setting {
	final String key;
	final T name;

	Setting(String key, String german, String english) {
		this.key = key;
		this.name = T.of(german, english);
	}

	/** Wert zum Speichern: Boolean, Integer oder String. */
	abstract Object value();

	abstract void load(Config.Reader from, String key);

	abstract void reset();

	abstract boolean isDefault();

	static final class Toggle extends Setting {
		final boolean initial;
		boolean on;

		Toggle(String key, String german, String english, boolean initial) {
			super(key, german, english);
			this.initial = this.on = initial;
		}

		@Override
		Object value() {
			return this.on;
		}

		@Override
		void load(Config.Reader from, String key) {
			this.on = from.flag(key, this.initial);
		}

		@Override
		void reset() {
			this.on = this.initial;
		}

		@Override
		boolean isDefault() {
			return this.on == this.initial;
		}
	}

	/** Ganze Zahl zwischen {@code min} und {@code max}. */
	static final class Slider extends Setting {
		final int min, max, step, initial;
		final IntFunction<String> format;
		int number;

		Slider(String key, String german, String english, int min, int max, int step, int initial, IntFunction<String> format) {
			super(key, german, english);
			this.min = min;
			this.max = max;
			this.step = step;
			this.initial = this.number = initial;
			this.format = format;
		}

		void set(int value) {
			int stepped = this.min + Math.round((value - this.min) / (float) this.step) * this.step;
			this.number = Math.max(this.min, Math.min(this.max, stepped));
		}

		@Override
		Object value() {
			return this.number;
		}

		@Override
		void load(Config.Reader from, String key) {
			this.number = Math.max(this.min, Math.min(this.max, from.number(key, this.initial)));
		}

		@Override
		void reset() {
			this.number = this.initial;
		}

		@Override
		boolean isDefault() {
			return this.number == this.initial;
		}
	}

	/** Auswahl aus wenigen Möglichkeiten. Gespeichert wird der Schlüssel, nicht die Nummer. */
	static final class Choice extends Setting {
		final String[] keys;
		final T[] names;
		int index;

		/** {@code options}: Schlüssel, deutsch, englisch, Schlüssel, … Die erste Möglichkeit gilt anfangs. */
		Choice(String key, String german, String english, String... options) {
			super(key, german, english);
			this.keys = new String[options.length / 3];
			this.names = new T[options.length / 3];

			for (int i = 0; i < this.keys.length; i++) {
				this.keys[i] = options[3 * i];
				this.names[i] = T.of(options[3 * i + 1], options[3 * i + 2]);
			}
		}

		boolean is(String key) {
			return this.keys[this.index].equals(key);
		}

		@Override
		Object value() {
			return this.keys[this.index];
		}

		@Override
		void load(Config.Reader from, String key) {
			this.index = Math.max(0, java.util.Arrays.asList(this.keys).indexOf(from.text(key, this.keys[0])));
		}

		@Override
		void reset() {
			this.index = 0;
		}

		@Override
		boolean isDefault() {
			return this.index == 0;
		}
	}

	/** Farbe als „#RRGGBB“ oder „theme“ für die Farbe des Designs. */
	static final class Color extends Setting {
		static final String THEME = "theme";
		static final String[] SWATCHES = { THEME, "#FFFFFF", "#FF5C5C", "#FF9F43", "#FFD93D", "#58D39B", "#3DD6E8", "#5B93FF", "#B07CFF", "#FF7AC6", "#101318" };

		final String initial;
		private String text;
		private int fixed;

		Color(String key, String german, String english, String initial) {
			super(key, german, english);
			this.initial = initial;
			set(initial);
		}

		/** {@code false}: keine gültige Farbe, es bleibt die alte. */
		boolean set(String value) {
			if (THEME.equals(value)) {
				this.text = value;
				return true;
			}

			if (!value.matches("#[0-9a-fA-F]{6}")) {
				return false;
			}

			this.text = value.toUpperCase(java.util.Locale.ROOT);
			this.fixed = 0xFF000000 | Integer.parseInt(value.substring(1), 16);
			return true;
		}

		int argb() {
			return THEME.equals(this.text) ? Theme.current().bright : this.fixed;
		}

		@Override
		String value() {
			return this.text;
		}

		@Override
		void load(Config.Reader from, String key) {
			if (!set(from.text(key, this.initial))) {
				set(this.initial);
			}
		}

		@Override
		void reset() {
			set(this.initial);
		}

		@Override
		boolean isDefault() {
			return this.text.equalsIgnoreCase(this.initial);
		}
	}

	static final class Text extends Setting {
		final String initial;
		final int limit;
		String text;

		Text(String key, String german, String english, String initial, int limit) {
			super(key, german, english);
			this.initial = this.text = initial;
			this.limit = limit;
		}

		@Override
		Object value() {
			return this.text;
		}

		@Override
		void load(Config.Reader from, String key) {
			String value = from.text(key, this.initial);
			this.text = value.length() > this.limit ? value.substring(0, this.limit) : value;
		}

		@Override
		void reset() {
			this.text = this.initial;
		}

		@Override
		boolean isDefault() {
			return this.text.equals(this.initial);
		}
	}

	/** Taste nach Namen, leer ohne Belegung. */
	static final class Key extends Setting {
		final String initial;
		String bound;

		Key(String key, String german, String english, String initial) {
			super(key, german, english);
			this.initial = this.bound = initial;
		}

		@Override
		Object value() {
			return this.bound;
		}

		@Override
		void load(Config.Reader from, String key) {
			this.bound = from.text(key, this.initial);
		}

		@Override
		void reset() {
			this.bound = this.initial;
		}

		@Override
		boolean isDefault() {
			return this.bound.equals(this.initial);
		}
	}

	static List<Setting> none() {
		return new ArrayList<>();
	}
}
