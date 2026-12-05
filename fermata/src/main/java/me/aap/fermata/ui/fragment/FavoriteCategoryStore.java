package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** User-made groups of favourites. A group holds the ids of the original items. */
final class FavoriteCategoryStore {
	private static final String PREFS = "boreal_favorite_categories";
	private static final String PREFIX = "category:";
	private static final String SELECTED = "selected";
	private final SharedPreferences prefs;

	FavoriteCategoryStore(Context context) {
		prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
	}

	List<String> names() {
		List<String> names = new ArrayList<>();
		for (String key : prefs.getAll().keySet()) {
			if (key.startsWith(PREFIX)) names.add(key.substring(PREFIX.length()));
		}
		Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	Set<String> items(String name) {
		return new HashSet<>(prefs.getStringSet(PREFIX + name, Collections.emptySet()));
	}

	/** Adds or removes the item and creates the category if needed. True if it is now inside. */
	boolean toggle(String name, String itemId) {
		Set<String> items = items(name);
		boolean added = items.add(itemId);
		if (!added) items.remove(itemId);
		prefs.edit().putStringSet(PREFIX + name, items).apply();
		return added;
	}

	void add(String name, String itemId) {
		Set<String> items = items(name);
		items.add(itemId);
		prefs.edit().putStringSet(PREFIX + name, items).apply();
	}

	/** False if the new name is blank or already used. */
	boolean rename(String name, String newName) {
		String target = newName.trim();
		if (target.isEmpty() || prefs.contains(PREFIX + target)) return false;
		boolean selected = name.equals(selected());
		SharedPreferences.Editor edit = prefs.edit().putStringSet(PREFIX + target, items(name))
				.remove(PREFIX + name);
		if (selected) edit.putString(SELECTED, target);
		edit.apply();
		return true;
	}

	void delete(String name) {
		SharedPreferences.Editor edit = prefs.edit().remove(PREFIX + name);
		if (name.equals(selected())) edit.remove(SELECTED);
		edit.apply();
	}

	/** The category shown in Favourites; null shows everything. */
	@Nullable
	String selected() {
		String name = prefs.getString(SELECTED, null);
		return ((name != null) && prefs.contains(PREFIX + name)) ? name : null;
	}

	void select(@Nullable String name) {
		prefs.edit().putString(SELECTED, name).apply();
	}
}
