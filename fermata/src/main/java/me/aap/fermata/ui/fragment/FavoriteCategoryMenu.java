package me.aap.fermata.ui.fragment;

import android.content.Context;

import me.aap.fermata.R;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.utils.ui.UiUtils;
import me.aap.utils.ui.menu.OverlayMenu;

/** Menus that put favourites into categories and pick the category Favourites shows. */
public final class FavoriteCategoryMenu {
	private FavoriteCategoryMenu() {
	}

	/** The "Favourite categories" entry of an item's menu. */
	public static void addItemEntry(Context ctx, OverlayMenu.Builder b, PlayableItem item) {
		b.addItem(R.id.fav_cat_menu, R.drawable.favorite, R.string.fav_cat_menu).setSubmenu(sub -> {
			FavoriteCategoryStore store = new FavoriteCategoryStore(ctx);
			String id = item.getOrigId();

			for (String name : store.names()) {
				sub.addItem(R.id.fav_cat_entry, name).setChecked(store.items(name).contains(id))
						.setHandler(i -> {
							boolean added = store.toggle(name, id);
							if (added) ensureFavorite(item);
							UiUtils.showInfo(ctx, ctx.getString(
									added ? R.string.fav_cat_added_msg : R.string.fav_cat_removed_msg, name));
							return true;
						});
			}
			sub.addItem(R.id.fav_cat_create, R.drawable.playlist_add, R.string.fav_cat_create)
					.setHandler(i -> {
						UiUtils.queryText(ctx, R.string.fav_cat_create, R.drawable.favorite).main()
								.onSuccess(text -> {
									if ((text == null) || text.trim().isEmpty()) return;
									store.add(text.trim(), id);
									ensureFavorite(item);
								});
						return true;
					});
		});
	}

	/** The category chooser of the Favourites list menu. */
	static void addListEntry(Context ctx, OverlayMenu.Builder b, Runnable changed) {
		FavoriteCategoryStore store = new FavoriteCategoryStore(ctx);
		if (store.names().isEmpty()) return;

		b.addItem(R.id.fav_cat_menu, R.drawable.favorite, R.string.fav_cat_menu).setSubmenu(sub -> {
			String selected = store.selected();
			sub.addItem(R.id.fav_cat_all, R.string.fav_cat_all).setChecked(selected == null)
					.setHandler(i -> {
						store.select(null);
						changed.run();
						return true;
					});
			for (String name : store.names()) {
				sub.addItem(R.id.fav_cat_entry, name).setChecked(name.equals(selected)).setHandler(i -> {
					store.select(name);
					changed.run();
					return true;
				});
			}
			if (selected == null) return;
			sub.addItem(R.id.fav_cat_rename, R.drawable.edit, R.string.fav_cat_rename).setHandler(i -> {
				UiUtils.queryText(ctx, R.string.fav_cat_rename, R.drawable.edit, selected).main()
						.onSuccess(text -> {
							if ((text != null) && store.rename(selected, text)) changed.run();
						});
				return true;
			});
			sub.addItem(R.id.fav_cat_delete, R.drawable.delete, R.string.fav_cat_delete).setHandler(i -> {
				store.delete(selected);
				changed.run();
				return true;
			});
		});
	}

	private static void ensureFavorite(PlayableItem item) {
		if (!item.isFavoriteItem()) item.getLib().getFavorites().addItem(item);
	}
}
