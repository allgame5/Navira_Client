package eu.codeflash.naviraclient;

/** Misst am Zeitsignal, das jeder Server alle 20 Ticks schickt, wie schnell er läuft. */
final class ServerClock {
	private static final int SIZE = 10;
	private static final long[] TIMES = new long[SIZE];
	private static int count;

	private ServerClock() {
	}

	static void reset() {
		count = 0;
	}

	static void signal() {
		TIMES[count++ % SIZE] = System.nanoTime();
	}

	/** Ticks je Sekunde, negativ solange noch nichts gemessen ist. */
	static double tps() {
		if (count < 3) {
			return -1.0;
		}

		int known = Math.min(SIZE, count);
		long last = TIMES[(count - 1) % SIZE];
		long first = TIMES[(count - known) % SIZE];
		// Kommt gar nichts mehr an, sinkt der Wert sofort und nicht erst mit dem nächsten Signal.
		double seconds = (last - first) / 1.0E9;
		double average = seconds / (known - 1);
		double waiting = silent();
		return Math.min(20.0, 20.0 / Math.max(0.001, Math.max(average, waiting > average * 1.5 ? waiting : 0.0)));
	}

	/** Sekunden seit dem letzten Signal. */
	static double silent() {
		return count == 0 ? 0.0 : (System.nanoTime() - TIMES[(count - 1) % SIZE]) / 1.0E9;
	}
}
