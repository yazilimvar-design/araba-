package me.aap.fermata.privileged;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TouchGestureTest {
	// A 1000x2000 phone in an 800x400 car view: scale 0.2, picture from x 300 to 500.
	private static ShellCommand gesture(float x1, float y1, float x2, float y2, long millis) {
		return TouchGesture.command(x1, y1, x2, y2, millis, 10, 800, 400, 1000, 2000);
	}

	@Test
	public void mapsThroughTheBlackBars() {
		assertArrayEquals(new int[]{500, 1000},
				TouchGesture.toPhone(400, 200, 800, 400, 1000, 2000, false));
		assertNull(TouchGesture.toPhone(100, 200, 800, 400, 1000, 2000, false));
		assertArrayEquals(new int[]{0, 1999},
				TouchGesture.toPhone(100, 900, 800, 400, 1000, 2000, true));
	}

	@Test
	public void tellsTapLongPressAndSwipeApart() {
		assertEquals("input tap 500 1000", gesture(400, 200, 402, 201, 80).line());
		assertEquals("input swipe 500 1000 500 1000 900", gesture(400, 200, 400, 200, 900).line());
		assertEquals("input swipe 500 1000 500 500 200", gesture(400, 200, 400, 100, 200).line());
		assertEquals("input swipe 500 1000 999 1000 1500", gesture(400, 200, 700, 200, 9000).line());
		assertNull(gesture(100, 200, 400, 200, 80));
	}
}
