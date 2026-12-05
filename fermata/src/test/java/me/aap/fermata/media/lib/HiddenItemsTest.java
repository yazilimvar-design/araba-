package me.aap.fermata.media.lib;

import static me.aap.fermata.media.lib.HiddenItems.CATEGORY;
import static me.aap.fermata.media.lib.HiddenItems.CHANNEL;
import static me.aap.fermata.media.lib.HiddenItems.entry;
import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

public class HiddenItemsTest {
	@Test
	public void deletedChannelDisappearsOnlyFromItsOwnFolder() {
		Set<String> entries = Set.of(entry(CHANNEL, "tv:1/News", "One"));
		List<String> channels = List.of("One", "Two");

		assertEquals(List.of("Two"), HiddenItems.filter(channels, entries, "tv:1/News", s -> s,
				s -> CHANNEL, s -> true));
		assertEquals(channels, HiddenItems.filter(channels, entries, "tv:1/Sport", s -> s,
				s -> CHANNEL, s -> true));
		assertEquals(channels, HiddenItems.filter(channels, entries, "tv:1/News", s -> s,
				s -> CATEGORY, s -> true));
		assertEquals(channels, HiddenItems.filter(channels, entries, "tv:1/News", s -> s,
				s -> CHANNEL, s -> false));
	}

	@Test
	public void restoreCoversSubFoldersButNotSimilarSourceIds() {
		Set<String> entries = new HashSet<>();
		entries.add(entry(CHANNEL, "tv:1", "A"));
		entries.add(entry(CHANNEL, "tv:1/News", "B"));
		entries.add(entry(CHANNEL, "tv:12", "C"));
		entries.add(entry(CATEGORY, "tv:1", "News"));

		assertEquals(2, HiddenItems.under(entries, CHANNEL, "tv:1").size());
		assertEquals(List.of("News"), HiddenItems.names(entries, CATEGORY, "tv:1"));
	}
}
