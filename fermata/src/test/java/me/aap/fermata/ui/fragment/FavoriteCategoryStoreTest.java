package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@org.robolectric.annotation.Config(sdk = 28)
@RunWith(RobolectricTestRunner.class)
public class FavoriteCategoryStoreTest {
	private FavoriteCategoryStore store;

	@Before
	public void setUp() {
		RuntimeEnvironment.getApplication()
				.getSharedPreferences("boreal_favorite_categories", 0).edit().clear().commit();
		store = new FavoriteCategoryStore(RuntimeEnvironment.getApplication());
	}

	@Test
	public void toggleAddsAndRemoves() {
		assertTrue(store.toggle("News", "a"));
		assertEquals(Set.of("a"), store.items("News"));
		assertFalse(store.toggle("News", "a"));
		assertTrue(store.items("News").isEmpty());
		assertEquals(List.of("News"), store.names());
	}

	@Test
	public void renameKeepsItemsAndSelectionDeleteClearsIt() {
		store.add("News", "a");
		store.add("Sport", "b");
		store.select("News");

		assertFalse(store.rename("News", "Sport"));
		assertTrue(store.rename("News", "Daily"));
		assertEquals("Daily", store.selected());
		assertEquals(Set.of("a"), store.items("Daily"));

		store.delete("Daily");
		assertNull(store.selected());
		assertEquals(List.of("Sport"), store.names());
	}
}
