package me.aap.fermata.addon.web.yt;

import org.json.JSONArray;
import org.json.JSONException;

import me.aap.fermata.addon.web.R;
import me.aap.utils.async.FutureSupplier;
import me.aap.utils.async.Promise;
import me.aap.utils.log.Log;
import me.aap.utils.ui.UiUtils;
import me.aap.utils.ui.menu.OverlayMenu;
import me.aap.utils.ui.menu.OverlayMenuItem;

/** Autoplay, speed, subtitle and queue entries of the full screen video menu. */
final class BorealYtMenu {
	static void contribute(YoutubeWebView web, OverlayMenu.Builder b,
			OverlayMenu.SelectionHandler handler) {
		BorealYtController c = web.getBoreal();
		b.addItem(R.id.boreal_yt_menu_auto_next, null,
						web.getContext().getString(R.string.boreal_yt_auto_next))
				.setChecked(c.autoNext(), false).setHandler(handler);
		b.addItem(R.id.boreal_yt_menu_speed, null,
				web.getContext().getString(R.string.boreal_yt_speed)).setSubmenu(menu -> {
			menu.setSelectionHandler(handler);
			float current = c.speed();
			for (int i = 0; i < BorealYtText.SPEEDS.length; i++) {
				float speed = BorealYtText.SPEEDS[i];
				menu.addItem(UiUtils.getArrayItemId(i), null,
								BorealYtText.speedLabel(speed))
						.setChecked(speed == current, true).setData(new Speed(speed));
			}
		});
		if (c.playerApiUsable()) {
			b.addItem(R.id.boreal_yt_menu_quality, null,
					web.getContext().getString(R.string.boreal_yt_quality)).setSubmenu(menu -> {
				menu.setSelectionHandler(handler);
				String current = c.qualityPreference();
				menu.addItem(UiUtils.getArrayItemId(0), null,
								web.getContext().getString(R.string.boreal_yt_quality_auto))
						.setChecked(BorealYtQuality.AUTO.equals(current), true)
						.setData(new Quality(BorealYtQuality.AUTO));
				menu.addItem(UiUtils.getArrayItemId(1), null,
								web.getContext().getString(R.string.boreal_yt_quality_best))
						.setChecked(BorealYtQuality.BEST.equals(current), true)
						.setData(new Quality(BorealYtQuality.BEST));
			});
			b.addItem(R.id.boreal_yt_menu_subtitles, null,
							web.getContext().getString(R.string.boreal_yt_subtitles))
					.setFutureSubmenu(menu -> captions(c, menu, handler));
		}
		b.addItem(R.id.boreal_yt_menu_enqueue, null,
				web.getContext().getString(R.string.boreal_yt_add_current)).setHandler(handler);
	}

	private static FutureSupplier<Void> captions(BorealYtController c, OverlayMenu.Builder menu,
			OverlayMenu.SelectionHandler handler) {
		menu.setSelectionHandler(handler);
		Promise<String> result = new Promise<>();
		c.captions(result::complete);
		return result.timeout(2500).main().map(json -> {
			menu.addItem(R.id.boreal_yt_menu_subtitles_off, R.string.boreal_yt_subtitles_off)
					.setData(new Caption(null));
			try {
				JSONArray tracks = new JSONArray(json);
				for (int i = 0; i < tracks.length(); i++) {
					JSONArray t = tracks.getJSONArray(i);
					menu.addItem(UiUtils.getArrayItemId(i), null, t.getString(1))
							.setChecked("1".equals(t.getString(2)), true)
							.setData(new Caption(t.getString(0)));
				}
			} catch (JSONException ex) {
				Log.d(ex, "Unexpected caption list result");
			}
			return null;
		});
	}

	static boolean select(YoutubeWebView web, OverlayMenuItem item) {
		BorealYtController c = web.getBoreal();
		if (item.getItemId() == R.id.boreal_yt_menu_auto_next) c.setAutoNext(!c.autoNext());
		else if (item.getItemId() == R.id.boreal_yt_menu_enqueue) c.enqueueCurrent();
		else if (item.getData() instanceof Speed speed) c.setSpeed(speed.value());
		else if (item.getData() instanceof Quality quality) c.setQualityPreference(quality.value());
		else if (item.getData() instanceof Caption caption) c.setCaption(caption.language(), null);
		else return false;
		return true;
	}

	private record Speed(float value) {
	}

	private record Quality(String value) {
	}

	private record Caption(String language) {
	}

	private BorealYtMenu() {
	}
}
