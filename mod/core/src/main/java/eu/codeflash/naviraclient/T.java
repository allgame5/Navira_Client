package eu.codeflash.naviraclient;

/** Text auf Deutsch und Englisch. Welcher gilt, entscheidet die Sprache von Minecraft. */
public record T(String german, String english) {
	private static boolean useGerman = true;

	static void language(boolean german) {
		useGerman = german;
	}

	public static T of(String german, String english) {
		return new T(german, english);
	}

	public static T same(String text) {
		return new T(text, text);
	}

	public static String t(String german, String english) {
		return useGerman ? german : english;
	}

	public String get() {
		return useGerman ? this.german : this.english;
	}

	@Override
	public String toString() {
		return get();
	}
}
