package eu.codeflash.naviraclient;

/** Verläufe für Bewegungen, alle von 0 bis 1. */
final class Ease {
	private Ease() {
	}

	static float clamp(float value) {
		return Math.max(0F, Math.min(1F, value));
	}

	static float out(float value) {
		float rest = 1F - clamp(value);
		return 1F - rest * rest * rest * rest;
	}

	static float smooth(float value) {
		float t = clamp(value);
		return t * t * (3F - 2F * t);
	}
}
