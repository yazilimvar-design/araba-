package me.aap.fermata.ui.fragment;

import static me.aap.utils.ui.UiUtils.ID_NULL;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.media.lib.MediaLib.Item;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.fermata.media.lib.MediaLib.Recent;
import me.aap.fermata.ui.smarttop.SmartTopMode;
import me.aap.fermata.ui.smarttop.SmartTopViewState;

final class DashboardCard {
	final DashboardItems.Item item;
	final PlayableItem playable;
	final int targetId;
	final int icon;
	final CharSequence title;
	final CharSequence subtitle;
	final boolean fixed;
	final boolean wide;
	final boolean playing;
	final boolean recentShelf;
	@Nullable
	final HomeLaunchers.Launcher launcher;
	@Nullable
	final List<PlayableItem> recentItems;
	@Nullable
	final SmartTopViewState smartTopState;

	private DashboardCard(DashboardItems.Item item, PlayableItem playable, int targetId, int icon,
				CharSequence title, CharSequence subtitle, boolean fixed, boolean wide,
				boolean playing, @Nullable List<PlayableItem> recentItems,
				@Nullable SmartTopViewState smartTopState) {
		this(item, playable, targetId, icon, title, subtitle, fixed, wide, playing,
				recentItems, smartTopState, false);
	}

	private DashboardCard(DashboardItems.Item item, PlayableItem playable, int targetId, int icon,
			CharSequence title, CharSequence subtitle, boolean fixed, boolean wide,
			boolean playing, @Nullable List<PlayableItem> recentItems,
			@Nullable SmartTopViewState smartTopState, boolean recentShelf) {
		this(item, playable, targetId, icon, title, subtitle, fixed, wide, playing, recentItems,
				smartTopState, recentShelf, null);
	}

	private DashboardCard(DashboardItems.Item item, PlayableItem playable, int targetId, int icon,
			CharSequence title, CharSequence subtitle, boolean fixed, boolean wide,
			boolean playing, @Nullable List<PlayableItem> recentItems,
			@Nullable SmartTopViewState smartTopState, boolean recentShelf,
			@Nullable HomeLaunchers.Launcher launcher) {
		this.launcher = launcher;
		this.recentShelf = recentShelf;
		this.item = item;
		this.playable = playable;
		this.targetId = targetId;
		this.icon = icon;
		this.title = title;
		this.subtitle = subtitle;
		this.fixed = fixed;
		this.wide = wide;
		this.playing = playing;
		this.recentItems = recentItems;
		this.smartTopState = smartTopState;
	}

	static DashboardCard recentShelf(Context ctx) {
		return new DashboardCard(null, null, R.id.recent_fragment, R.drawable.timer,
				ctx.getString(R.string.dashboard_recent_shelf), "", true, true, false,
				null, null, true);
	}

	/** Favorite channels shelf; shares the recent shelf view and its non-playback rules. */
	static DashboardCard favoritesShelf(Context ctx) {
		return new DashboardCard(null, null, R.id.favorites_fragment, R.drawable.favorite_filled,
				ctx.getString(R.string.dashboard_favorites_shelf), "", true, true, false,
				null, null, true);
	}

	/** A fixed full width group of small tiles, see {@link HomeGroups}. */
	static DashboardCard group(Context ctx, int id, int title) {
		return new DashboardCard(null, null, id, R.drawable.timer, ctx.getString(title), "",
				true, true, false, null, null, true);
	}

	static boolean isGroup(int id) {
		return (id == R.id.dashboard_movies_shelf) || (id == R.id.dashboard_music_shelf) ||
				(id == R.id.dashboard_places_shelf) ||
				(id == R.id.dashboard_tools_shelf);
	}

	/** A fixed home tile (service, directions, child mode), see {@link HomeLaunchers}. */
	static DashboardCard launcher(HomeLaunchers.Launcher launcher) {
		return new DashboardCard(null, null, ID_NULL, launcher.icon, launcher.title,
				launcher.subtitle, true, false, false, null, null, false, launcher);
	}

	static DashboardCard item(DashboardItems.Item item) {
		return new DashboardCard(item, null, item.id, item.icon, item.title, item.subtitle,
				false, false, false, null, null);
	}

	DashboardCard withTitle(CharSequence title) {
		return new DashboardCard(item, playable, targetId, icon, title, subtitle, fixed, wide,
				playing, recentItems, smartTopState);
	}

	DashboardCard withSubtitle(CharSequence subtitle) {
		return new DashboardCard(item, playable, targetId, icon, title, subtitle, fixed, wide,
				playing, recentItems, smartTopState);
	}

	static DashboardCard playable(PlayableItem playable, boolean playing,
				@Nullable List<PlayableItem> recentItems) {
		return playable(playable, playable.getName(), playing, recentItems);
	}

	static DashboardCard playable(PlayableItem playable, CharSequence title, boolean playing,
				@Nullable List<PlayableItem> recentItems) {
		String subtitle = "";
		if ((playable.getParent() != null) && !(playable.getParent() instanceof Recent)) {
			String parent = playable.getParent().getName();
			if (!TextUtils.isEmpty(parent)) subtitle = parent;
		}

		return new DashboardCard(null, playable, ID_NULL, playable.getIcon(), title,
				subtitle, true, true, playing, recentItems, null);
	}

	static DashboardCard recent(Context ctx, List<Item> items) {
		List<PlayableItem> recent = new ArrayList<>(3);
		for (Item item : items) {
			if (item instanceof PlayableItem playable) recent.add(playable);
			if (recent.size() == 3) break;
		}
		return new DashboardCard(null, null, R.id.recent_fragment, R.drawable.timer,
				ctx.getString(R.string.recent),
				itemSummary(items, ctx.getString(R.string.dashboard_recent_sub)),
				true, true, false, recent, null);
	}

	static DashboardCard smartTop(SmartTopViewState state) {
		PlayableItem playable = state.presentedItem();
		int targetId = (state.mode() == SmartTopMode.EMPTY) ? R.id.settings_fragment : ID_NULL;
		return new DashboardCard(null, playable, targetId, state.icon(), state.title(),
				state.subtitle(), true, true, state.timeline().playing(), state.quickRecent(), state);
	}

	static CharSequence itemSummary(List<Item> items, CharSequence fallback) {
		List<CharSequence> names = new ArrayList<>(items.size());
		for (Item item : items) names.add(item.getName());
		return itemSummaryNames(names, fallback);
	}

	static CharSequence itemSummaryNames(List<? extends CharSequence> names, CharSequence fallback) {
		StringBuilder subtitle = new StringBuilder();
		int count = 0;

		for (CharSequence name : names) {
			if ((name == null) || (name.length() == 0)) continue;
			if (count++ != 0) subtitle.append(" - ");
			subtitle.append(name);
			if (count == 3) break;
		}

		return (count == 0) ? fallback : subtitle;
	}
}
