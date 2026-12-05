package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class BorealYtTextTest {
	@Test
	public void searchUrlEncodesTheQuery() {
		assertEquals("https://m.youtube.com/results?search_query=%C3%A7ay+%26+kahve",
				BorealYtText.searchUrl(" çay & kahve "));
	}

	@Test
	public void recentSearchesAreNewestFirstUniqueAndBounded() {
		String stored = "";
		for (int i = 0; i < 10; i++) stored = BorealYtText.addSearch(stored, "q" + i);
		stored = BorealYtText.addSearch(stored, "Q7");
		stored = BorealYtText.addSearch(stored, "  ");
		List<String> list = BorealYtText.searches(stored);
		assertEquals(BorealYtText.MAX_SEARCHES, list.size());
		assertEquals("Q7", list.get(0));
		assertEquals("q9", list.get(1));
		assertFalse(list.contains("q7"));
	}

	@Test
	public void onlySupportedSpeedsAreAccepted() {
		assertEquals(1.5f, BorealYtText.speed("1.5"), 0f);
		assertEquals(1f, BorealYtText.speed("16"), 0f);
		assertEquals(1f, BorealYtText.speed("fast"), 0f);
		assertEquals(1f, BorealYtText.speed(null), 0f);
		assertEquals("1×", BorealYtText.speedLabel(1f));
		assertEquals("1.25×", BorealYtText.speedLabel(1.25f));
	}

	@Test
	public void captionScriptNeverEmbedsAnUncheckedLanguage() {
		assertTrue(BorealYtScripts.setCaption("en", "tr").contains(
				"{languageCode:'en',translationLanguage:{languageCode:'tr'}}"));
		assertTrue(BorealYtScripts.setCaption("pt-BR", null).contains("{languageCode:'pt-BR'}"));
		String off = BorealYtScripts.setCaption("x'});alert(1)//", "tr");
		assertFalse(off.contains("alert"));
		assertTrue(off.contains("setOption('captions','track',{})"));
	}

	@Test
	public void playbackScriptCarriesTheSettings() {
		String script = BorealYtScripts.playback(false, true, 1.25f, "window.Fermata.event", 14);
		assertTrue(script.contains("})(false, true, 1.25);"));
		assertTrue(script.contains("window.Fermata.event(14, id)"));
	}
}
