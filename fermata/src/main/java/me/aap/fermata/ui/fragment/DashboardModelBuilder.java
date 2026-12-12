package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.res.Configuration;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.drive.SplitScreenPolicy;
import me.aap.utils.pref.PreferenceStore;

final class DashboardModelBuilder {
	private static final float AUTOMOTIVE_ADDON_TITLE_SCALE = 1.15F;
	private final Context ctx;
	private final PreferenceStore store;
	private final boolean automotive;
	private final boolean smartTopVisible;

	DashboardModelBuilder(Context ctx, PreferenceStore store, boolean automotive) {
		this.ctx = ctx;
		this.store = store;
		this.automotive = automotive;
		smartTopVisible = shouldShowSmartTop(automotive);
	}

	void rebuild(List<DashboardCard> cards, @Nullable DashboardCard smartTopCard) {
		cards.clear();
		DashboardCard visibleSmartTop = smartTopVisible ? smartTopCard : null;
		DashboardItems.Item settings = null;
		DashboardItems.Item equalizer = null;
		DashboardItems.Item games = null;
		// The side by side map and TV tile leads the grid when the screen is made for it.
		if (SplitScreenPolicy.tileVisible(automotive,
				ctx.getResources().getConfiguration().orientation ==
						Configuration.ORIENTATION_LANDSCAPE,
				ctx.getResources().getConfiguration().screenWidthDp)) {
			cards.add(DashboardCard.launcher(HomeLaunchers.split(ctx)));
		}
		List<DashboardCard> top = new ArrayList<>();
		List<DashboardCard> rest = new ArrayList<>();
		for (DashboardItems.Item item : DashboardItems.getDashboardItems(ctx, store)) {
			// Settings and the Equalizer next to it always close the row of apps, after the
			// user's own web shortcuts.
			if (DashboardItems.SETTINGS.equals(item.name)) {
				settings = item;
				continue;
			}
			if (DashboardItems.EQUALIZER.equals(item.name)) {
				equalizer = item;
				continue;
			}
			if (DashboardItems.GAMES.equals(item.name)) {
				games = item;
				continue;
			}
			if (shouldSuppressRecent(visibleSmartTop != null, item.id)) continue;
			if ((visibleSmartTop != null) && (visibleSmartTop.targetId == item.id)) continue;
			DashboardCard card = DashboardCard.item(item);
			if (automotive && (item.addonInfo != null)) card = card.withTitle(emphasizeAddonTitle(card.title));
			// TV and YouTube lead, then the services; the rest keeps the user's own order.
			(isLeading(item) ? top : rest).add(card);
		}
		cards.addAll(top);
		for (HomeLaunchers.Launcher launcher : HomeLaunchers.services(ctx)) {
			cards.add(DashboardCard.launcher(launcher));
		}
		if (games != null) cards.add(DashboardCard.item(games));
		cards.add(DashboardCard.launcher(HomeLaunchers.child(ctx)));
		cards.addAll(rest);
		for (DashboardItems.Item item : DashboardItems.getWebShortcutItems(ctx, store)) {
			cards.add(DashboardCard.item(item));
		}
		if (settings != null) cards.add(DashboardCard.item(settings));
		if (equalizer != null) cards.add(DashboardCard.item(equalizer));
		cards.add(DashboardCard.group(ctx, R.id.dashboard_movies_shelf, R.string.movies_group));
		cards.add(DashboardCard.group(ctx, R.id.dashboard_music_shelf, R.string.music_group));
		cards.add(DashboardCard.group(ctx, R.id.dashboard_places_shelf, R.string.places_group));
		cards.add(DashboardCard.group(ctx, R.id.dashboard_tools_shelf, R.string.tools_group));
		cards.add(DashboardCard.favoritesShelf(ctx));
		cards.add(DashboardCard.recentShelf(ctx));
		if (visibleSmartTop != null) cards.add(visibleSmartTop);
	}

	private static boolean isLeading(DashboardItems.Item item) {
		if (item.addonInfo == null) return false;
		AddonUiMetadata.Role role = AddonUiMetadata.role(item.addonInfo);
		return (role == AddonUiMetadata.Role.TV) || (role == AddonUiMetadata.Role.YOUTUBE);
	}

	List<DashboardItems.Item> getDashboardItems(List<DashboardCard> cards) {
		List<DashboardItems.Item> items = new ArrayList<>(cards.size());
		for (DashboardCard card : cards) {
			if (card.item != null) items.add(card.item);
		}
		return items;
	}

	static boolean shouldShowSmartTop(boolean automotive) {
		return automotive;
	}

	static boolean shouldSuppressRecent(boolean smartTopVisible, int itemId) {
		return smartTopVisible && (itemId == R.id.recent_fragment);
	}

	static float addonTitleScale(boolean automotive, boolean addon) {
		return automotive && addon ? AUTOMOTIVE_ADDON_TITLE_SCALE : 1F;
	}

	private static CharSequence emphasizeAddonTitle(CharSequence title) {
		SpannableString text = new SpannableString(title);
		text.setSpan(new RelativeSizeSpan(AUTOMOTIVE_ADDON_TITLE_SCALE), 0, text.length(),
				Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		return text;
	}
}
