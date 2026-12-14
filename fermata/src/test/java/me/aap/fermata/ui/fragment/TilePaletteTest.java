package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TilePaletteTest {
	private static double channel(int c) {
		double v = c / 255.0;
		return (v <= 0.03928) ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	private static double luminance(int rgb) {
		return 0.2126 * channel(rgb >> 16 & 0xFF) + 0.7152 * channel(rgb >> 8 & 0xFF) +
				0.0722 * channel(rgb & 0xFF);
	}

	private static int whiten(int rgb, int percent) {
		int r = (rgb >> 16 & 0xFF), g = (rgb >> 8 & 0xFF), b = (rgb & 0xFF);
		r += (255 - r) * percent / 100;
		g += (255 - g) * percent / 100;
		b += (255 - b) * percent / 100;
		return (r << 16) | (g << 8) | b;
	}

	private static double contrast(int fg, int bg) {
		double a = luminance(fg), b = luminance(bg);
		return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
	}

	@Test
	public void titleAndSubtitleReadOnEveryGradientStop() {
		for (String key : TilePalette.KEYS) {
			for (int stop : TilePalette.of(key)) {
				int under = whiten(stop, TilePalette.BUBBLE_PERCENT);
				assertTrue(key + " subtitle", contrast(TilePalette.SUBTITLE, under) >= 4.5);
				assertTrue(key + " title", contrast(TilePalette.TITLE, under) >= 4.5);
			}
		}
	}

	@Test
	public void smallTileIconsReadOnDayAndNightSurfaces() {
		for (String key : new String[]{TilePalette.YT_MUSIC, TilePalette.SPOTIFY, TilePalette.KID,
				TilePalette.ROUTE, TilePalette.PLACE, TilePalette.SETTINGS}) {
			assertTrue(key + " night", contrast(TilePalette.accent(key, true), 0xFF15301F) >= 4.5);
			assertTrue(key + " day", contrast(TilePalette.accent(key, false), 0xFFFFFFFF) >= 4.5);
		}
	}

	@Test
	public void unknownKeyFallsBackToCedar() {
		org.junit.Assert.assertArrayEquals(TilePalette.of(TilePalette.CEDAR), TilePalette.of("nope"));
	}
}
