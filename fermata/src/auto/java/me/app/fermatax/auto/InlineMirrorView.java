package me.app.fermatax.auto;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.Surface;
import android.view.SurfaceView;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.TextView;

import me.aap.fermata.R;
import me.aap.fermata.privileged.PhoneControl;
import me.aap.fermata.privileged.ShellCommand;
import me.aap.fermata.privileged.TouchGesture;
import me.aap.utils.async.FutureSupplier;
import me.aap.utils.log.Log;

/**
 * Full allocated Auto viewport, ordinary Android capture consent. View only, unless the user turned
 * on {@link PhoneControl} on the phone; touches then pass the speed lock's input gate.
 */
final class InlineMirrorView extends FrameLayout implements SurfaceHolder.Callback {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SurfaceView screen;
    private final TextView status;
    private final Runnable exit;
    /** Map pane of the "Harita + TV" screen: view only, the TV picture beside it is what the lock covers. */
    private final boolean split;
    private Runnable onCaptured;
    private final MediaProjection.Callback callback = new MediaProjection.Callback() {
        @Override public void onStop() {
            if (!closed) exit.run();
        }
    };
    private FutureSupplier<MediaProjection> pending;
    private MediaProjection projection;
    private MirrorSurfaceLease<Surface> lease;
    private boolean requested;
    private boolean closed;
    private PhoneControl.Session control;
    private TextView hint;
    private final Runnable hideHint = () -> hint.setVisibility(GONE);
    private float downX;
    private float downY;
    private long downTime;

    InlineMirrorView(Context context, Runnable exit) {
        this(context, exit, false, null);
    }

    /** @param onCaptured runs once, when the phone picture is really flowing (split pane only) */
    InlineMirrorView(Context context, Runnable exit, boolean split, Runnable onCaptured) {
        super(context);
        this.exit = exit;
        this.split = split;
        this.onCaptured = onCaptured;
        if (split) me.aap.fermata.drive.DriveGuard.splitMapShown(exit);
        else me.aap.fermata.drive.DriveGuard.phoneImageShown(exit);
        setBackgroundColor(Color.BLACK);
        setFocusableInTouchMode(true);
        screen = new SurfaceView(context);
        screen.getHolder().addCallback(this);
        addView(screen, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        status = new TextView(context);
        status.setText(R.string.dem_mirror_waiting);
        status.setTextColor(0xFFF3EFE7);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(32), dp(24), dp(32), dp(24));
        addView(status, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        TextView close = new TextView(context);
        close.setText(split ? R.string.boreal_split_close : R.string.dem_mirror_stop);
        close.setTextColor(0xFFF3EFE7);
        close.setTextSize(16);
        close.setGravity(Gravity.CENTER);
        close.setFocusable(true);
        close.setBackground(me.aap.fermata.ui.view.MediaHubStyle.card(context, 0xFF35956C, false));
        close.setOnClickListener(v -> exit.run());
        LayoutParams button = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(52), Gravity.TOP | Gravity.START);
        button.setMargins(dp(16), dp(16), dp(16), dp(16));
        close.setPadding(dp(24), 0, dp(24), 0);
        addView(close, button);
        if (!split && PhoneControl.isEnabled(context)) enableControl(context, close);
    }

    private void enableControl(Context context, TextView close) {
        hint = new TextView(context);
        hint.setTextColor(0xFFF3EFE7);
        hint.setTextSize(16);
        hint.setBackgroundColor(0xCC000000);
        hint.setPadding(dp(16), dp(8), dp(16), dp(8));
        hint.setVisibility(GONE);
        addView(hint, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        // Back and home sit under the stop button, clear of the host's own corner buttons.
        addKey(context, R.string.control_back, ShellCommand.back(), 80);
        addKey(context, R.string.control_home, ShellCommand.home(), 144);
        control = new PhoneControl.Session(context, result -> {
            switch (result) {
                case READY -> showHint(R.string.control_ready);
                case BLOCKED -> showHint(R.string.control_blocked);
                case NO_CHANNEL -> showHint(R.string.control_no_channel);
            }
        });
        screen.setOnTouchListener((view, event) -> {
            onScreenTouch(event);
            return true;
        });
    }

    private void addKey(Context context, int label, ShellCommand command, int top) {
        TextView key = new TextView(context);
        key.setText(label);
        key.setTextColor(0xFFF3EFE7);
        key.setTextSize(16);
        key.setGravity(Gravity.CENTER);
        key.setFocusable(true);
        key.setBackground(me.aap.fermata.ui.view.MediaHubStyle.card(context, 0xFF35956C, false));
        key.setPadding(dp(24), 0, dp(24), 0);
        key.setOnClickListener(v -> { if (control != null) control.send(command); });
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(52),
                Gravity.TOP | Gravity.START);
        params.setMargins(dp(16), dp(top), dp(16), 0);
        addView(key, params);
    }

    private void onScreenTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                downX = event.getX();
                downY = event.getY();
                downTime = event.getEventTime();
            }
            // One finger only: a second one cancels the gesture.
            case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> downTime = 0;
            case MotionEvent.ACTION_UP -> {
                if (closed || projection == null || control == null || downTime == 0) return;
                Point phone = phoneSize();
                if (phone == null) return;
                ShellCommand command = TouchGesture.command(downX, downY, event.getX(), event.getY(),
                        event.getEventTime() - downTime,
                        ViewConfiguration.get(getContext()).getScaledTouchSlop(),
                        screen.getWidth(), screen.getHeight(), phone.x, phone.y);
                downTime = 0;
                if (command != null) control.send(command);
            }
        }
    }

    /** The phone's own screen in its current rotation, which is what gets mirrored. */
    @SuppressWarnings("deprecation")
    private Point phoneSize() {
        DisplayManager manager = getContext().getApplicationContext()
                .getSystemService(DisplayManager.class);
        Display display = manager == null ? null : manager.getDisplay(Display.DEFAULT_DISPLAY);
        if (display == null) return null;
        Point size = new Point();
        display.getRealSize(size);
        return size;
    }

    private void showHint(int message) {
        handler.removeCallbacks(hideHint);
        hint.setText(message);
        hint.setVisibility(VISIBLE);
        handler.postDelayed(hideHint, 4000);
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (closed || width <= 0 || height <= 0) return;
        if (projection != null) attach(holder, width, height);
        else if (!requested) {
            requested = true;
            pending = ProjectionService.start(true);
            pending.main().onCompletion((capture, error) -> {
                if (closed) { if (capture != null) capture.stop(); return; }
                if (error != null || capture == null) {
                    status.setText(R.string.dem_mirror_rejected);
                    return;
                }
                try {
                    projection = capture;
                    projection.registerCallback(callback, handler);
                    lease = new MirrorSurfaceLease<>((surface, w, h, density) -> {
                        VirtualDisplay display = projection.createVirtualDisplay("Mola / Ekran", w, h,
                                density, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                                surface, null, handler);
                        if (display == null) throw new IllegalStateException("Display unavailable");
                        return new MirrorSurfaceLease.Display<Surface>() {
                            @Override public void attach(Surface next, int width, int height, int dpi) {
                                display.resize(width, height, dpi);
                                display.setSurface(next);
                            }
                            @Override public void detach() { display.setSurface(null); }
                            @Override public void release() { display.release(); }
                        };
                    });
                    if (screen.getHolder().getSurface().isValid()) {
                        attach(screen.getHolder(), screen.getWidth(), screen.getHeight());
                    }
                } catch (RuntimeException failure) {
                    Log.e(failure, "Mola capture grant unavailable");
                    status.setText(R.string.dem_mirror_rejected);
                    releaseCapture();
                }
            });
        }
    }

    private void attach(SurfaceHolder holder, int width, int height) {
        if (closed || width <= 0 || height <= 0) return;
        try {
            int density = getResources().getDisplayMetrics().densityDpi;
            // One virtual display per grant (Android 14+); surfaces and sizes may change.
            if (lease == null || !lease.attach(holder.getSurface(), width, height, density)) return;
            status.setVisibility(GONE);
            Runnable captured = onCaptured;
            onCaptured = null;
            if (captured != null) captured.run();
        } catch (RuntimeException error) {
            Log.e(error, "Mola screen capture failed");
            status.setVisibility(VISIBLE);
            status.setText(R.string.dem_mirror_rejected);
            releaseCapture();
        }
    }

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        if (lease != null) lease.detach();
    }

    @Override protected void onDetachedFromWindow() {
        close();
        super.onDetachedFromWindow();
    }

    void close() {
        if (closed) return;
        closed = true;
        if (split) me.aap.fermata.drive.DriveGuard.splitMapHidden(exit);
        else me.aap.fermata.drive.DriveGuard.phoneImageHidden(exit);
        screen.getHolder().removeCallback(this);
        handler.removeCallbacks(hideHint);
        if (control != null) control.close();
        control = null;
        if (pending != null && !pending.isDone()) pending.cancel();
        try { releaseCapture(); }
        finally { ProjectionService.stop(); }
    }

    private void releaseCapture() {
        MirrorSurfaceLease<Surface> owned = lease;
        lease = null;
        MediaProjection capture = projection;
        projection = null;
        try {
            if (owned != null) owned.close();
        } finally {
            if (capture != null) {
                try { capture.unregisterCallback(callback); }
                finally { capture.stop(); }
            }
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
