package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Wake phrase rules, independent of the recognizer. The default phrase is "Kankam" ("hey
 * kankam"). Only that exact phrase wakes the assistant: "kanka", "kankacığım" or the name in
 * the middle of a sentence do not.
 */
public final class WakeWord {
	public static final String DEFAULT_NAME = "Kankam";
	public static final int SENSITIVITY_NORMAL = 0;
	public static final int SENSITIVITY_HIGH = 1;
	public static final int SENSITIVITY_VERY_HIGH = 2;
	private static final Locale TR = Locale.forLanguageTag("tr");
	private static final String UNKNOWN = "[unk]";
	/** Words close to "kankam". Listing them gives the recognizer somewhere else to put them. */
	private static final String[] DECOYS = {"kanka", "kankalar", "kankacığım", "kangal", "kanka mı",
			"bankam", "kalkan", "tamam", "hey"};

	/** One recognized word and the recognizer's confidence, 0..1. */
	public static final class Word {
		final String text;
		final double confidence;

		public Word(String text, double confidence) {
			this.text = text;
			this.confidence = confidence;
		}
	}

	private WakeWord() {
	}

	/** Turkish lower case, apostrophes joined ("Kanka'm" → "kankam"), punctuation removed. */
	public static String normalize(@Nullable String text) {
		if (text == null) return "";
		return Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(TR)
				.replaceAll("['’`´]", "")
				.replaceAll("[^\\p{L}\\p{Nd}\\[\\]]+", " ").trim();
	}

	/** The configured name, or the default when it is blank, too short or too long to be safe. */
	public static String name(@Nullable String configured) {
		String n = normalize(configured).replaceAll("[\\[\\]]", "").trim();
		if ((n.length() < 3) || (n.length() > 24) || (n.split(" ").length > 2)) {
			return normalize(DEFAULT_NAME);
		}
		return n;
	}

	/** Vosk grammar (a JSON array of phrases) limited to the wake phrase, decoys and "unknown". */
	public static String grammar(String configured) {
		String name = name(configured);
		Set<String> phrases = new LinkedHashSet<>();
		phrases.add(name);
		phrases.add("hey " + name);
		for (String d : DECOYS) if (!d.equals(name)) phrases.add(d);
		phrases.add(UNKNOWN);
		StringBuilder b = new StringBuilder("[");
		for (String p : phrases) {
			if (b.length() > 1) b.append(',');
			b.append('"').append(p).append('"');
		}
		return b.append(']').toString();
	}

	static double threshold(int sensitivity) {
		return switch (sensitivity) {
			case SENSITIVITY_VERY_HIGH -> 0.55;
			case SENSITIVITY_HIGH -> 0.75;
			default -> 0.90;
		};
	}

	/** Whether one finished utterance is the wake phrase, said on its own. */
	public static boolean accepts(List<Word> words, String configured, int sensitivity) {
		List<Word> w = new ArrayList<>(words);
		// Only the most sensitive level tolerates unrecognized sound before the phrase.
		if (sensitivity == SENSITIVITY_VERY_HIGH) {
			while (!w.isEmpty() && UNKNOWN.equals(w.get(0).text)) w.remove(0);
		}
		if (w.isEmpty()) return false;
		if ((w.size() > 1) && "hey".equals(w.get(0).text)) w.remove(0);
		String[] name = name(configured).split(" ");
		if (w.size() != name.length) return false;
		double min = threshold(sensitivity);
		for (int i = 0; i < name.length; i++) {
			Word word = w.get(i);
			if (!name[i].equals(normalize(word.text)) || (word.confidence < min)) return false;
		}
		return true;
	}

	/**
	 * Removes a leading wake phrase from a spoken or typed command: "Hey Kanka'm, radyo aç" →
	 * "radyo aç". Returns "" when only the phrase was said, the input when it does not start so.
	 */
	public static String strip(String command, String configured) {
		String[] raw = command.trim().split("\\s+");
		String[] name = name(configured).split(" ");
		int i = 0;
		if ((raw.length > name.length) && "hey".equals(normalize(raw[0]))) i = 1;
		if (raw.length < i + name.length) return command;
		for (String part : name) if (!part.equals(normalize(raw[i++]))) return command;
		StringBuilder b = new StringBuilder();
		for (; i < raw.length; i++) {
			if (b.length() != 0) b.append(' ');
			b.append(raw[i]);
		}
		return b.toString();
	}
}
