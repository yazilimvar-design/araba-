package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class BorealYtQualityTest {
	private static final List<String> OFFER = List.of("hd2160", "hd1440", "hd1080", "hd720", "large");

	@Test
	public void bestTakesTheHighestOfferedLevel() {
		assertEquals("hd2160", BorealYtQuality.pick("best", OFFER, false));
		assertEquals("hd720", BorealYtQuality.pick("best", List.of("hd720", "large"), false));
		assertNull(BorealYtQuality.pick("best", List.of(), false));
	}

	@Test
	public void aSpecificLevelFallsBackToTheHighestLowerOne() {
		assertEquals("hd1440", BorealYtQuality.pick("hd1440", OFFER, false));
		assertEquals("hd1080", BorealYtQuality.pick("hd1080", List.of("hd1080", "hd720"), false));
		assertEquals("hd720", BorealYtQuality.pick("hd1080", List.of("hd720", "large"), false));
		assertEquals("large", BorealYtQuality.pick("hd480", List.of("hd720", "large"), false));
		assertEquals("large", BorealYtQuality.pick("tiny", List.of("hd720", "large"), false));
		assertNull(BorealYtQuality.pick("nonsense", OFFER, false));
	}

	@Test
	public void autoOnlyActsToUndoAFixedLevel() {
		assertNull(BorealYtQuality.pick("auto", OFFER, false));
		assertEquals("auto", BorealYtQuality.pick("auto", OFFER, true));
	}

	@Test
	public void readsPageReportsAndOffers() {
		String report = "aaaaaaaaaaa large,hd1080,auto,hd2160,hd1080,bad level";
		assertEquals("aaaaaaaaaaa", BorealYtQuality.videoId(report));
		assertEquals(List.of("hd2160", "hd1080", "large"), BorealYtQuality.levels(report));
		BorealYtQuality.Offer offer = BorealYtQuality.offer("\"hd720|hd1080,hd720,auto\"");
		assertEquals("hd720", offer.current());
		assertEquals(List.of("hd1080", "hd720"), offer.levels());
		assertTrue(BorealYtQuality.offer("").levels().isEmpty());
		assertTrue(BorealYtQuality.offer(null).levels().isEmpty());
	}

	@Test
	public void preferenceAndLabels() {
		assertEquals("auto", BorealYtQuality.preference(null));
		assertEquals("auto", BorealYtQuality.preference("x y; drop"));
		assertEquals("hd1080", BorealYtQuality.preference("hd1080"));
		assertEquals("2160p (4K)", BorealYtQuality.label("hd2160"));
		assertEquals("1080p", BorealYtQuality.label("hd1080"));
		assertEquals("480p", BorealYtQuality.label("large"));
		assertEquals("auto", BorealYtQuality.label("auto"));
	}
}
