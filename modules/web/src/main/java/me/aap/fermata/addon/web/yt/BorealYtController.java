package me.aap.fermata.addon.web.yt;

import static me.aap.fermata.addon.web.FermataJsInterface.JS_EVENT;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.LruCache;
import android.widget.Toast;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.json.JSONArray;

import me.aap.fermata.addon.web.R;
import me.aap.fermata.diagnostics.DiagnosticPriority;
import me.aap.fermata.diagnostics.android.AndroidDiagnosticsRuntime;
import me.aap.utils.log.Log;
import me.aap.utils.pref.PreferenceStore;
import me.aap.utils.pref.PreferenceStore.Pref;
import me.aap.utils.function.BooleanSupplier;
import me.aap.utils.function.Supplier;

/** Autoplay, speed and queue of the Boreal YouTube screen, applied to one WebView. */
final class BorealYtController {
	private static final Pref<BooleanSupplier> AUTO_NEXT = Pref.b("YT_BOREAL_AUTO_NEXT", true);
	private static final Pref<Supplier<String>> SPEED = Pref.s("YT_BOREAL_SPEED", "1.0");
	private static final Pref<Supplier<String>> QUEUE = Pref.s("YT_BOREAL_QUEUE", "");
	private static final Pref<Supplier<String>> SEARCHES = Pref.s("YT_BOREAL_SEARCHES", "");

	private static final Pref<Supplier<String>> QUALITY = Pref.s("YT_BOREAL_QUALITY", "auto");
	private static final long CHECK_DELAY_MS = 5000L;
	private static final long CHECK_EVERY_MS = 5L * 60_000L;

	private final YoutubeWebView web;
	private final BorealYtHistory history = new BorealYtHistory();
	private final LruCache<String, Bitmap> thumbs = new LruCache<>(80);
	private final Map<String, Long> checked = new HashMap<>();
	private final Runnable selfCheck = this::runSelfCheck;
	private BorealYtHealth health = BorealYtHealth.parse(null);
	private boolean qualityForced;
	private boolean degradedShown;
	@Nullable
	private Consumer<String> thumbListener;

	BorealYtController(YoutubeWebView web) {
		this.web = web;
	}

	private PreferenceStore store() {
		return web.getAddon().getPreferenceStore();
	}

	/** Sends the current settings to the page; repeated calls are harmless. */
	void apply() {
		// One call per page keeps the page thread free; every part is safe to run again.
		web.evaluateJavascript(BorealYtScripts.CAR_STYLE + BorealYtScripts.qualityReport(JS_EVENT,
				YoutubeJsInterface.JS_BOREAL_QUALITY) + BorealYtScripts.playback(autoNext(),
				!queue().isEmpty(), speed(), JS_EVENT, YoutubeJsInterface.JS_BOREAL_END), null);
		recordVisit();
		scheduleSelfCheck();
	}

	/** The page moved without a full load (YouTube changes pages inside one document). */
	void onPageChanged() {
		recordVisit();
		scheduleSelfCheck();
	}

	private void recordVisit() {
		YoutubeItem item = currentVideo();
		if (item != null) history.visit(item.videoId());
	}

	/**
	 * Steering wheel and media keys: "next" plays the next queued video and "previous" the video
	 * watched before this one.
	 *
	 * @return false when there is nothing of ours to play, so the page's own button is used
	 */
	boolean advance(boolean next) {
		YoutubeItem item = currentVideo();
		String current = (item == null) ? null : item.videoId();
		if (next) {
			BorealYtQueue queue = queue();
			BorealYtQueue.Entry entry = queue.poll(current);
			if (entry == null) return false;
			if (!web.loadExplicitUrl(entry.url())) return false;
			save(queue);
			return true;
		}
		String id = history.previous(current);
		if (id == null) return false;
		if (web.loadExplicitUrl(BorealYtText.watchUrl(id))) return true;
		history.visit(id);
		return false;
	}

	boolean hasPrevious() {
		YoutubeItem item = currentVideo();
		return history.hasPrevious((item == null) ? null : item.videoId());
	}

	String qualityPreference() {
		return BorealYtQuality.preference(store().getStringPref(QUALITY));
	}

	/** Remembers the quality choice ("auto", "best" or a level) and applies it to this video. */
	void setQualityPreference(String choice) {
		store().applyStringPref(QUALITY, BorealYtQuality.preference(choice));
		web.evaluateJavascript(BorealYtScripts.QUALITY_AGAIN, null);
	}

	/** The page reported the levels it offers for a video ("videoId level,level,..."). */
	void onQualityLevels(String report) {
		String id = BorealYtQuality.videoId(report);
		YoutubeItem item = currentVideo();
		if ((id == null) || (item == null) || !item.videoId().equals(id)) return;
		String level = BorealYtQuality.pick(qualityPreference(), BorealYtQuality.levels(report),
				qualityForced);
		if (level == null) return;
		qualityForced = !BorealYtQuality.AUTO.equals(level);
		web.evaluateJavascript(BorealYtScripts.setQualityLevel(level), null);
	}

	boolean playerApiUsable() {
		return health.playerApiUsable();
	}

	void setThumbListener(@Nullable Consumer<String> listener) {
		thumbListener = listener;
	}

	@Nullable
	Bitmap thumbnail(String videoId) {
		return thumbs.get(videoId);
	}

	/** Asks the page for the thumbnails of the given [id, address] pairs, skipping known ones. */
	void requestThumbnails(JSONArray pairs) {
		JSONArray missing = new JSONArray();
		for (int i = 0; i < pairs.length(); i++) {
			JSONArray pair = pairs.optJSONArray(i);
			if ((pair != null) && (thumbs.get(pair.optString(0)) == null)) missing.put(pair);
		}
		if (missing.length() == 0) return;
		web.evaluateJavascript(BorealYtScripts.thumbnails(missing, JS_EVENT,
				YoutubeJsInterface.JS_BOREAL_THUMB), null);
	}

	/** One thumbnail from the page: "videoId data:image/jpeg;base64,...". */
	void onThumbnail(String report) {
		try {
			int space = report.indexOf(' ');
			if (space < 0) return;
			String id = report.substring(0, space);
			String payload = BorealYtText.dataUrlPayload(report.substring(space + 1));
			if (!BorealYtText.isVideoId(id) || (payload == null)) return;
			byte[] bytes = Base64.decode(payload, Base64.DEFAULT);
			Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
			if (bitmap == null) return;
			thumbs.put(id, bitmap);
			if (thumbListener != null) thumbListener.accept(id);
		} catch (RuntimeException ex) {
			Log.d(ex, "Unreadable thumbnail");
		}
	}

	/** Checks a few seconds after the page settled, at most once in a while for each kind of page. */
	private void scheduleSelfCheck() {
		web.removeCallbacks(selfCheck);
		web.postDelayed(selfCheck, CHECK_DELAY_MS);
	}

	private void runSelfCheck() {
		web.evaluateJavascript(BorealYtScripts.SELF_CHECK, result -> {
			BorealYtHealth h = BorealYtHealth.parse(result);
			String kind = (result != null) && result.contains("kind=watch") ? "watch" : "list";
			if ("watch".equals(kind)) health = h;
			if (h.ok() && h.count() == 0 && !"watch".equals(kind)) return;
			long now = android.os.SystemClock.elapsedRealtime();
			Long last = checked.get(kind + h.reason());
			if ((last != null) && (now - last < CHECK_EVERY_MS)) return;
			checked.put(kind + h.reason(), now);
			record(h, kind);
			if (!h.ok() && !degradedShown) {
				degradedShown = true;
				toast(R.string.boreal_yt_degraded);
			}
		});
	}

	private static void record(BorealYtHealth h, String kind) {
		try {
			Map<String, Object> attributes = new HashMap<>(4);
			attributes.put("type", kind);
			attributes.put("state", h.ok() ? "ok" : "degraded");
			attributes.put("reason", h.reason());
			attributes.put("count", h.count());
			AndroidDiagnosticsRuntime.get().recordEssential("web_page", "yt_selfcheck",
					DiagnosticPriority.STATE, null, attributes);
		} catch (RuntimeException ignored) {
			// Diagnostics must never affect playback.
		}
	}

	boolean autoNext() {
		return store().getBooleanPref(AUTO_NEXT);
	}

	void setAutoNext(boolean on) {
		store().applyBooleanPref(AUTO_NEXT, on);
		apply();
	}

	float speed() {
		return BorealYtText.speed(store().getStringPref(SPEED));
	}

	void setSpeed(float speed) {
		store().applyStringPref(SPEED, Float.toString(speed));
		apply();
		web.setSpeed(speed);
	}

	BorealYtQueue queue() {
		return BorealYtQueue.decode(store().getStringPref(QUEUE));
	}

	private void save(BorealYtQueue queue) {
		store().applyStringPref(QUEUE, queue.encode());
		apply();
	}

	void enqueue(String videoId, @Nullable String title) {
		BorealYtQueue queue = queue();
		boolean added = queue.add(videoId, title);
		if (added) save(queue);
		toast(added ? R.string.boreal_yt_queued : R.string.boreal_yt_not_queued);
	}

	/** Adds the video of the open watch page. */
	void enqueueCurrent() {
		YoutubeItem item = currentVideo();
		if (item == null) {
			toast(R.string.boreal_yt_no_video);
			return;
		}
		web.getVideoTitle().main().onSuccess(title -> enqueue(item.videoId(), title));
	}

	void remove(String videoId) {
		BorealYtQueue queue = queue();
		if (queue.remove(videoId)) save(queue);
	}

	void clearQueue() {
		BorealYtQueue queue = queue();
		queue.clear();
		save(queue);
	}

	/** Plays the given queued video now and takes it off the list. */
	void playQueued(BorealYtQueue.Entry entry) {
		if (web.loadExplicitUrl(entry.url())) remove(entry.videoId());
	}

	/** The page held a video just before its end because the queue has a next one. */
	void onVideoHeld(String finishedId) {
		YoutubeItem item = currentVideo();
		if ((item == null) || !item.videoId().equals(finishedId)) return;
		BorealYtQueue queue = queue();
		BorealYtQueue.Entry next = queue.poll(finishedId);
		if (next == null) return;
		// The same path as tapping a video link, so playlist and car ownership rules apply.
		if (web.loadExplicitUrl(next.url())) save(queue);
		else Log.d("Queued YouTube video could not be opened");
	}

	@Nullable
	YoutubeItem currentVideo() {
		String url = web.getUrl();
		if (url == null) return null;
		try {
			return YoutubeItem.fromPageUrl(url, "", 0L);
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	String searches() {
		return store().getStringPref(SEARCHES);
	}

	void rememberSearch(String query) {
		store().applyStringPref(SEARCHES, BorealYtText.addSearch(searches(), query));
	}

	/** Reads the page's caption tracks after giving the player a moment to load them. */
	void captions(Consumer<String> result) {
		web.evaluateJavascript(BorealYtScripts.LOAD_CAPTIONS, null);
		web.postDelayed(() -> web.evaluateJavascript(BorealYtScripts.CAPTIONS, result::accept), 700L);
	}

	void setCaption(@Nullable String language, @Nullable String translateTo) {
		web.evaluateJavascript(BorealYtScripts.setCaption(language, translateTo), null);
	}

	void toast(int message) {
		Toast.makeText(web.getContext(), web.getContext().getString(message), Toast.LENGTH_SHORT)
				.show();
	}
}
