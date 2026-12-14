package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

/** Source contracts for Dashboard regressions reproduced on the universal APK phone host. */
public class DashboardRuntimeRegressionContractTest {
	@Test
	public void localizedContextNeverOwnsRuntimeHostResolution() throws Exception {
		String builder = source(
				"fermata/src/main/java/me/aap/fermata/ui/fragment/DashboardModelBuilder.java");
		assertFalse(builder.contains("MainActivityDelegate.get(ctx)"));
		assertTrue(builder.contains("private final boolean automotive;"));
		assertTrue(builder.contains(
				"DashboardModelBuilder(Context ctx, PreferenceStore store, boolean automotive)"));

		String dashboard = source(
				"fermata/src/main/java/me/aap/fermata/ui/fragment/DashboardFragment.java");
		assertTrue(dashboard.contains("new DashboardModelBuilder(ctx, store,"));
		assertTrue(dashboard.contains(
				"activity.getRuntimeHostMode().usesAutomotivePresentation())"));
	}

	@Test
	public void smartTopWiresAllThreeQuickRecentRowsIntoBinder() throws Exception {
		String dashboard = source(
				"fermata/src/main/java/me/aap/fermata/ui/fragment/DashboardFragment.java");
		assertTrue(dashboard.contains(
				"List.of(recentItems[0], recentItems[1], recentItems[2])"));
		assertFalse(dashboard.contains("recentPanel, recentTitle, List.of(recentItems[0]));"));
	}

	@Test
	public void plainHomeHidesGamesChildPlacesToolsAndRoutes() throws Exception {
		String builder = source(
				"fermata/src/main/java/me/aap/fermata/ui/fragment/DashboardModelBuilder.java");
		assertTrue(builder.contains("DashboardItems.GAMES.equals(item.name)) continue;"));
		assertFalse(builder.contains("HomeLaunchers.child("));
		assertFalse(builder.contains("dashboard_places_shelf"));
		assertFalse(builder.contains("dashboard_tools_shelf"));
		assertFalse(builder.contains("dashboard_music_shelf"));
		assertTrue(builder.contains("dashboard_movies_shelf"));
		assertTrue(builder.contains("HomeLaunchers.map(ctx)"));
		assertOrder(builder, "cards.addAll(top);", "services.subList(0, 2)",
				"cards.add(visibleSmartTop)", "services.subList(2, services.size())",
				"cards.addAll(radios);", "HomeLaunchers.map(ctx)", "HomeLaunchers.home(ctx)",
				"HomeLaunchers.work(ctx)", "DashboardCard.item(settings)", "favoritesShelf(ctx)",
				"dashboard_movies_shelf", "cards.addAll(rest);", "getWebShortcutItems",
				"recentShelf(ctx)");
		String dash = source("fermata/src/main/java/me/aap/fermata/ui/fragment/DashboardFragment.java");
		assertTrue(dash.contains("case MAP ->"));
		String launchers = source(
				"fermata/src/main/java/me/aap/fermata/ui/fragment/HomeLaunchers.java");
		assertTrue(launchers.contains("static List<Launcher> services(Context ctx) {"));
		assertFalse(launchers.substring(launchers.indexOf("services(Context"),
				launchers.indexOf("static Launcher routes")).contains("Kind.ROUTES"));
	}

	private static void assertOrder(String source, String... parts) {
		int last = -1;
		for (String part : parts) {
			int at = source.indexOf(part);
			assertTrue("Out of order: " + part, at > last);
			last = at;
		}
	}

	private static String source(String relativePath) throws Exception {
		return new String(Files.readAllBytes(repositoryRoot().resolve(relativePath)),
				StandardCharsets.UTF_8);
	}

	private static Path repositoryRoot() {
		Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
		while (current != null) {
			if (Files.isRegularFile(current.resolve("settings.gradle")) &&
					Files.isDirectory(current.resolve("fermata"))) return current;
			current = current.getParent();
		}
		throw new AssertionError("Unable to locate repository root");
	}
}
