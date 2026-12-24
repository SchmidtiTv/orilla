package dev.nonit0.orilla.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.nonit0.orilla.Language;
import dev.nonit0.orilla.places.Places;
import dev.nonit0.orilla.scene.Drawings;
import dev.nonit0.orilla.scene.Scene;
import dev.nonit0.orilla.scene.Sprite;
import dev.nonit0.orilla.update.AppUpdater;
import dev.nonit0.orilla.weather.Advice;
import dev.nonit0.orilla.weather.Astronomy;
import dev.nonit0.orilla.weather.Weather;
import dev.nonit0.orilla.widget.Widget;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** The app: the landscape on top, explored with a finger, and below it the data for the selected hour. */
public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Weather.Forecast o;
    private int place;
    /** Widget the app was opened from, or 0. */
    private int fromWidget;
    /** The settings were opened and we are coming back. */
    private boolean returning;
    /** On the "+" screen, which goes after the last place and before the first. */
    private boolean onPlus;
    private List<Integer> places;
    /** Day selected in the list of the forecast (-1, today) and minute of the day (-1, now). */
    private int day = -1, minute = -1;
    private int beat = 0, topPx = 0, paintedDay = -9, paintedHour = -9;
    private int[] paintedPal;
    private boolean visible;
    /** Place being downloaded, or -1. */
    private int fetching = -1;
    private int playback = -1;

    private LandscapeView landscape;
    private ScrollView sc;
    private View veil, placeArea;
    private LinearLayout content, stripRow, week, controls;
    private HorizontalScrollView strip;
    private TextView nowButton, dayTitle, adviceTitle, adviceDetail, sunText, moonText, state, updateButton, empty;
    private Pixel.SpriteView cat, dots, play, sunSprite, moonSprite;
    private Advice advice = new Advice();
    private final List<View> cells = new ArrayList<>();
    private final List<View> dayRows = new ArrayList<>();
    private final TextView[] gaugeTexts = new TextView[6], gaugeDetails = new TextView[6];
    private final Pixel.SpriteView[] gaugeSprites = new Pixel.SpriteView[6];
    private View[] withData;
    private LinearLayout newVersion, plus;
    private TextView newVersionText, newVersionButton;
    /** New version dialog, or null if it is not showing. */
    private Dialog dialog;
    private TextView dialogText, dialogButton;

    private final Runnable tick = new Runnable() {
        @Override public void run() { beat++; cat.invalidate(); gaugeSprites[1].invalidate(); handler.postDelayed(this, 600); }
    };
    private final Runnable advance = new Runnable() {
        @Override public void run() {
            playback += 20;
            if (playback >= 1440) { stop(); minute = -1; if (day != today()) minute = 12 * 60; paint(); return; }
            minute = playback;
            paint();
            handler.postDelayed(this, 110);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) { day = b.getInt("day", -1); minute = b.getInt("minute", -1); onPlus = b.getBoolean("onPlus"); fromWidget = b.getInt("widget"); }
        if (b == null) readIntent(getIntent());
        places = Places.all(this);
        place = Places.viewed(this);
        int width = getResources().getDisplayMetrics().widthPixels, height = getResources().getDisplayMetrics().heightPixels;
        boolean wide = width > height || width / getResources().getDisplayMetrics().density >= 700;
        int cellsToPx = wide ? width * 9 / 20 : width;
        Pixel.s = Math.max(1, Math.round(Math.min(cellsToPx, dp(480)) / 195f));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipToPadding(false);
        content.setPadding(dp(16), dp(8), dp(16), dp(24));
        FrameLayout scenery = scenery();
        buildContent();
        sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        veil = new View(this);
        FrameLayout root = new FrameLayout(this);
        if (wide) {
            sc.addView(content);
            LinearLayout l = new LinearLayout(this);
            l.addView(scenery, new LinearLayout.LayoutParams(0, -1, 9));
            l.addView(sc, new LinearLayout.LayoutParams(0, -1, 11));
            root.addView(l);
        } else {
            LinearLayout l = new LinearLayout(this);
            l.setOrientation(LinearLayout.VERTICAL);
            // Part of what is below is left showing, so it is clear that there is more
            l.addView(scenery, new LinearLayout.LayoutParams(-1, Math.round(height * .6f)));
            l.addView(content);
            sc.addView(l);
            root.addView(sc);
            root.addView(veil, new FrameLayout.LayoutParams(-1, 0));
            veil.setVisibility(View.INVISIBLE);
            sc.setOnScrollChangeListener((v, x, y, ox, oy) -> veil.setVisibility(y > scenery.getHeight() - topPx ? View.VISIBLE : View.INVISIBLE));
        }
        root.setOnApplyWindowInsetsListener((v, in) -> {
            topPx = in.getSystemWindowInsetTop();
            // In landscape orientation there is no veil: the scene does not go under the status bar
            if (!wide) { veil.getLayoutParams().height = topPx; veil.requestLayout(); }
            content.setPadding(dp(16), dp(8) + (wide ? topPx : 0), dp(16) + (wide ? in.getSystemWindowInsetRight() : 0), dp(24) + in.getSystemWindowInsetBottom());
            ((FrameLayout.LayoutParams) placeArea.getLayoutParams()).topMargin = topPx;
            scenery.requestLayout();
            paint();
            return in;
        });
        setContentView(root);
        o = Weather.forecast(this, place);
        paint();
    }
    private void readIntent(Intent i) {
        fromWidget = i.getIntExtra("widget", 0);
        if (i.hasExtra("place")) Places.setViewed(this, i.getIntExtra("place", 0));
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("day", day); b.putInt("minute", minute); b.putBoolean("onPlus", onPlus); b.putInt("widget", fromWidget); }
    @Override protected void onActivityResult(int q, int r, Intent i) { if (r == RESULT_OK) { onPlus = false; day = minute = -1; sc.scrollTo(0, 0); } }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); readIntent(i); stop(); onPlus = false; day = minute = -1; sc.scrollTo(0, 0); }
    @Override protected void onResume() {
        super.onResume();
        visible = true;
        returning = false;
        places = Places.all(this);
        if (!roomForMore()) onPlus = false;
        if (place != Places.viewed(this)) { onPlus = false; place = Places.viewed(this); day = minute = -1; sc.scrollTo(0, 0); }
        o = Weather.forecast(this, place);
        paintedDay = -9;
        paint();
        landscape.setAnimating(true);
        handler.post(tick);
        update(10 * Weather.MINUTE);
        new Thread(() -> {
            if (!Places.followDevice(getApplicationContext())) return;
            int s = Places.here(this);
            runOnUiThread(() -> { if (visible && place == s) { o = null; day = minute = -1; paintedDay = -9; fetching = -1; paint(); update(0); } });
        }).start();
        AppUpdater.listener = this::paintNewVersion;
        paintNewVersion();
        if (AppUpdater.shouldCheck(this)) new Thread(() -> { AppUpdater.check(getApplicationContext()); runOnUiThread(this::paintNewVersion); }).start();
    }
    @Override protected void onStart() { super.onStart(); AppUpdater.foreground++; }
    @Override protected void onStop() { super.onStop(); AppUpdater.foreground--; if (!returning && !isChangingConfigurations()) fromWidget = 0; }

    private void paintNewVersion() {
        String v = AppUpdater.available(this);
        newVersion.setVisibility(v == null ? View.GONE : View.VISIBLE);
        if (v == null) return;
        newVersionText.setText(Language.t("Hay una versión nueva de Orilla, la ", "There is a new version of Orilla, ") + v + "." + (AppUpdater.error.isEmpty() ? "" : " " + AppUpdater.error));
        newVersionButton.setText(Language.t("Instalar la ", "Install ") + v);
        newVersionButton.setEnabled(true);
        if (dialog == null && visible && AppUpdater.shouldPrompt(this)) openDialog();
        if (dialog == null) return;
        dialogText.setText(AppUpdater.error.isEmpty() ? Language.t("Ya está la ", "Version ") + v + Language.t(" y tú tienes la ", " is out and you have ") + AppUpdater.installed(this) + Language.t(". Tus sitios y tus widgets se quedan como están.", ". Your places and widgets stay as they are.") : AppUpdater.error);
        dialogButton.setText(Language.t("Actualizar", "Update"));
        dialogButton.setEnabled(true);
    }
    /** It stays open during the download, to show that it is working on it and whether it fails. */
    private void openDialog() {
        dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = board(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new Pixel.SpriteView(this, w -> Drawings.cat(advice.item, false, 0)));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = dp(12);
        row.addView(title(Language.t("Hay una Orilla nueva", "There is a new Orilla")), tp);
        l.addView(row);
        dialogText = Pixel.text(this, "", 20, Pixel.LIGHT);
        dialogText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(dialogText, below(14));
        dialogButton = Pixel.button(this, "", true, v -> install());
        l.addView(dialogButton, below(18));
        l.addView(Pixel.button(this, Language.t("Ahora no", "Not now"), false, v -> dialog.cancel()), below(8));
        l.addView(Pixel.button(this, Language.t("No avisar más de esta", "Skip this version"), false, v -> { AppUpdater.mute(this); dialog.cancel(); }), below(8));
        ScrollView box = new ScrollView(this);
        box.addView(l);
        dialog.setContentView(box);
        // Tapping outside or going back counts as "Not now"
        dialog.setOnCancelListener(d -> { AppUpdater.postponed = AppUpdater.available(this); dialog = null; });
        Window w = dialog.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(.6f);
        dialog.show();
        w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(420)), -2);
    }
    private void install() {
        for (TextView b : new TextView[]{newVersionButton, dialogButton}) if (b != null) { b.setEnabled(false); b.setText(Language.t("Bajando…", "Downloading…")); }
        AppUpdater.error = "";
        new Thread(() -> {
            try { AppUpdater.install(getApplicationContext(), true); }
            catch (java.io.IOException e) { runOnUiThread(() -> { AppUpdater.error = Language.t("No he podido bajarla. Mira la conexión.", "Could not download it. Check your connection."); paintNewVersion(); }); }
        }).start();
    }
    @Override protected void onPause() {
        super.onPause();
        visible = false;
        android.content.Context c = getApplicationContext();
        int w = fromWidget, s = place;
        if (places.contains(s)) new Thread(() -> Widget.follow(c, w, s)).start();
        AppUpdater.listener = null;
        stop();
        handler.removeCallbacks(tick);
        landscape.setAnimating(false);
    }
    @Override protected void onDestroy() { super.onDestroy(); landscape.close(); if (dialog != null) dialog.dismiss(); }

    private void update(long maxAge) {
        if (fetching == place) return;
        int mine = fetching = place;
        updateButton.setText(Language.t("Actualizando…", "Updating…"));
        new Thread(() -> {
            boolean ok = Widget.refresh(getApplicationContext(), Collections.singleton(mine), true, maxAge);
            Weather.Forecast n = Weather.forecast(this, mine);
            runOnUiThread(() -> {
                if (fetching == mine) fetching = -1;
                if (place != mine) return;
                o = n; paintedDay = -9;
                updateButton.setText(Language.t("Actualizar", "Update"));
                paint();
                if (!ok && !onPlus) state.setText(Language.t("No he podido bajar los datos. Mira la conexión y vuelve a probar.", "Could not download the data. Check your connection and try again."));
            });
        }).start();
    }

    private boolean roomForMore() { return places.size() < Places.LIMIT; }
    /** The screens go in a circle: the places and, if there is room for another, the "+" one. */
    private int which() { return onPlus ? places.size() : places.indexOf(place); }
    private int neighbor(int step) {
        int i = Math.floorMod(which() + step, places.size() + (roomForMore() ? 1 : 0));
        return i == places.size() ? LandscapeView.PLUS : places.get(i);
    }
    private void switchTo(int step) {
        int va = neighbor(step);
        stop();
        day = minute = -1; paintedDay = -9;
        onPlus = va == LandscapeView.PLUS;
        if (onPlus) {
            paint();
            landscape.announceForAccessibility(Language.t("Añadir un sitio", "Add a place"));
            return;
        }
        place = va;
        Places.setViewed(this, place);
        o = Weather.forecast(this, place);
        paint();
        updateButton.setText(Language.t("Actualizar", "Update"));
        landscape.announceForAccessibility(Weather.placeName(this, place));
        update(10 * Weather.MINUTE);
    }

    // ---------- building the views ----------
    private FrameLayout scenery() {
        FrameLayout f = new FrameLayout(this);
        landscape = new LandscapeView(this, new LandscapeView.Listener() {
            @Override public void onPickMinute(int m) { stop(); minute = m; paint(); }
            @Override public void onMove(int step) { switchTo(step); }
            @Override public void onAdd() { addPlace(); }
        });
        f.addView(landscape, new FrameLayout.LayoutParams(-1, -1));
        // The landscape writes the name of the city; its touch area goes on top
        View openSettings = new View(this);
        placeArea = openSettings;
        openSettings.setContentDescription(Language.t("Tus sitios", "Your places"));
        openSettings.setAccessibilityDelegate(Pixel.AS_BUTTON);
        openSettings.setOnClickListener(v -> openSettings());
        f.addView(openSettings, new FrameLayout.LayoutParams(cellsToPx(95), Math.max(dp(48), 30 * Pixel.s)));

        controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        nowButton = Pixel.button(this, Language.t("Ahora", "Now"), false, v -> { stop(); day = minute = -1; paint(); });
        nowButton.setMinHeight(dp(48));
        controls.addView(nowButton);
        controls.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        dots = new Pixel.SpriteView(this, w -> Drawings.dots(places.size(), which(), roomForMore()));
        FrameLayout pb = new FrameLayout(this);
        pb.setBackground(new Pixel.Frame(Pixel.Frame.BUTTON));
        pb.setContentDescription(Language.t("Pasar el día entero", "Play the whole day"));
        pb.setAccessibilityDelegate(Pixel.AS_BUTTON);
        pb.setOnClickListener(v -> {
            if (playback >= 0) { stop(); paint(); return; }
            if (o == null) return;
            playback = -20;
            handler.post(advance);
        });
        play = new Pixel.SpriteView(this, w -> playback >= 0 ? Drawings.pause(5) : Drawings.play(5));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        pb.addView(play, pp);
        controls.addView(pb, new LinearLayout.LayoutParams(dp(56), dp(48)));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        p.leftMargin = p.rightMargin = 12 * Pixel.s;
        p.bottomMargin = 46 * Pixel.s;
        f.addView(controls, p);
        // The dots are centered on the screen, level with the controls
        FrameLayout.LayoutParams pu = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        pu.bottomMargin = 46 * Pixel.s + dp(24) - 3 * Pixel.s;
        f.addView(dots, pu);
        return f;
    }

    private void buildContent() {
        newVersion = board(LinearLayout.VERTICAL);
        newVersionText = Pixel.text(this, "", 20, Pixel.LIGHT);
        newVersionText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        newVersionButton = Pixel.button(this, "", true, v -> install());
        newVersion.addView(newVersionText); newVersion.addView(newVersionButton, below(12));
        content.addView(newVersion, below(8));

        empty = Pixel.text(this, Language.t("Todavía no hay datos. En cuanto haya conexión aparecerá aquí el tiempo.", "No data yet. The weather will show up here once you are online."), 20, Pixel.LIGHT);
        content.addView(empty, below(12));

        plus = new LinearLayout(this);
        plus.setOrientation(LinearLayout.VERTICAL);
        TextView mt = Pixel.text(this, Language.t("Busca una ciudad o un pueblo y tendrá aquí su propio paisaje.", "Search for a city or town and it will have its own landscape here."), 20, Pixel.LIGHT);
        plus.addView(mt);
        plus.addView(Pixel.button(this, Language.t("Buscar un sitio", "Find a place"), true, v -> addPlace()), below(14));
        plus.addView(new Pixel.SpriteView(this, w -> Drawings.placeholders(w == 0 ? 60 : w)), below(20));
        content.addView(plus, below(8));

        dayTitle = title("");
        content.addView(dayTitle, below(8));
        strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setClipToPadding(false);
        strip.setPadding(dp(16), 0, dp(16), 0);
        stripRow = new LinearLayout(this);
        strip.addView(stripRow);
        LinearLayout.LayoutParams t = below(8);
        t.leftMargin = t.rightMargin = -dp(16);
        content.addView(strip, t);
        for (int h = 0; h < 24; h++) {
            int hour = h;
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(0, dp(10), 0, dp(12));
            c.setBackground(new Pixel.Frame(Pixel.Frame.BOARD));
            c.addView(Pixel.text(this, "", 18, Pixel.SOFT));
            c.addView(new Pixel.SpriteView(this, w -> new Sprite(17, 14)), above(-2, 8));
            c.addView(Pixel.text(this, "", 22, Pixel.LIGHT), above(-2, 6));
            c.addView(Pixel.text(this, "", 16, Pixel.COLD), above(-2, 4));
            c.setAccessibilityDelegate(Pixel.AS_BUTTON);
            c.setOnClickListener(v -> { stop(); minute = hour * 60; paint(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.max(dp(58), 21 * Pixel.s), -2);
            if (h > 0) p.leftMargin = dp(4);
            for (int k : new int[]{0, 2, 3}) ((TextView) c.getChildAt(k)).setGravity(Gravity.CENTER);
            stripRow.addView(c, p);
            cells.add(c);
        }

        // The cat
        LinearLayout g = board(LinearLayout.HORIZONTAL);
        g.setGravity(Gravity.CENTER_VERTICAL);
        cat = new Pixel.SpriteView(this, w -> Drawings.cat(advice.item, advice.asleep, beat % 9 == 8 ? 3 : beat / 3 % 2 * 2));
        g.addView(cat);
        LinearLayout gt = new LinearLayout(this);
        gt.setOrientation(LinearLayout.VERTICAL);
        adviceTitle = Pixel.text(this, "", 24, Pixel.LIGHT);
        adviceDetail = Pixel.text(this, "", 18, Pixel.SOFT);
        gt.addView(adviceTitle); gt.addView(adviceDetail, below(6));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
        gp.leftMargin = dp(12);
        g.addView(gt, gp);
        content.addView(g, below(16));

        TextView ts = title(Language.t("La semana", "The week"));
        content.addView(ts, below(28));
        week = new LinearLayout(this);
        week.setOrientation(LinearLayout.VERTICAL);
        content.addView(week, below(8));

        TextView tc = title(Language.t("Sol y luna", "Sun and moon"));
        content.addView(tc, below(28));
        LinearLayout sky = board(LinearLayout.VERTICAL);
        sunSprite = new Pixel.SpriteView(this, w -> new Sprite(w, 40));
        sky.addView(sunSprite, new LinearLayout.LayoutParams(-1, -2));
        sunText = Pixel.text(this, "", 18, Pixel.LIGHT);
        sky.addView(sunText, below(10));
        LinearLayout moonRow = new LinearLayout(this);
        moonRow.setGravity(Gravity.CENTER_VERTICAL);
        moonSprite = new Pixel.SpriteView(this, w -> Drawings.moon(.5f));
        moonRow.addView(moonSprite);
        moonText = Pixel.text(this, "", 18, Pixel.LIGHT);
        moonText.setLineSpacing(dp(4), 1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(16);
        moonRow.addView(moonText, lp);
        sky.addView(moonRow, below(18));
        content.addView(sky, below(8));

        TextView tm = title(Language.t("El aire a esa hora", "The air at that hour"));
        content.addView(tm, below(28));
        LinearLayout gauges = new LinearLayout(this);
        gauges.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < 6; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                gauges.addView(row, below(i == 0 ? 0 : 8));
            }
            LinearLayout c = board(LinearLayout.VERTICAL);
            gaugeSprites[i] = new Pixel.SpriteView(this, w -> new Sprite(46, 26));
            gaugeTexts[i] = Pixel.text(this, "", 22, Pixel.LIGHT);
            gaugeDetails[i] = Pixel.text(this, "", 17, Pixel.SOFT);
            c.addView(gaugeSprites[i], new LinearLayout.LayoutParams(-2, -2));
            c.addView(gaugeTexts[i], below(12)); c.addView(gaugeDetails[i], below(4));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % 2 == 1) p.leftMargin = dp(8);
            row.addView(c, p);
        }
        content.addView(gauges, below(8));
        withData = new View[]{dayTitle, strip, g, ts, week, tc, sky, tm, gauges, controls};

        state = Pixel.text(this, "", 17, Pixel.SOFT);
        content.addView(state, below(28));
        LinearLayout footer = new LinearLayout(this);
        updateButton = Pixel.button(this, Language.t("Actualizar", "Update"), false, v -> update(0));
        footer.addView(updateButton, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
        q.leftMargin = dp(8);
        footer.addView(Pixel.button(this, Language.t("Sitios y ajustes", "Places and settings"), false, v -> openSettings()), q);
        content.addView(footer, below(12));
        TextView cred = Pixel.text(this, Language.t("Datos de Open-Meteo.com (CC BY 4.0) y CAMS", "Data from Open-Meteo.com (CC BY 4.0) and CAMS"), 17, Pixel.SOFT);
        cred.setGravity(Gravity.CENTER_VERTICAL);
        cred.setMinHeight(dp(48));
        cred.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))); } catch (android.content.ActivityNotFoundException e) { /* sin navegador */ }
        });
        content.addView(cred, below(8));
    }

    // ---------- painting ----------
    private int today() { return o == null ? -1 : o.day(System.currentTimeMillis()); }
    private void stop() { handler.removeCallbacks(advance); if (playback >= 0) { playback = -1; } play.invalidate(); }

    private void paint() {
        long now = System.currentTimeMillis();
        int today = today(), d = day >= 0 && o != null && o.isValid(day) ? day : today;
        if (o != null && d != today && minute < 0) minute = 12 * 60;
        Weather.Snapshot f = Weather.snapshot(this, place, o, d, minute, now);
        Pixel.pal = Scene.pal(f.state);
        if (onPlus) f = Weather.plusSnapshot(f.state);
        landscape.put(f, topPx);
        landscape.setNeighbors(neighbor(-1), neighbor(1));
        placeArea.setVisibility(onPlus ? View.GONE : View.VISIBLE);
        plus.setVisibility(onPlus ? View.VISIBLE : View.GONE);
        for (View v : new View[]{state, updateButton}) v.setVisibility(onPlus ? View.GONE : View.VISIBLE);
        dots.requestLayout(); dots.invalidate();
        play.invalidate();
        boolean available = f.state.hasData;
        for (View v : withData) v.setVisibility(available ? View.VISIBLE : View.GONE);
        empty.setVisibility(available || onPlus ? View.GONE : View.VISIBLE);
        boolean switchTo = Pixel.pal != paintedPal;
        if (available) {
            int h = f.state.hour;
            nowButton.setVisibility(minute >= 0 || d != today ? View.VISIBLE : View.INVISIBLE);
            boolean otherDay = d != paintedDay;
            if (otherDay) { paintStrip(d, today); paintWeek(d, today); }
            if (otherDay || h != paintedHour) { paintHour(d, h, f, now); switchTo = true; }
            paintSun(d, minute < 0 ? o.minute(now) : minute);
            paintedDay = d; paintedHour = h;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(o.fetchedAt);
            state.setText(Language.t("Actualizado a las ", "Updated at ") + Weather.clock(o.fetchedAt, c.getTimeZone()) + (now - o.fetchedAt > 20 * Weather.HOUR ? Language.t(" del ", " on ") + Weather.date(o.fetchedAt, c.getTimeZone(), true) : ""));
        } else state.setText(f.text);
        if (switchTo) {
            paintedPal = Pixel.pal;
            View r = (View) sc.getParent();
            r.getRootView().setBackgroundColor(Pixel.color(0));
            veil.setBackgroundColor(Pixel.color(0));
            Pixel.retint(sc); Pixel.retint(controls);
            if (dialog != null) Pixel.retint(dialog.getWindow().getDecorView());
        }
    }

    private void paintStrip(int d, int today) {
        dayTitle.setText(dayName(d, today, true) + ", " + degrees(o.dayValue("temperature_2m_min", d)) + Language.t(" a ", " to ") + degrees(o.dayValue("temperature_2m_max", d)));
        boolean wet = false;
        for (int h = 0; h < 24; h++) wet |= o.value("precipitation_probability", o.slot(d, h)) >= 5;
        for (int h = 0; h < 24; h++) {
            int i = o.slot(d, h), code = (int) o.value("weather_code", i);
            boolean night = o.night(o.instant(d, h * 60));
            LinearLayout c = (LinearLayout) cells.get(h);
            double p = o.value("precipitation_probability", i);
            ((TextView) c.getChildAt(0)).setText(h + ":00");
            ((Pixel.SpriteView) c.getChildAt(1)).put(w -> Drawings.weather(code, night));
            ((TextView) c.getChildAt(2)).setText(degrees(o.value("temperature_2m", i)));
            ((TextView) c.getChildAt(3)).setText(p >= 5 ? Math.round(p) + " %" : " ");
            c.getChildAt(3).setVisibility(wet ? View.VISIBLE : View.GONE);
            c.setContentDescription(h + ":00, " + Weather.name(code, night) + ", " + degrees(o.value("temperature_2m", i)) + (p >= 5 ? Language.t(", lluvia ", ", rain ") + Math.round(p) + " %" : ""));
        }
    }

    private void paintWeek(int d, int today) {
        week.removeAllViews();
        dayRows.clear();
        double mn = 99, mx = -99;
        for (int i = 0; i < o.dayCount(); i++) if (o.isValid(i)) { mn = Math.min(mn, o.dayValue("temperature_2m_min", i)); mx = Math.max(mx, o.dayValue("temperature_2m_max", i)); }
        double base = mn, span = Math.max(1, mx - mn);
        for (int i = 0; i < o.dayCount(); i++) {
            if (!o.isValid(i)) continue;
            int which = i, code = (int) o.dayValue("weather_code", i);
            double a = o.dayValue("temperature_2m_min", i), b = o.dayValue("temperature_2m_max", i), p = o.dayValue("precipitation_probability_max", i);
            LinearLayout l = new LinearLayout(this);
            l.setGravity(Gravity.CENTER_VERTICAL);
            l.setPadding(dp(12), dp(6), dp(12), dp(8));
            l.setMinimumHeight(dp(52));
            boolean selected = i == d;
            l.setBackground(new Pixel.Frame(selected ? Pixel.Frame.BUTTON : Pixel.Frame.BOARD));
            l.addView(Pixel.text(this, dayName(i, today, false), 20, i < today ? Pixel.SOFT : Pixel.LIGHT), new LinearLayout.LayoutParams(0, -2, Language.isSpanish() ? 1.1f : 1.5f));
            l.addView(new Pixel.SpriteView(this, w -> Drawings.weather(code, false)));
            TextView ll = Pixel.text(this, p >= 5 ? Math.round(p) + " %" : "", 17, Pixel.COLD);
            ll.setGravity(Gravity.CENTER);
            l.addView(ll, new LinearLayout.LayoutParams(0, -2, .9f));
            TextView ta = Pixel.text(this, degrees(a), 20, Pixel.COLD), tb = Pixel.text(this, degrees(b), 20, Pixel.WARM);
            ta.setGravity(Gravity.END); tb.setGravity(Gravity.END);
            l.addView(ta, new LinearLayout.LayoutParams(0, -2, .6f));
            float x = (float) ((a - base) / span), y = (float) ((b - base) / span);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, Language.isSpanish() ? 1.5f : 1.1f);
            tp.leftMargin = tp.rightMargin = dp(8);
            l.addView(new Pixel.SpriteView(this, w -> Drawings.range(w == 0 ? 20 : w, x, y, -1)), tp);
            l.addView(tb, new LinearLayout.LayoutParams(0, -2, .6f));
            l.setContentDescription(dayName(i, today, true) + ", " + Weather.name(code, false) + Language.t(", de ", ", ") + degrees(a) + Language.t(" a ", " to ") + degrees(b) + (p >= 5 ? Language.t(", lluvia ", ", rain ") + Math.round(p) + " %" : ""));
            l.setSelected(selected);
            l.setAccessibilityDelegate(Pixel.AS_BUTTON);
            l.setOnClickListener(v -> {
                stop();
                day = which; minute = which == today() ? -1 : 12 * 60;
                paint();
                sc.smoothScrollTo(0, 0);
            });
            week.addView(l, below(i == 0 ? 0 : 4));
            dayRows.add(l);
        }
    }

    private void paintSun(int d, int min) {
        float a = o.minute(o.sunrise(d)) / 1440f, b = o.minute(o.sunset(d)) / 1440f, f = min / 1440f;
        sunSprite.put(w -> Drawings.sunPath(w, a, b, f));
    }

    private void paintHour(int d, int h, Weather.Snapshot f, long now) {
        for (int k = 0; k < 24; k++) {
            LinearLayout c = (LinearLayout) cells.get(k);
            boolean on = k == h;
            c.setBackground(new Pixel.Frame(on ? Pixel.Frame.BUTTON : Pixel.Frame.BOARD));
            c.setSelected(on);
            c.getChildAt(0).setTag(on ? Pixel.LIGHT : Pixel.SOFT);
        }
        View c = cells.get(h);
        strip.post(() -> { if (playback >= 0) strip.scrollTo(c.getLeft() - (strip.getWidth() - c.getWidth()) / 2, 0); else strip.smoothScrollTo(c.getLeft() - (strip.getWidth() - c.getWidth()) / 2, 0); });

        long instant = o.instant(d, h * 60);
        boolean night = o.night(instant);
        advice = Advice.forHour(o, d, h, night, now);
        cat.requestLayout();
        adviceTitle.setText(advice.title); adviceDetail.setText(advice.detail);

        long sunrise = o.sunrise(d), sunset = o.sunset(d), daylight = (sunset - sunrise) / Weather.MINUTE;
        sunText.setText(sunset > sunrise ? Language.t("Sale a las ", "Rises at ") + Weather.clock(sunrise, o.zone) + Language.t(" y se pone a las ", " and sets at ") + Weather.clock(sunset, o.zone) + Language.t(". Son ", ". That is ") + daylight / 60 + " h " + daylight % 60 + Language.t(" min de luz.", " min of daylight.")
            : Language.t("Hoy el sol no sale o no se pone.", "The sun does not rise or does not set today."));
        float phase = Astronomy.phase(o.instant(d, 12 * 60));
        long[] l = Astronomy.moon(o.startOf(d), o.startOf(d + 1), o.lat, o.lon);
        moonSprite.put(w -> Drawings.moon(phase));
        String s1 = l[0] == 0 ? "" : Language.t("Sale a las ", "Rises at ") + rounded(l[0]), s2 = l[1] == 0 ? "" : Language.t("Se pone a las ", "Sets at ") + rounded(l[1]);
        moonText.setText(Astronomy.name(phase) + (s1.isEmpty() || !s2.isEmpty() && l[1] < l[0] ? linea(s2) + linea(s1) : linea(s1) + linea(s2)));

        int i = o.slot(d, h);
        double uv = o.value("uv_index", i), humidity = o.value("relative_humidity_2m", i), dewPoint = o.value("dew_point_2m", i), vi = o.value("wind_speed_10m", i),
            ra = o.value("wind_gusts_10m", i), windFrom = o.value("wind_direction_10m", i), pressure = o.value("pressure_msl", i), pa = o.value("pressure_msl", i - 3), km = o.value("visibility", i) / 1000,
            aqi = o.air("european_aqi", instant), p25 = o.air("pm2_5", instant), p10 = o.air("pm10", instant);
        gauge(0, vi, Language.t("Viento ", "Wind ") + Weather.wind(vi), bearing(windFrom) + Language.t(". Rachas de ", ". Gusts of ") + Weather.gust(ra), w -> Drawings.compass((float) windFrom + 180));
        gauge(1, humidity, Language.t("Humedad ", "Humidity ") + Math.round(humidity) + " %", Language.t("Rocío a ", "Dew point ") + degrees(dewPoint), w -> Drawings.jar((float) humidity / 100, beat));
        int u = (int) Math.round(uv);
        gauge(2, uv, "UV " + u + ", " + (u < 3 ? Language.t("bajo", "low") : u < 6 ? Language.t("moderado", "moderate") : u < 8 ? Language.t("alto", "high") : u < 11 ? Language.t("muy alto", "very high") : Language.t("extremo", "extreme")),
            u < 3 ? Language.t("No hace falta crema", "No sunscreen needed") : u < 8 ? Language.t("Ponte crema", "Wear sunscreen") : Language.t("Evita el sol directo", "Avoid direct sun"), w -> Drawings.steps(11, u));
        int na = aqi <= 20 ? 1 : aqi <= 40 ? 2 : aqi <= 60 ? 3 : aqi <= 80 ? 4 : aqi <= 100 ? 5 : 6;
        String[] names = {"", Language.t("bueno", "good"), Language.t("aceptable", "fair"), Language.t("moderado", "moderate"), Language.t("malo", "poor"), Language.t("muy malo", "very poor"), Language.t("pésimo", "extremely poor")};
        gauge(3, aqi, Language.t("Aire ", "Air: ") + names[na], Language.t("PM2,5: ", "PM2.5: ") + Math.round(p25) + ", PM10: " + Math.round(p10), w -> Drawings.steps(6, na));
        double diff = pressure - pa;
        gauge(4, pressure, Math.round(pressure) + " hPa", Double.isNaN(diff) || Math.abs(diff) < 1 ? Language.t("Presión estable", "Pressure steady") : diff > 0 ? Language.t("Presión subiendo", "Pressure rising") : Language.t("Presión bajando", "Pressure falling"), w -> Drawings.barometer((float) (pressure - 980) / 65));
        gauge(5, km, Language.t("Se ve a ", "Visible to ") + Weather.distance(km), km >= 20 ? Language.t("Hasta la sierra", "All the way to the hills") : km >= 8 ? Language.t("Algo de bruma", "A bit of haze") : km >= 2 ? Language.t("Poca visibilidad", "Poor visibility") : Language.t("Niebla cerrada", "Thick fog"), w -> Drawings.ridges(km));
    }
    private void gauge(int i, double v, String t, String d, Pixel.Source f) {
        boolean available = !Double.isNaN(v);
        gaugeTexts[i].setText(available ? t : new String[]{Language.t("Viento", "Wind"), Language.t("Humedad", "Humidity"), "UV", Language.t("Aire", "Air"), Language.t("Presión", "Pressure"), Language.t("Visibilidad", "Visibility")}[i]);
        gaugeDetails[i].setText(available ? d : Language.t("Sin datos para esta hora", "No data for this hour"));
        gaugeSprites[i].setVisibility(available ? View.VISIBLE : View.INVISIBLE);
        if (available) gaugeSprites[i].put(f);
    }

    // ---------- texts ----------
    private static String degrees(double g) { return Double.isNaN(g) ? "–" : Weather.degrees(g) + "°"; }
    private static String linea(String s) { return s.isEmpty() ? "" : "\n" + s; }
    /** The moon is calculated with an error of a few minutes: it is given in steps of 5. */
    private String rounded(long ms) { return Weather.clock((ms + 150_000) / 300_000 * 300_000, o.zone); }
    private static String bearing(double g) {
        return new String[]{Language.t("Del norte", "From the north"), Language.t("Del nordeste", "From the northeast"), Language.t("Del este", "From the east"), Language.t("Del sureste", "From the southeast"), Language.t("Del sur", "From the south"), Language.t("Del suroeste", "From the southwest"), Language.t("Del oeste", "From the west"), Language.t("Del noroeste", "From the northwest")}[(int) Math.floorMod(Math.round(g / 45), 8L)];
    }
    private String dayName(int d, int today, boolean full) {
        String s = d == today ? Language.t("Hoy", "Today") : d == today - 1 ? Language.t("Ayer", "Yesterday") : d == today + 1 ? Language.t("Mañana", "Tomorrow") : null;
        if (s != null && !full) return s;
        String f = Weather.date(o.startOf(d) + 6 * Weather.HOUR, o.zone, full);
        return s != null ? s + ", " + f : f.substring(0, 1).toUpperCase() + f.substring(1);
    }

    // ---------- parts ----------
    private void openSettings() { returning = true; startActivityForResult(new Intent(this, SettingsActivity.class), 1); }
    private void addPlace() { returning = true; startActivityForResult(new Intent(this, SettingsActivity.class).putExtra("search", true), 1); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private int cellsToPx(int cells) { return cells * Pixel.s; }
    private LinearLayout.LayoutParams below(int above) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(above); return p; }
    private LinearLayout.LayoutParams above(int width, int above) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, -2); p.topMargin = dp(above); return p; }
    private TextView title(String s) {
        TextView t = Pixel.text(this, s, 24, Pixel.LIGHT);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }
    private LinearLayout board(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        l.setPadding(dp(14), dp(14), dp(14), dp(18));
        l.setBackground(new Pixel.Frame(Pixel.Frame.BOARD));
        return l;
    }
}
