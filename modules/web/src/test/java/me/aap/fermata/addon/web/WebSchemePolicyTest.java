package me.aap.fermata.addon.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WebSchemePolicyTest {
	@Test
	public void keepsTheBrowserOnTheWeb() {
		assertTrue(WebSchemePolicy.isWebUrl("https://www.netflix.com/"));
		assertTrue(WebSchemePolicy.isWebUrl("about:blank"));
		assertFalse(WebSchemePolicy.isWebUrl("market://details?id=a"));
		assertFalse(WebSchemePolicy.isWebUrl("intent://x#Intent;scheme=nflx;end"));
	}

	@Test
	public void followsOnlyAnHttpsFallback() {
		assertEquals("https://a.example/x?y=1", WebSchemePolicy.fallbackUrl(
				"intent://x#Intent;S.browser_fallback_url=https%3A%2F%2Fa.example%2Fx%3Fy%3D1;end"));
		assertNull(WebSchemePolicy.fallbackUrl(
				"intent://x#Intent;S.browser_fallback_url=http%3A%2F%2Fa.example;end"));
		assertNull(WebSchemePolicy.fallbackUrl("market://details?id=a"));
	}
}
