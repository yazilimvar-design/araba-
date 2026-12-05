package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import me.aap.utils.function.Supplier;
import me.aap.utils.pref.PreferenceStore.Pref;

/** Frequent places: home, work, gym and the user's own, handed to the maps app by address. */
public final class CarPlaces {
	public static final String HOME = "ev";
	public static final String WORK = "iş";
	public static final String GYM = "spor salonu";
	private static final Pref<Supplier<String>> OTHERS =
			Pref.s("ASSISTANT_PLACES", "").withInheritance(false);
	private static final String GO = "(?:na|ne|ya|ye|a|e)? (?:git|gidelim|götür|götür beni|sür|" +
			"yol tarifi(?: ver| al| aç)?|navigasyon(?: başlat| aç)?)$";

	private CarPlaces() {
	}

	/** Name to address, the three fixed places first; an address is empty until saved. */
	public static Map<String, String> all() {
		Map<String, String> places = new LinkedHashMap<>();
		places.put(HOME, CarMemory.get(CarMemory.HOME));
		places.put(WORK, CarMemory.get(CarMemory.WORK));
		places.put(GYM, "");
		places.putAll(decode(CarMemory.get(OTHERS)));
		return places;
	}

	/** An empty address forgets the place. */
	public static void save(String name, String address) {
		String key = WakeWord.normalize(name);
		if (key.isEmpty()) return;
		if (HOME.equals(key)) CarMemory.set(CarMemory.HOME, address.trim());
		else if (WORK.equals(key)) CarMemory.set(CarMemory.WORK, address.trim());
		else CarMemory.set(OTHERS, update(CarMemory.get(OTHERS), key, address));
	}

	static Map<String, String> decode(String stored) {
		Map<String, String> map = new LinkedHashMap<>();
		for (String line : stored.split("\n")) {
			String[] p = line.split("\t", 2);
			if ((p.length == 2) && !p[0].isBlank() && !p[1].isBlank()) map.put(p[0], p[1].trim());
		}
		return map;
	}

	static String update(String stored, String name, String address) {
		Map<String, String> map = decode(stored);
		String value = address.replaceAll("[\t\n]", " ").trim();
		if (value.isEmpty()) map.remove(name);
		else map.put(name, value);
		List<String> lines = new ArrayList<>();
		map.forEach((k, v) -> lines.add(k + '\t' + v));
		return String.join("\n", lines);
	}

	/** The saved place a phrase asks to drive to, such as "spor salonuna git". */
	@Nullable
	public static String match(String phrase, Iterable<String> names) {
		String t = CarCommand.clean(phrase).replaceFirst("^beni ", "");
		for (String name : names) {
			if (Pattern.matches(Pattern.quote(name) + GO, t)) return name;
		}
		return null;
	}
}
