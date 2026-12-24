package dev.nonit0.orilla.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import dev.nonit0.orilla.Language;
import dev.nonit0.orilla.landscape.Landscape;
import dev.nonit0.orilla.landscape.Mover;
import dev.nonit0.orilla.scene.Scene;
import dev.nonit0.orilla.weather.Weather;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The landscape on the full screen. The bars go through the day; swiping the landscape moves to the next screen, which is already painted. */
final class LandscapeView extends View {
    interface Listener { void onPickMinute(int minute); void onMove(int step); void onAdd(); }
    /** Instead of a place, the screen for adding one. */
    static final int PLUS = -1;
    private static final class Sheet { Scene scene; Weather.Snapshot snapshot; Bitmap firstFrame; }

    private final Listener listener;
    /** The screens on either side: what they are, what they were painted with, and their drawing. */
    private final int[] sides = {PLUS, PLUS};
    private final String[] key = {"", ""};
    private final Sheet[] sheets = new Sheet[2];
    /** How far everything has been moved with the finger. */
    private float offset;
    private android.animation.ValueAnimator slide;
    private boolean turning;
    private android.view.VelocityTracker velocity;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile int requested = 0;
    private Weather.Snapshot snapshot;
    private int top;
    // What is showing right now
    private Scene scene;
    private Weather.Snapshot shownSnapshot;
    private Bitmap[] tiles;
    private int step = 0;
    private final Paint unfiltered = new Paint();
    private final Rect target = new Rect();
    private float x0, y0;
    private boolean dragging, onBars;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            // With people, cars or animals it repaints more often; the rest keeps its own pace
            int va = (int) (android.os.SystemClock.uptimeMillis() / 420);
            boolean moving = scene != null && !Landscape.movers(scene, 0).isEmpty();
            if (moving || va != step) { step = va; invalidate(); }
            postDelayed(this, moving ? 90 : 420);
        }
    };

    LandscapeView(Context c, Listener o) { super(c); listener = o; setFocusable(true); unfiltered.setFilterBitmap(false); }

    void setAnimating(boolean on) { removeCallbacks(tick); if (on) postDelayed(tick, 420); }
    void setNeighbors(int before, int despues) { sides[0] = before; sides[1] = despues; paintSides(); }
    private void paintSides() {
        if (snapshot == null || getWidth() == 0 || worker.isShutdown()) return;
        int w = getWidth() / Pixel.s + 1, h = getHeight() / Pixel.s, t = top;
        Scene.State light = snapshot.state;
        for (int k = 0; k < 2; k++) {
            int which = k, s = sides[k];
            String c = s + " " + (s == PLUS ? 0 : Weather.landscape(getContext(), s)) + " " + w + " " + h + " " + t + " " + (s == PLUS ? Scene.palette(light) : System.currentTimeMillis() / (10 * Weather.MINUTE));
            if (c.equals(key[k])) continue;
            key[k] = c; sheets[k] = null;
            worker.execute(() -> {
                Sheet n = new Sheet();
                n.snapshot = s == PLUS ? Weather.plusSnapshot(light) : now(s);
                n.scene = new Scene(w, h, n.snapshot.state, t);
                n.scene.live = true;
                n.firstFrame = Bitmap.createBitmap(n.scene.paint(0), w, h, Bitmap.Config.ARGB_8888);
                post(() -> { if (c.equals(key[which])) { sheets[which] = n; if (offset != 0) invalidate(); } });
            });
        }
    }
    private Weather.Snapshot now(int s) {
        long m = System.currentTimeMillis();
        Weather.Forecast o = Weather.forecast(getContext(), s);
        return Weather.snapshot(getContext(), s, o, o == null ? -1 : o.day(m), -1, m);
    }
    private void slideTo(float a, int ms, Runnable done) {
        slide = android.animation.ValueAnimator.ofFloat(offset, a).setDuration(ms);
        slide.setInterpolator(new android.view.animation.DecelerateInterpolator());
        slide.addUpdateListener(v -> { offset = (Float) v.getAnimatedValue(); invalidate(); });
        if (done != null) slide.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator x) { done.run(); } });
        slide.start();
    }
    private void release(float dx, float v) {
        int step = dx < 0 ? 1 : -1;
        float d = getResources().getDisplayMetrics().density;
        if (dx == 0 || Math.abs(dx) <= getWidth() / 3f && !(Math.abs(v) > 400 * d && v < 0 == dx < 0)) { slideTo(0, 150, null); return; }
        turning = true;
        slideTo(-step * getWidth(), 200, () -> {
            // The one next to it becomes the middle one, with no gap while its other frames are painted
            Sheet n = sheets[step > 0 ? 1 : 0];
            requested++;
            tiles = n == null ? null : new Bitmap[]{n.firstFrame};
            if (n != null) { scene = n.scene; shownSnapshot = n.snapshot; }
            offset = 0; turning = false;
            invalidate();
            listener.onMove(step);
        });
    }
    void close() { worker.shutdownNow(); }
    void put(Weather.Snapshot f, int topPx) {
        snapshot = f; top = (topPx + Pixel.s - 1) / Pixel.s;
        setContentDescription((f.state.hasData ? f.clock + ", " + f.state.degrees + Language.t(" grados, ", " degrees, ") : "") + f.text);
        request();
    }
    @Override protected void onSizeChanged(int a, int b, int c, int d) { request(); paintSides(); }

    private void request() {
        if (snapshot == null || getWidth() == 0 || worker.isShutdown()) return;
        int mine = ++requested, w = getWidth() / Pixel.s + 1, h = getHeight() / Pixel.s;
        Weather.Snapshot f = snapshot;
        int t = top;
        worker.execute(() -> {
            if (mine != requested) return;     // a newer one is already waiting
            Scene e = new Scene(w, h, f.state, t);
            e.live = true;
            Bitmap[] b = new Bitmap[Scene.FRAMES];
            for (int n = 0; n < b.length; n++) {
                if (n > 0 && mine != requested) return;
                b[n] = Bitmap.createBitmap(e.paint(n), w, h, Bitmap.Config.ARGB_8888);
                if (n == 0) post(() -> { if (turning || worker.isShutdown() || f != snapshot && f.state.skeleton != snapshot.state.skeleton) return; scene = e; shownSnapshot = f; tiles = b; invalidate(); });
            }
        });
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(Pixel.color(0));
        if (tiles != null) {
            Bitmap b = tiles[step % tiles.length];
            drawSheet(c, scene, shownSnapshot, b == null ? tiles[0] : b, offset);
        }
        if (offset == 0) return;
        Sheet n = sheets[offset < 0 ? 1 : 0];
        if (n != null) drawSheet(c, n.scene, n.snapshot, n.firstFrame, offset < 0 ? offset + getWidth() : offset - getWidth());
    }
    private void drawSheet(Canvas c, Scene e, Weather.Snapshot f, Bitmap b, float x) {
        int s = Pixel.s, i = c.save();
        c.translate(Math.round(x), 0);
        c.clipRect(0, 0, getWidth(), getHeight());
        c.drawColor(0xff000000 | e.pal[0]);
        target.set(0, 0, e.w * s, e.h * s);
        c.drawBitmap(b, null, target, unfiltered);
        for (Mover v : Landscape.movers(e, android.os.SystemClock.uptimeMillis() / 1000.0)) Painter.paste(c, v.sprite, e.pal, v.x, v.y, s);
        Painter.drawTexts(getContext(), c, e, f, s, e.h * s);
        c.restoreToCount(i);
    }

    private int minuteAt(float x) {
        float q = (x / Pixel.s - scene.margin) / (scene.w - 2 * scene.margin);
        return Math.max(0, Math.min(1430, Math.round(q * 144) * 10));
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (scene == null || snapshot == null) return super.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (turning) return false;
                if (slide != null) slide.cancel();
                x0 = e.getRawX() - offset; y0 = e.getY(); dragging = false;
                if (velocity != null) velocity.recycle();
                velocity = android.view.VelocityTracker.obtain();
                track(e);
                onBars = snapshot.state.temps != null && y0 > (scene.ground + 2) * Pixel.s;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - x0;
                track(e);
                if (!dragging && Math.abs(dx) > ViewConfiguration.get(getContext()).getScaledTouchSlop() && Math.abs(dx) > Math.abs(e.getY() - y0)) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging && onBars) listener.onPickMinute(minuteAt(e.getX()));
                else if (dragging) { offset = Math.max(-getWidth(), Math.min(getWidth(), dx)); invalidate(); }
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (offset != 0) release(0, 0);
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging && !onBars) { track(e); velocity.computeCurrentVelocity(1000); release(offset, velocity.getXVelocity()); }
                else if (offset != 0) release(0, 0);
                else if (!dragging && onBars) { listener.onPickMinute(minuteAt(e.getX()) / 60 * 60); performClick(); }
                else if (!dragging && snapshot.state.skeleton) performClick();
                return true;
            default: return true;
        }
    }
    /** Velocity is measured in screen coordinates, like the drag. */
    private void track(MotionEvent e) {
        if (velocity == null) return;
        MotionEvent x = MotionEvent.obtain(e);
        x.setLocation(e.getRawX(), e.getRawY());
        velocity.addMovement(x);
        x.recycle();
    }
    @Override public boolean performClick() {
        if (snapshot != null && snapshot.state.skeleton) listener.onAdd();
        return super.performClick();
    }

    // With a screen reader or a keyboard it moves hour by hour
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        if (snapshot != null && snapshot.state.skeleton) { i.setClassName("android.widget.Button"); i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK); return; }
        i.setClassName("android.widget.SeekBar");
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, Bundle b) {
        if (a == AccessibilityNodeInfo.ACTION_CLICK && snapshot != null && snapshot.state.skeleton) return performClick();
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return hour(1);
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return hour(-1);
        return super.performAccessibilityAction(a, b);
    }
    @Override public boolean onKeyDown(int k, android.view.KeyEvent e) {
        if (snapshot != null && snapshot.state.skeleton && (k == android.view.KeyEvent.KEYCODE_ENTER || k == android.view.KeyEvent.KEYCODE_DPAD_CENTER)) return performClick();
        if (k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) return hour(1);
        if (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT) return hour(-1);
        return super.onKeyDown(k, e);
    }
    private boolean hour(int d) {
        if (snapshot == null || snapshot.state.temps == null) return false;
        listener.onPickMinute(Math.max(0, Math.min(23, snapshot.state.hour + d)) * 60);
        return true;
    }
}
