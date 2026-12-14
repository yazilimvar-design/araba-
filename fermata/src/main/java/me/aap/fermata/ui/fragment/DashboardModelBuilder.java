package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.R;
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
		List<DashboardCard> top = new ArrayList<>();
		List<DashboardCard> radios = new ArrayList<>();
		List<DashboardCard> rest = new ArrayList<>();
		for (DashboardItems.Item item : DashboardItems.getDashboardItems(ctx, store)) {
			// Settings closes the small tiles; the Equalizer stays with the user's own items.
			if (DashboardItems.SETTINGS.equals(item.name)) {
				settings = item;
				continue;
			}
			if (DashboardItems.EQUALIZER.equals(item.name)) {
				equalizer = item;
				continue;
			}
			// Plain home: the games tile is hidden here (code and strings stay, see CLAUDE.md).
			if (DashboardItems.GAMES.equals(item.name)) continue;
			if (shouldSuppressRecent(visibleSmartTop != null, item.id)) continue;
			if ((visibleSmartTop != null) && (visibleSmartTop.targetId == item.id)) continue;
			DashboardCard card = DashboardCard.item(item);
			if (automotive && (item.addonInfo != null)) card = card.withTitle(emphasizeAddonTitle(card.title));
			// TV and YouTube lead, radio joins the small tiles; the rest keeps the user's order.
			if (isLeading(item)) top.add(card);
			else if (isRadio(item)) radios.add(card);
			else rest.add(card);
		}
		List<HomeLaunchers.Launcher> services = HomeLaunchers.services(ctx);
		// Large tiles: TV, YouTube, Netflix, Prime Video.
		cards.addAll(top);
		for (HomeLaunchers.Launcher launcher : services.subList(0, 2)) {
			cards.add(DashboardCard.launcher(launcher));
		}
		if (visibleSmartTop != null) cards.add(visibleSmartTop);
		// Small tiles: music, radio, map, home, work, settings.
		for (HomeLaunchers.Launcher launcher : services.subList(2, services.size())) {
			cards.add(DashboardCard.launcher(launcher));
		}
		cards.addAll(radios);
		cards.add(DashboardCard.launcher(HomeLaunchers.map(ctx)));
		cards.add(DashboardCard.launcher(HomeLaunchers.home(ctx)));
		cards.add(DashboardCard.launcher(HomeLaunchers.work(ctx)));
		if (settings != null) cards.add(DashboardCard.item(settings));
		// Below, on scroll: favourite channels first, then everything else.
		cards.add(DashboardCard.favoritesShelf(ctx));
		cards.add(DashboardCard.group(ctx, R.id.dashboard_movies_shelf, R.string.movies_group));
		cards.addAll(rest);
		for (DashboardItems.Item item : DashboardItems.getWebShortcutItems(ctx, store)) {
			cards.add(DashboardCard.item(item));
		}
		if (equalizer != null) cards.add(DashboardCard.item(equalizer));
		// Hidden on the plain home, still bound by HomeGroups: music note, places, quiz, trip cost.
		cards.add(DashboardCard.recentShelf(ctx));
	}

	private static boolean isRadio(DashboardItems.Item item) {
		return (item.addonInfo != null) &&
				(AddonUiMetadata.role(item.addonInfo) == AddonUiMetadata.Role.RADIO);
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
