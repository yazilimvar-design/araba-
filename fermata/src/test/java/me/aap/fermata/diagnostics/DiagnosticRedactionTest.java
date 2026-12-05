package me.aap.fermata.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class DiagnosticRedactionTest {
	private final DiagnosticSanitizer sanitizer = new DiagnosticSanitizer();

	private void hidden(String text, String secret) {
		String clean = sanitizer.sanitize(text);
		assertFalse(clean, clean.contains(secret));
	}

	@Test
	public void removesKeysTokensAndCookies() {
		hidden("key AIzaSyA1234567890abcdefghijklmn rejected", "AIzaSy");
		hidden("api_key=abc123def", "abc123def");
		hidden("Authorization: Bearer abc.def.ghi", "abc.def");
		hidden("Cookie: session=topsecret", "topsecret");
	}

	@Test
	public void removesUrlsAndQueries() {
		hidden("GET https://example.com/watch?v=private", "private");
		hidden("open example.com/search?q=private", "private");
		hidden("geo:0,0?q=Ataturk+Caddesi+5", "Ataturk");
		hidden("google.navigation:q=Moda+Sokak", "Moda");
	}

	@Test
	public void removesPhoneNumbersMailAndCoordinates() {
		hidden("call +90 532 123 45 67 now", "123 45");
		hidden("call 05321234567", "05321234567");
		hidden("from someone@example.org", "someone");
		hidden("fix 41.015137, 28.979530", "28.97953");
		hidden("latitude=41.01 longitude: 28.97", "41.01");
	}

	@Test
	public void removesPrivateFields() {
		Map<String, Object> values = new HashMap<>();
		values.put("address", "Moda Sokak 5");
		values.put("note", "park B2");
		Map<String, Object> clean = sanitizer.sanitizeAttributes(values);
		assertEquals(DiagnosticSanitizer.REDACTED, clean.get("address"));
		assertEquals(DiagnosticSanitizer.REDACTED, clean.get("note"));
	}

	@Test
	public void keepsUsefulDetail() {
		String text = "me.aap.fermata.Player.start(Player.java:1234) code 4003 version 3.0.1";
		assertEquals(text, sanitizer.sanitize(text));
		assertTrue(DiagnosticSchema.isCategory("drive"));
		assertTrue(DiagnosticSchema.isEvent("speed_lock_changed"));
		assertTrue(DiagnosticSchema.isEvent("assistant_failed"));
	}
}
