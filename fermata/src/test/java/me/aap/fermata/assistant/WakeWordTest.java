package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import me.aap.fermata.ui.voice.VoiceIntent;
import me.aap.fermata.ui.voice.VoiceIntentParser;

public class WakeWordTest {
	private static List<WakeWord.Word> heard(double confidence, String text) {
		List<WakeWord.Word> words = new ArrayList<>();
		for (String w : text.split(" ")) words.add(new WakeWord.Word(w, confidence));
		return words;
	}

	private static boolean accepts(String text, double confidence, int sensitivity) {
		return WakeWord.accepts(heard(confidence, text), WakeWord.DEFAULT_NAME, sensitivity);
	}

	@Test
	public void onlyThePhraseOnItsOwnWakes() {
		assertTrue(accepts("kankam", 1, WakeWord.SENSITIVITY_NORMAL));
		assertTrue(accepts("hey kankam", 1, WakeWord.SENSITIVITY_NORMAL));
		for (String other : new String[]{"kanka", "kankalar", "kankacığım", "kangal", "kanka mı",
				"bankam", "hey", "kankam kanka", "benim kankam", "kankam geldi", "[unk] kankam", "[unk]"}) {
			assertFalse(other, accepts(other, 1, WakeWord.SENSITIVITY_NORMAL));
		}
		assertFalse(WakeWord.accepts(List.of(), "Kankam", WakeWord.SENSITIVITY_VERY_HIGH));
	}

	@Test
	public void sensitivityMovesTheConfidenceLimit() {
		assertFalse(accepts("kankam", 0.8, WakeWord.SENSITIVITY_NORMAL));
		assertTrue(accepts("kankam", 0.8, WakeWord.SENSITIVITY_HIGH));
		assertFalse(accepts("kankam", 0.6, WakeWord.SENSITIVITY_HIGH));
		assertTrue(accepts("[unk] kankam", 0.6, WakeWord.SENSITIVITY_VERY_HIGH));
		assertFalse(accepts("kanka", 1, WakeWord.SENSITIVITY_VERY_HIGH));
	}

	@Test
	public void spellingVariantsAndBadNames() {
		assertEquals("kankam", WakeWord.normalize("Kanka'm!"));
		assertEquals("kankam", WakeWord.normalize("KANKA’M"));
		assertEquals("kankam", WakeWord.name(""));
		assertEquals("kankam", WakeWord.name("ab"));
		assertEquals("kankam", WakeWord.name("\"]"));
		assertEquals("ışık", WakeWord.name("IŞIK"));
	}

	@Test
	public void grammarHoldsThePhraseDecoysAndUnknown() {
		String g = WakeWord.grammar("Kankam");
		assertTrue(g.startsWith("[\"kankam\",\"hey kankam\""));
		assertTrue(g.contains("\"kanka\""));
		assertTrue(g.endsWith("\"[unk]\"]"));
	}

	@Test
	public void leadingPhraseIsRemovedFromCommands() {
		assertEquals("radyo aç", WakeWord.strip("Hey Kanka'm radyo aç", "Kankam"));
		assertEquals("radyo aç", WakeWord.strip("Kankam, radyo aç", "Kankam"));
		assertEquals("", WakeWord.strip("kankam", "Kankam"));
		assertEquals("kanka radyo aç", WakeWord.strip("kanka radyo aç", "Kankam"));
		assertEquals("kankamı ara", WakeWord.strip("kankamı ara", "Kankam"));
	}

	@Test
	public void commandGrammarIgnoresKankam() {
		Locale tr = Locale.forLanguageTag("tr");
		for (String phrase : new String[]{"kankam radyo aç", "hey kanka'm radyo aç"}) {
			VoiceIntent i = VoiceIntentParser.parse(phrase, tr);
			VoiceIntent plain = VoiceIntentParser.parse("radyo aç", tr);
			assertEquals(phrase, plain.getKind(), i.getKind());
			assertEquals(phrase, plain.getAddon(), i.getAddon());
			assertEquals(phrase, plain.getQuery(), i.getQuery());
		}
	}
}
