package me.aap.fermata.addon.web.yt;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The Boreal "play next" list. Pure logic; stored as one "id TAB title" line per video. */
final class BorealYtQueue {
	static final int MAX_ENTRIES = 50;
	static final int MAX_TITLE = 160;

	private final List<Entry> entries = new ArrayList<>();

	static BorealYtQueue decode(@Nullable String stored) {
		BorealYtQueue queue = new BorealYtQueue();
		if (stored == null) return queue;
		for (String line : stored.split("\n")) {
			int tab = line.indexOf('\t');
			if (tab > 0) queue.add(line.substring(0, tab), line.substring(tab + 1));
		}
		return queue;
	}

	String encode() {
		StringBuilder b = new StringBuilder();
		for (Entry e : entries) b.append(e.videoId()).append('\t').append(e.title()).append('\n');
		return b.toString();
	}

	/** @return false for an invalid id, a video already listed or a full list */
	boolean add(@Nullable String videoId, @Nullable String title) {
		if (!BorealYtText.isVideoId(videoId) || (indexOf(videoId) >= 0) ||
				(entries.size() >= MAX_ENTRIES)) return false;
		entries.add(new Entry(videoId, BorealYtText.cleanTitle(title, videoId)));
		return true;
	}

	boolean remove(String videoId) {
		int i = indexOf(videoId);
		if (i < 0) return false;
		entries.remove(i);
		return true;
	}

	/** The first video that is not the one just played, removed from the list; or null. */
	@Nullable
	Entry poll(@Nullable String finishedId) {
		if (finishedId != null) remove(finishedId);
		return entries.isEmpty() ? null : entries.remove(0);
	}

	void clear() {
		entries.clear();
	}

	boolean isEmpty() {
		return entries.isEmpty();
	}

	int size() {
		return entries.size();
	}

	@NonNull
	List<Entry> entries() {
		return Collections.unmodifiableList(entries);
	}

	private int indexOf(String videoId) {
		for (int i = 0; i < entries.size(); i++) {
			if (entries.get(i).videoId().equals(videoId)) return i;
		}
		return -1;
	}

	record Entry(String videoId, String title) {
		String url() {
			return BorealYtText.watchUrl(videoId);
		}
	}
}
