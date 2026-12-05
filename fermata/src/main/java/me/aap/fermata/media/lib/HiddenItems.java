package me.aap.fermata.media.lib;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import me.aap.fermata.media.lib.MediaLib.BrowsableItem;
import me.aap.fermata.media.lib.MediaLib.Item;
import me.aap.utils.app.App;

/**
 * Categories the user hid and channels the user deleted. The playlist itself is never changed,
 * so both can be restored. Entries are matched by source and folder names, which survive a
 * playlist refresh better than positional item ids do.
 */
public final class HiddenItems {
	static final char CATEGORY = 'c';
	static final char CHANNEL = 'd';
	private static final char SEP = '\u0001';
	private static final String PREFS = "boreal_hidden_items";
	private static final String KEY = "entries";

	private HiddenItems() {
	}

	/** Hides a category or deletes a channel. False if the item does not support it. */
	public static boolean hide(Item item) {
		BrowsableItem parent = item.getParent();
		String path = (parent == null) ? null : pathOf(parent);
		if (!(item instanceof UserFilterable) || (path == null)) return false;
		Set<String> entries = load();
		entries.add(entry(kindOf(item), path, item.getName()));
		save(entries);
		invalidate(parent);
		return true;
	}

	/** Names of the categories hidden directly in {@code parent}. */
	public static List<String> hiddenCategories(BrowsableItem parent) {
		String path = pathOf(parent);
		return (path == null) ? new ArrayList<>() : names(load(), CATEGORY, path);
	}

	public static void showCategory(BrowsableItem parent, String name) {
		String path = pathOf(parent);
		if (path == null) return;
		Set<String> entries = load();
		entries.remove(entry(CATEGORY, path, name));
		save(entries);
		invalidate(parent);
	}

	public static void showAllCategories(BrowsableItem parent) {
		restore(parent, CATEGORY);
	}

	public static int deletedChannels(BrowsableItem parent) {
		String path = pathOf(parent);
		return (path == null) ? 0 : under(load(), CHANNEL, path).size();
	}

	public static void restoreChannels(BrowsableItem parent) {
		restore(parent, CHANNEL);
	}

	static List<Item> visible(BrowsableItem parent, List<Item> children) {
		if (!(parent instanceof UserFilterable)) return children;
		Set<String> entries = load();
		if (entries.isEmpty()) return children;
		String path = pathOf(parent);
		if (path == null) return children;
		return filter(children, entries, path, Item::getName, HiddenItems::kindOf,
				UserFilterable.class::isInstance);
	}

	static <T> List<T> filter(List<T> children, Set<String> entries, String path,
			Function<T, String> name, Function<T, Character> kind, Predicate<T> filterable) {
		List<T> result = new ArrayList<>(children.size());
		for (T child : children) {
			if (filterable.test(child) &&
					entries.contains(entry(kind.apply(child), path, name.apply(child)))) continue;
			result.add(child);
		}
		return result;
	}

	static String entry(char kind, String path, String name) {
		return String.valueOf(kind) + SEP + path + SEP + clean(name);
	}

	/** Entries of one kind in {@code path} or in any folder below it. */
	static Set<String> under(Set<String> entries, char kind, String path) {
		String exact = String.valueOf(kind) + SEP + path + SEP;
		String below = String.valueOf(kind) + SEP + path + '/';
		Set<String> result = new HashSet<>();
		for (String e : entries) {
			if (e.startsWith(exact) || e.startsWith(below)) result.add(e);
		}
		return result;
	}

	static List<String> names(Set<String> entries, char kind, String path) {
		String exact = String.valueOf(kind) + SEP + path + SEP;
		List<String> result = new ArrayList<>();
		for (String e : entries) {
			if (e.startsWith(exact)) result.add(e.substring(exact.length()));
		}
		Collections.sort(result);
		return result;
	}

	/** The source id followed by the folder names below it; null for the list of sources. */
	@Nullable
	static String pathOf(BrowsableItem item) {
		BrowsableItem parent = item.getParent();
		if (parent == null) return null;
		if (parent.getParent() == null) return item.getId();
		String above = pathOf(parent);
		return (above == null) ? null : above + '/' + clean(item.getName());
	}

	private static String clean(String name) {
		return name.replace(SEP, ' ').replace('/', ' ');
	}

	private static char kindOf(Item item) {
		return (item instanceof BrowsableItem) ? CATEGORY : CHANNEL;
	}

	private static void restore(BrowsableItem parent, char kind) {
		String path = pathOf(parent);
		if (path == null) return;
		Set<String> entries = load();
		entries.removeAll(under(entries, kind, path));
		save(entries);
		invalidate(parent);
	}

	private static void invalidate(BrowsableItem item) {
		if (item instanceof BrowsableItemBase base) base.invalidateChildrenTree();
	}

	@Nullable
	private static SharedPreferences prefs() {
		App app = App.get();
		return (app == null) ? null : app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
	}

	@NonNull
	private static Set<String> load() {
		SharedPreferences p = prefs();
		if (p == null) return new HashSet<>();
		return new HashSet<>(p.getStringSet(KEY, Collections.emptySet()));
	}

	private static void save(Set<String> entries) {
		SharedPreferences p = prefs();
		if (p != null) p.edit().putStringSet(KEY, entries).apply();
	}
}
