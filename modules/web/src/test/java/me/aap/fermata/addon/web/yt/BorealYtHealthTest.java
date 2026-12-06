package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BorealYtHealthTest {
	@Test
	public void healthyPagesAreOk() {
		assertTrue(BorealYtHealth.parse("\"kind=watch,player=1,video=1,api=1\"").ok());
		BorealYtHealth list = BorealYtHealth.parse("kind=list,links=12");
		assertTrue(list.ok());
		assertEquals(12, list.count());
		assertTrue(BorealYtHealth.parse("kind=other").ok());
		assertTrue(BorealYtHealth.parse(null).ok());
		assertTrue(BorealYtHealth.parse("garbage").ok());
	}

	@Test
	public void changedMarkupIsNamedByAFixedReason() {
		BorealYtHealth api = BorealYtHealth.parse("kind=watch,player=1,video=1,api=0");
		assertFalse(api.ok());
		assertEquals("no_api", api.reason());
		assertFalse(api.playerApiUsable());
		BorealYtHealth player = BorealYtHealth.parse("kind=watch,player=0,video=0,api=0");
		assertEquals("no_player", player.reason());
		assertTrue(player.playerApiUsable());
		assertEquals("no_links", BorealYtHealth.parse("kind=list,links=0").reason());
	}

	@Test
	public void dataAddressesAreOnlyAcceptedAsSmallJpegs() {
		assertEquals("QUJD", BorealYtText.dataUrlPayload("data:image/jpeg;base64,QUJD"));
		assertEquals(null, BorealYtText.dataUrlPayload("data:text/html;base64,QUJD"));
		assertEquals(null, BorealYtText.dataUrlPayload("data:image/jpeg;base64,<x>"));
		assertEquals(null, BorealYtText.dataUrlPayload(null));
	}
}
