package me.aap.fermata.privileged;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PairingCodeTest {
	@Test
	public void takesSixDigitsOnly() {
		assertEquals("123456", PairingService.cleanCode(" 123 456 "));
		assertNull(PairingService.cleanCode("12345"));
		assertNull(PairingService.cleanCode("12345a"));
		assertNull(PairingService.cleanCode(null));
	}
}
