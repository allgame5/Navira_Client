package eu.codeflash.naviraclient.mc;

import java.util.HashMap;
import java.util.Map;

//#if MC >= 12111
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif

/** Namen von Texturen und Gegenständen. Jeder wird nur einmal angelegt. */
final class Ids {
	//#if MC >= 12111
	private static final Map<String, Identifier> KNOWN = new HashMap<>();

	static Identifier of(String path) {
		return KNOWN.computeIfAbsent(path, key -> key.indexOf(':') < 0 ? Identifier.fromNamespaceAndPath("naviraclient", key) : parse(key));
	}

	/** {@code null}, wenn der Text kein gültiger Name ist. */
	static Identifier parse(String name) {
		return Identifier.tryParse(name);
	}
	//#else
	private static final Map<String, ResourceLocation> KNOWN = new HashMap<>();

	static ResourceLocation of(String path) {
		return KNOWN.computeIfAbsent(path, key -> key.indexOf(':') < 0 ? ResourceLocation.fromNamespaceAndPath("naviraclient", key) : parse(key));
	}

	/** {@code null}, wenn der Text kein gültiger Name ist. */
	static ResourceLocation parse(String name) {
		return ResourceLocation.tryParse(name);
	}
	//#endif

	private Ids() {
	}
}
