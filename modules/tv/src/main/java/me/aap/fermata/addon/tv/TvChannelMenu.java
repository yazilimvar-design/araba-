package me.aap.fermata.addon.tv;

import static me.aap.utils.async.Completed.completedVoid;

import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.media.lib.HiddenItems;
import me.aap.fermata.media.lib.MediaLib.BrowsableItem;
import me.aap.fermata.media.lib.MediaLib.Item;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.utils.ui.UiUtils;
import me.aap.utils.ui.menu.OverlayMenu;

/** Channel and category entries of the TV long-press menu and list menu. */
final class TvChannelMenu {
	private TvChannelMenu() {
	}

	static void add(TvFragment f, OverlayMenu.Builder b, Item item) {
		BrowsableItem parent = item.getParent();
		if (!(item instanceof TvItem) || (parent == null) || (parent.getParent() == null)) return;

		if (item instanceof PlayableItem channel) {
			b.addItem(R.id.tv_watch, R.drawable.play, R.string.tv_watch).setHandler(i -> {
				f.getMainActivity().getBody().playItem(channel);
				return true;
			});
			b.addItem(R.id.tv_delete_channel, R.drawable.delete, R.string.tv_delete_channel)
					.setHandler(i -> hide(f, item, R.string.tv_channel_deleted));
		} else {
			b.addItem(R.id.tv_hide_category, R.drawable.delete, R.string.tv_hide_category)
					.setHandler(i -> hide(f, item, R.string.tv_category_hidden));
		}
	}

	static void addToList(TvFragment f, OverlayMenu.Builder b, BrowsableItem list) {
		if ((list == null) || (list.getParent() == null)) return;
		int deleted = HiddenItems.deletedChannels(list);

		if (deleted > 0) {
			b.addItem(R.id.tv_restore_channels, R.drawable.refresh,
					f.getString(R.string.tv_restore_channels, deleted)).setHandler(i -> {
				HiddenItems.restoreChannels(list);
				f.filtersChanged();
				return true;
			});
		}

		b.addItem(R.id.tv_hide_categories, R.drawable.settings_gear, R.string.tv_hide_categories)
				.setFutureSubmenu(sub -> categories(f, sub, list));
	}

	private static me.aap.utils.async.FutureSupplier<Void> categories(TvFragment f,
			OverlayMenu.Builder b, BrowsableItem list) {
		return list.getChildren().main().then(children -> {
			List<String> hidden = HiddenItems.hiddenCategories(list);

			for (Item child : children) {
				if (!(child instanceof BrowsableItem)) continue;
				b.addItem(R.id.tv_category_entry, child.getName()).setChecked(true).setHandler(i -> {
					hide(f, child, R.string.tv_category_hidden);
					return true;
				});
			}
			for (String name : hidden) {
				b.addItem(R.id.tv_category_entry, name).setChecked(false).setHandler(i -> {
					HiddenItems.showCategory(list, name);
					f.filtersChanged();
					return true;
				});
			}
			if (!hidden.isEmpty()) {
				b.addItem(R.id.tv_show_all_categories, R.string.tv_show_all_categories).setHandler(i -> {
					HiddenItems.showAllCategories(list);
					f.filtersChanged();
					return true;
				});
			}
			return completedVoid();
		});
	}

	private static boolean hide(TvFragment f, Item item, int message) {
		if (HiddenItems.hide(item)) {
			f.filtersChanged();
			UiUtils.showInfo(f.getContext(), message);
		}
		return true;
	}
}
