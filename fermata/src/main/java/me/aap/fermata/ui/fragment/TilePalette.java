package me.aap.fermata.ui.fragment;

/**
 * Gradient accents of the home tiles: {lighter, darker}. Titles are white and subtitles light
 * grey, so every lighter stop is dark enough for 4.5:1 text contrast (checked by a unit test,
 * including the faint circle drawn over the tile).
 */
final class TilePalette {
	static final String TV = "tv";
	static final String YOUTUBE = "youtube";
	static final String NETFLIX = "netflix";
	static final String PRIME = "prime";
	static final String YT_MUSIC = "ytmusic";
	static final String SPOTIFY = "spotify";
	static final String ROUTE = "route";
	static final String GAMES = "games";
	static final String KID = "kid";
	static final String SETTINGS = "settings";
	static final String BLUE = "blue";
	static final String CEDAR = "cedar";

	static final String[] KEYS = {TV, YOUTUBE, NETFLIX, PRIME, YT_MUSIC, SPOTIFY, ROUTE, GAMES,
			KID, SETTINGS, BLUE, CEDAR};
	/** Colour of the text on the tiles. */
	static final int TITLE = 0xFFFFFFFF;
	static final int SUBTITLE = 0xFFEDEDED;
	/** Opacity of the white circle decoration (percent); contrast is checked under it. */
	static final int BUBBLE_PERCENT = 10;

	private TilePalette() {
	}

	static int[] of(String key) {
		return switch (key) {
			case TV -> new int[]{0xFF14674D, 0xFF0D5E50};
			case YOUTUBE -> new int[]{0xFFA13932, 0xFF9B1C24};
			case NETFLIX -> new int[]{0xFFBD183C, 0xFF6A0F2A};
			case PRIME -> new int[]{0xFF185F91, 0xFF0B3A78};
			case YT_MUSIC -> new int[]{0xFF874920, 0xFF9A3412};
			case SPOTIFY -> new int[]{0xFF126832, 0xFF0A5C2B};
			case ROUTE -> new int[]{0xFF5F4F8E, 0xFF4C1D95};
			case GAMES -> new int[]{0xFF71551E, 0xFF8A4B08};
			case KID -> new int[]{0xFF8B4168, 0xFF9D174D};
			case SETTINGS -> new int[]{0xFF4E5A6C, 0xFF1E293B};
			case BLUE -> new int[]{0xFF2858A7, 0xFF17306F};
			default -> new int[]{0xFF1A664A, 0xFF143D2E};
		};
	}
}
