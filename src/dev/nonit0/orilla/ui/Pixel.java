package dev.nonit0.orilla.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import dev.nonit0.orilla.scene.Scene;
import dev.nonit0.orilla.scene.Sprite;

/** Parts shared by the screens: font, frames and drawings. Everything takes its color from the current palette. */
final class Pixel {
    /** Text tones. INK is for letters on a light background. */
    static final int LIGHT = 5, SOFT = 4, INK = 0, COLD = Scene.RAIN_BLUE, WARM = Scene.CAT;
    static int[] pal = Scene.ramps(3)[Scene.SKY];
    /** Side of one pixel of the drawing, in screen pixels. */
    static int s = 5;

    static int color(int v) { return 0xff000000 | pal[v]; }
    static int mix(int a, int b, float f) {
        int r = 0;
        for (int d = 0; d < 24; d += 8) r |= Math.round((a >> d & 255) + ((b >> d & 255) - (a >> d & 255)) * f) << d;
        return 0xff000000 | r;
    }

    static TextView text(Context c, String t, int sp, int tone) {
        TextView v = new TextView(c);
        v.setTypeface(Painter.font(c));
        v.setText(t); v.setTextSize(sp); v.setTag(tone); v.setTextColor(color(tone));
        v.setIncludeFontPadding(false);
        return v;
    }
    static TextView button(Context c, String t, boolean primary, View.OnClickListener height) {
        TextView b = text(c, t, 20, primary ? INK : LIGHT);
        float d = c.getResources().getDisplayMetrics().density;
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(Math.round(52 * d));
        b.setPadding(Math.round(16 * d), Math.round(8 * d), Math.round(16 * d), Math.round(12 * d));
        b.setBackground(new Frame(primary ? Frame.FILLED : Frame.BUTTON));
        b.setFocusable(true);
        b.setAccessibilityDelegate(AS_BUTTON);
        b.setOnClickListener(height);
        return b;
    }
    static final View.AccessibilityDelegate AS_BUTTON = new View.AccessibilityDelegate() {
        @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(v, i);
            i.setClassName("android.widget.Button");
        }
    };
    /** Colors everything again when the palette changes. */
    static void retint(View v) {
        if (v instanceof TextView && v.getTag() instanceof Integer) ((TextView) v).setTextColor(color((Integer) v.getTag()));
        if (v.getBackground() instanceof Frame) v.getBackground().invalidateSelf();
        v.invalidate();
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) retint(((ViewGroup) v).getChildAt(i));
    }

    /** Box with stepped corners and a bottom edge, like a wooden board. */
    static final class Frame extends Drawable {
        static final int BOARD = 0, BUTTON = 1, FILLED = 2;
        int kind;
        private boolean pressed;
        private final Paint p = new Paint();
        Frame(int kind) { this.kind = kind; }
        @Override public boolean isStateful() { return kind != BOARD; }
        @Override protected boolean onStateChange(int[] e) {
            boolean x = false;
            for (int i : e) x |= i == android.R.attr.state_pressed || i == android.R.attr.state_focused;
            if (x == pressed) return false;
            pressed = x; invalidateSelf();
            return true;
        }
        @Override public void draw(Canvas c) {
            float l = getBounds().left, t = getBounds().top, r = getBounds().right, b = getBounds().bottom;
            int face = kind == FILLED ? color(5) : mix(pal[0], pal[1], kind == BUTTON ? .75f : .38f);
            int side = kind == FILLED ? mix(pal[4], pal[3], .5f) : mix(pal[0], 0, .35f);
            if (pressed) face = kind == FILLED ? color(4) : color(1);
            box(c, l, t + s, r, b, side);
            box(c, l, t + (pressed ? s : 0), r, b - (pressed ? 0 : s), face);
        }
        private void box(Canvas c, float l, float t, float r, float b, int color) {
            p.setColor(color);
            c.drawRect(l + 2 * s, t, r - 2 * s, b, p);
            c.drawRect(l + s, t + s, r - s, b - s, p);
            c.drawRect(l, t + 2 * s, r, b - 2 * s, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    interface Source { Sprite draw(int cells); }

    /** View that shows a Sprite. With a free width it measures the same as the drawing; otherwise it asks the drawing to fill the cells available. */
    static final class SpriteView extends View {
        private Source f;
        SpriteView(Context c, Source f) { super(c); this.f = f; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void put(Source f) { this.f = f; requestLayout(); invalidate(); }
        @Override protected void onMeasure(int a, int b) {
            boolean fixed = MeasureSpec.getMode(a) == MeasureSpec.EXACTLY;
            Sprite q = f.draw(fixed ? Math.max(8, MeasureSpec.getSize(a) / s) : 0);
            setMeasuredDimension(fixed ? MeasureSpec.getSize(a) : q.w * s, q.h * s);
        }
        @Override protected void onDraw(Canvas c) { Painter.paste(c, f.draw(Math.max(8, getWidth() / s)), pal, 0, 0, s); }
    }
}
