package me.aap.fermata.addon.web.yt;

import androidx.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/** The videos watched in this session, so that "previous" can go back. Pure logic. */
final class BorealYtHistory {
	static final int MAX = 30;

	private final Deque<String> ids = new ArrayDeque<>();

	/** Remembers a watched video; the same video twice in a row counts once. */
	void visit(@Nullable String videoId) {
		if (!BorealYtText.isVideoId(videoId) || videoId.equals(ids.peekLast())) return;
		ids.addLast(videoId);
		while (ids.size() > MAX) ids.removeFirst();
	}

	boolean hasPrevious(@Nullable String currentId) {
		for (String id : ids) {
			if (!id.equals(currentId)) return true;
		}
		return false;
	}

	/**
	 * The video watched before the current one, taken off the list (opening it records it again),
	 * or null when there is none.
	 */
	@Nullable
	String previous(@Nullable String currentId) {
		while (currentId != null && currentId.equals(ids.peekLast())) ids.removeLast();
		return ids.pollLast();
	}
}
