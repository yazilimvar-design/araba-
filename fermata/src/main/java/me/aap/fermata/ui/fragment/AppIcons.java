package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The icon of an installed official app (Netflix, YouTube, ...), read from the package manager
 * at run time. Nothing of any brand is shipped; without the app the generic icon stays.
 */
final class AppIcons {
	private static final Handler MAIN = new Handler(Looper.getMainLooper());
	private static final Executor ON_MAIN = MAIN::post;
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "boreal-app-icons");
		t.setDaemon(true);
		return t;
	});
	private static PackageIconCache<Drawable.ConstantState> cache;

	private AppIcons() {
	}

	/**
	 * Shows the app's icon in the view once it is known. The view keeps its generic icon until
	 * then (and for good when the app is missing); a recycled view never gets a stale icon.
	 */
	static void show(ImageView view, @Nullable String packageName, Runnable styleAsApp) {
		show(view, packageName, icon -> {
			styleAsApp.run();
			view.setImageDrawable(icon);
		});
	}

	/** As above; {@code use} puts the icon where it belongs. */
	static void show(ImageView view, @Nullable String packageName, Consumer<Drawable> use) {
		view.setTag(packageName);
		if (packageName == null) return;
		PackageIconCache<Drawable.ConstantState> c = cache(view.getContext());
		Drawable.ConstantState known = c.cached(packageName);
		if (known != null) {
			apply(view, packageName, known, use);
			return;
		}
		c.load(packageName, state -> {
			if (state != null) apply(view, packageName, state, use);
		});
	}

	private static void apply(ImageView view, String packageName, Drawable.ConstantState state,
			Consumer<Drawable> use) {
		if (!packageName.equals(view.getTag())) return;
		use.accept(state.newDrawable(view.getResources()).mutate());
	}

	private static synchronized PackageIconCache<Drawable.ConstantState> cache(Context context) {
		if (cache == null) {
			PackageManager pm = context.getApplicationContext().getPackageManager();
			cache = new PackageIconCache<>(name -> snapshot(pm, name), IO, ON_MAIN,
					android.os.SystemClock::elapsedRealtime);
		}
		return cache;
	}

	@Nullable
	private static Drawable.ConstantState snapshot(PackageManager pm, String name) {
		Drawable icon;
		try {
			icon = pm.getApplicationIcon(name);
		} catch (PackageManager.NameNotFoundException ex) {
			return null;
		}
		Drawable.ConstantState state = icon.getConstantState();
		if (state != null) return state;
		int w = Math.max(1, icon.getIntrinsicWidth());
		int h = Math.max(1, icon.getIntrinsicHeight());
		Bitmap bitmap = Bitmap.createBitmap(Math.min(w, 192), Math.min(h, 192),
				Bitmap.Config.ARGB_8888);
		icon.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
		icon.draw(new Canvas(bitmap));
		return new BitmapDrawable(null, bitmap).getConstantState();
	}
}
