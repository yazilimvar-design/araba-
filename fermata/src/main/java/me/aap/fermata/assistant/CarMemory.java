package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import me.aap.utils.function.Supplier;
import me.aap.utils.pref.PreferenceStore;
import me.aap.utils.pref.PreferenceStore.Pref;

/** Small things the assistant remembers on this device: places, parking, notes, numbers. */
public final class CarMemory {
	public static final Pref<Supplier<String>> HOME =
			Pref.s("ASSISTANT_HOME", "").withInheritance(false);
	public static final Pref<Supplier<String>> WORK =
			Pref.s("ASSISTANT_WORK", "").withInheritance(false);
	public static final Pref<Supplier<String>> CITY =
			Pref.s("ASSISTANT_CITY", "").withInheritance(false);
	public static final Pref<Supplier<String>> PARKING =
			Pref.s("ASSISTANT_PARKING", "").withInheritance(false);
	private static final Pref<Supplier<String>> NOTES =
			Pref.s("ASSISTANT_NOTES", "").withInheritance(false);
	private static final Pref<Supplier<String>> CONTACTS =
			Pref.s("ASSISTANT_CONTACTS", "").withInheritance(false);
	private static final int MAX_LINES = 30;

	private CarMemory() {
	}

	public static String get(Pref<Supplier<String>> pref) {
		return AssistantPrefs.store().getStringPref(pref).trim();
	}

	public static void set(Pref<Supplier<String>> pref, String value) {
		AssistantPrefs.store().applyStringPref(pref, value);
	}

	public static List<String> notes() {
		return lines(get(NOTES));
	}

	public static void addNote(String note) {
		set(NOTES, add(get(NOTES), note));
	}

	public static void clearNotes() {
		set(NOTES, "");
	}

	public static void saveContact(String name, String phone) {
		PreferenceStore s = AssistantPrefs.store();
		StringBuilder others = new StringBuilder();
		for (String line : lines(s.getStringPref(CONTACTS))) {
			if (!line.startsWith(name + '\t')) others.append(line).append('\n');
		}
		set(CONTACTS, add(others.toString(), name + '\t' + phone));
	}

	@Nullable
	public static String phone(String name) {
		return find(get(CONTACTS), name);
	}

	/** Appends one line, dropping the oldest ones beyond the limit. */
	static String add(String stored, String line) {
		List<String> all = lines(stored);
		all.add(line.replace('\n', ' ').trim());
		while (all.size() > MAX_LINES) all.remove(0);
		return String.join("\n", all);
	}

	static List<String> lines(String stored) {
		List<String> list = new ArrayList<>();
		for (String line : stored.split("\n")) if (!line.isBlank()) list.add(line.trim());
		return list;
	}

	/** Looks a spoken name up, also without its accusative ending ("annemi" → "annem"). */
	@Nullable
	static String find(String contacts, String spoken) {
		String bare = spoken.replaceAll("(?<=\\S{2})(?:y[ıiuü]|[ıiuü])$", "");
		for (String line : lines(contacts)) {
			String[] c = line.split("\t", 2);
			if ((c.length == 2) && (c[0].equals(spoken) || c[0].equals(bare))) return c[1];
		}
		return null;
	}
}
