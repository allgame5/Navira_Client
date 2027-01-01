package eu.codeflash.naviraclient;

/** Rechnet einfache Aufgaben mit + - * / ( ) und Komma oder Punkt aus. „s“ steht für einen Stapel, also 64. */
final class Calculator {
	private final String text;
	private int at;

	private Calculator(String text) {
		this.text = text;
	}

	static String solve(String task) {
		try {
			Calculator calculator = new Calculator(task.replaceAll("\\s", "").replace(',', '.').replace('x', '*').replace(':', '/'));
			double value = calculator.sum();

			if (calculator.text.isEmpty() || calculator.at < calculator.text.length() || Double.isNaN(value) || Double.isInfinite(value)) {
				return "?";
			}

			String plain = value == Math.rint(value) && Math.abs(value) < 1.0E15 ? String.valueOf((long) value) : HudModules.decimal(value, 2);
			return value > 64.0 && value == Math.rint(value) && value < 1.0E9 ? plain + T.t("  (", "  (") + (long) value / 64 + T.t(" Stapel + ", " stacks + ") + (long) value % 64 + ")" : plain;
		} catch (RuntimeException e) {
			return "?";
		}
	}

	private char next() {
		return this.at < this.text.length() ? this.text.charAt(this.at) : 0;
	}

	private double sum() {
		double value = product();

		while (next() == '+' || next() == '-') {
			value = this.text.charAt(this.at++) == '+' ? value + product() : value - product();
		}

		return value;
	}

	private double product() {
		double value = number();

		while (next() == '*' || next() == '/') {
			value = this.text.charAt(this.at++) == '*' ? value * number() : value / number();
		}

		return value;
	}

	private double number() {
		if (next() == '-') {
			this.at++;
			return -number();
		}

		if (next() == '(') {
			this.at++;
			double value = sum();

			if (next() != ')') {
				throw new IllegalArgumentException("Klammer fehlt");
			}

			this.at++;
			return value;
		}

		int start = this.at;

		while (Character.isDigit(next()) || next() == '.') {
			this.at++;
		}

		double value = Double.parseDouble(this.text.substring(start, this.at));

		if (next() == 's') {
			this.at++;
			value *= 64.0;
		}

		return value;
	}
}
