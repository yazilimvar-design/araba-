package me.aap.fermata.ui.fragment;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Remembers the icons of installed official apps. The lookup runs on a background executor and
 * the answer is delivered on the main one; a missing app, or any failure, simply gives null.
 * "Not installed" is only remembered for a short time, so a freshly installed app shows up.
 */
final class PackageIconCache<T> {
	interface Loader<T> {
		/** The icon of the package, or null when it is not installed. Runs off the main thread. */
		@Nullable
		T load(String packageName);
	}

	static final long MISSING_TTL_MILLIS = 30_000L;
	private final Loader<T> loader;
	private final Executor background;
	private final Executor main;
	private final LongSupplier clock;
	private final Map<String, T> found = new HashMap<>();
	private final Map<String, Long> missing = new HashMap<>();
	private final Map<String, List<Consumer<T>>> pending = new HashMap<>();

	PackageIconCache(Loader<T> loader, Executor background, Executor main, LongSupplier clock) {
		this.loader = loader;
		this.background = background;
		this.main = main;
		this.clock = clock;
	}

	/** The icon if it is already known (main thread only), otherwise null. */
	@Nullable
	synchronized T cached(String packageName) {
		return found.get(packageName);
	}

	/**
	 * Delivers the icon, or null, on the main executor. A known answer is delivered at once
	 * (still through the main executor), an unknown one is looked up in the background.
	 */
	void load(String packageName, Consumer<T> done) {
		T icon;
		boolean skip;
		synchronized (this) {
			icon = found.get(packageName);
			Long since = missing.get(packageName);
			skip = (icon == null) && (since != null) &&
					((clock.getAsLong() - since) < MISSING_TTL_MILLIS);
			if ((icon == null) && !skip) {
				List<Consumer<T>> waiting = pending.get(packageName);
				if (waiting != null) {
					waiting.add(done);
					return;
				}
				waiting = new ArrayList<>(2);
				waiting.add(done);
				pending.put(packageName, waiting);
			}
		}
		if ((icon != null) || skip) {
			T value = icon;
			main.execute(() -> done.accept(value));
			return;
		}
		background.execute(() -> {
			T value = null;
			try {
				value = loader.load(packageName);
			} catch (RuntimeException | LinkageError ignored) {
				// A missing or broken app must never take the home screen down.
			}
			T result = value;
			List<Consumer<T>> waiting;
			synchronized (this) {
				waiting = pending.remove(packageName);
				if (result != null) found.put(packageName, result);
				else missing.put(packageName, clock.getAsLong());
			}
			main.execute(() -> {
				if (waiting != null) for (Consumer<T> c : waiting) c.accept(result);
			});
		});
	}
}
