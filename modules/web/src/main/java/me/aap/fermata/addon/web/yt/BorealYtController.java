package me.aap.fermata.addon.web.yt;

import static me.aap.fermata.addon.web.FermataJsInterface.JS_EVENT;

import android.widget.Toast;

import androidx.annotation.Nullable;

import java.util.function.Consumer;

import me.aap.fermata.addon.web.R;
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

	private final YoutubeWebView web;

	BorealYtController(YoutubeWebView web) {
		this.web = web;
	}

	private PreferenceStore store() {
		return web.getAddon().getPreferenceStore();
	}

	/** Sends the current settings to the page; repeated calls are harmless. */
	void apply() {
		web.evaluateJavascript(BorealYtScripts.CAR_STYLE, null);
		web.evaluateJavascript(BorealYtScripts.playback(autoNext(), !queue().isEmpty(), speed(),
				JS_EVENT, YoutubeJsInterface.JS_BOREAL_END), null);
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
