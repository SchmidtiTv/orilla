package dev.nonit0.orilla.ui;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.nonit0.orilla.Language;
import dev.nonit0.orilla.landscape.Landscape;
import dev.nonit0.orilla.places.DeviceLocation;
import dev.nonit0.orilla.places.Places;
import dev.nonit0.orilla.scene.Scene;
import dev.nonit0.orilla.update.AppUpdater;
import dev.nonit0.orilla.update.UpdateJob;
import dev.nonit0.orilla.weather.Weather;
import dev.nonit0.orilla.widget.TapReceiver;
import dev.nonit0.orilla.widget.Widget;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Places, widget and version. It is also the configuration screen of the widget. */
public class SettingsActivity extends Activity {
    private EditText searchBox;
    private LinearLayout results, tiles, landscapes, buttons, unitButtons, distanceButtons;
    /** Size chosen for the new widget: position in Widget.SIZES. */
    private int size = 2;
    private TextView title, addTitle, landscapeTitle, landscapeDetail, widgetText;
    /** What is shown for each place in the list, with its frames. */
    private final Map<ImageView, Bitmap[]> previews = new LinkedHashMap<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private View[] searchViews;
    private ScrollView backdrop;
    private TextView notice, versionText, autoButton, checkButton;
    private int widgetId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int step = 0;
    private final Runnable animation = new Runnable() {
        @Override public void run() {
            step++;
            for (Map.Entry<ImageView, Bitmap[]> v : previews.entrySet()) if (v.getValue() != null) v.getKey().setImageBitmap(v.getValue()[step % v.getValue().length]);
            handler.postDelayed(this, 420);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (widgetId != 0) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));

        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(480));
        Pixel.s = Math.max(1, Math.round(width / 195f));
        Pixel.pal = Scene.pal(Weather.snapshot(this, Places.viewed(this), System.currentTimeMillis()).state);
        ScrollView sc = backdrop = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setBackgroundColor(Pixel.color(0));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        sc.addView(l);
        sc.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
            return in;
        });

        title = Pixel.text(this, widgetId == 0 ? Language.t("Tus sitios", "Your places") : Language.t("¿Qué sitio pongo en este widget?", "Which place goes in this widget?"), 28, Pixel.LIGHT);
        l.addView(title, below(8));
        tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.VERTICAL);
        l.addView(tiles, below(4));
        addTitle = Pixel.text(this, "", 24, Pixel.LIGHT);
        l.addView(addTitle, below(28));
        searchBox = new EditText(this);
        searchBox.setTypeface(Painter.font(this));
        searchBox.setTextSize(20);
        searchBox.setHint(Language.t("Busca una ciudad o un pueblo", "Search for a city or town"));
        searchBox.setHintTextColor(Pixel.color(4));
        searchBox.setTextColor(Pixel.color(5));
        searchBox.setSingleLine();
        searchBox.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchBox.setBackground(new Pixel.Frame(Pixel.Frame.BOARD));
        searchBox.setPadding(dp(16), dp(14), dp(16), dp(18));
        searchBox.setOnEditorActionListener((v, a, e) -> { search(); return true; });
        l.addView(searchBox, below(10));
        LinearLayout row = new LinearLayout(this);
        row.addView(Pixel.button(this, Language.t("Buscar", "Search"), true, v -> search()), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
        q.leftMargin = dp(8);
        row.addView(Pixel.button(this, Language.t("Usar mi ubicación", "Use my location"), false, v -> locateMe()), q);
        l.addView(row, below(8));
        notice = Pixel.text(this, "", 18, Pixel.SOFT);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(notice, below(14));
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        l.addView(results, below(0));

        searchViews = new View[]{searchBox, row};

        if (widgetId == 0) {
            landscapeTitle = Pixel.text(this, "", 24, Pixel.LIGHT);
            l.addView(landscapeTitle, below(32));
            landscapeDetail = Pixel.text(this, "", 18, Pixel.SOFT);
            l.addView(landscapeDetail, below(10));
            landscapes = new LinearLayout(this);
            landscapes.setOrientation(LinearLayout.VERTICAL);
            l.addView(landscapes, below(6));

            l.addView(Pixel.text(this, Language.t("El widget", "The widget"), 24, Pixel.LIGHT), below(32));
            widgetText = Pixel.text(this, "", 18, Pixel.SOFT);
            l.addView(widgetText, below(10));
            buttons = new LinearLayout(this);
            buttons.setOrientation(LinearLayout.VERTICAL);
            l.addView(buttons, below(6));

            l.addView(Pixel.text(this, Language.t("Unidades", "Units"), 24, Pixel.LIGHT), below(32));
            unitButtons = new LinearLayout(this);
            l.addView(unitButtons, below(10));
            distanceButtons = new LinearLayout(this);
            l.addView(distanceButtons, below(8));
            buildUnits();
        }

        l.addView(Pixel.text(this, Language.t("Versiones nuevas", "New versions"), 24, Pixel.LIGHT), below(32));
        versionText = Pixel.text(this, "", 18, Pixel.SOFT);
        versionText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(versionText, below(10));
        autoButton = Pixel.button(this, "", false, v -> toggleAuto());
        if (AppUpdater.canAutoInstall()) l.addView(autoButton, below(14));
        checkButton = Pixel.button(this, "", false, v -> version());
        l.addView(checkButton, below(8));
        if (getIntent().getBooleanExtra("search", false)) {
            // Coming from the "+": only the search box, with the keyboard ready
            title.setText(Language.t("Añadir un sitio", "Add a place"));
            for (int i = 0; i < l.getChildCount(); i++) {
                View v = l.getChildAt(i);
                if (v != title && v != searchBox && v != row && v != notice && v != results) v.setVisibility(View.GONE);
            }
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            searchBox.requestFocus();
        }
        setContentView(sc);
        buildList();
        refresh(10 * Weather.MINUTE);
    }

    @Override protected void onStart() { super.onStart(); AppUpdater.foreground++; }
    @Override protected void onStop() { super.onStop(); AppUpdater.foreground--; }
    @Override protected void onResume() {
        super.onResume();
        handler.post(animation);
        if (unitButtons != null) buildUnits();
        AppUpdater.listener = () -> paintVersion("");
        UpdateJob.scheduleVersionCheck(this);
        paintVersion("");
    }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(animation); AppUpdater.listener = null; }
    @Override protected void onDestroy() { super.onDestroy(); worker.shutdownNow(); }

    // ---------- versions ----------
    private void paintVersion(String note) {
        String v = AppUpdater.available(this), t = Language.t("Tienes la ", "You have ") + AppUpdater.installed(this) + (v == null ? "." : Language.t(" y ya está la ", " and there is a new one, ") + v + ".");
        boolean wants = AppUpdater.wantsAuto(this), isAuto = AppUpdater.isAuto(this);
        if (isAuto) t += Language.t(" Orilla mira una vez al día si hay otra y la instala sola cuando no la estás usando.", " Orilla checks once a day and installs new ones by itself while you are not using it.");
        else if (wants) t += Language.t(" Para que se instale sola, falta que dejes a Orilla instalar apps.", " To install them by itself, Orilla still needs permission to install apps.");
        else if (AppUpdater.canAutoInstall()) t += Language.t(" Orilla puede instalar las nuevas sola. Android te pedirá una vez que la dejes instalar apps.", " Orilla can install new ones by itself. Android will ask you once to let it install apps.");
        if (!AppUpdater.error.isEmpty()) note = AppUpdater.error;
        versionText.setText(note.isEmpty() ? t : t + "\n" + note);
        autoButton.setText(isAuto ? Language.t("Dejar de instalarlas solas", "Stop installing them automatically") : wants ? Language.t("Dar el permiso", "Give permission") : Language.t("Instalarlas solas", "Install them automatically"));
        checkButton.setText(v == null ? Language.t("Buscar versión nueva", "Check for a new version") : Language.t("Instalar la ", "Install ") + v);
        checkButton.setEnabled(true);
    }
    private void toggleAuto() {
        boolean wants = !AppUpdater.isAuto(this);
        // Saved before asking for the permission: when it is granted, Android may close the app
        AppUpdater.prefs(this).edit().putBoolean("sola", wants).commit();
        UpdateJob.scheduleVersionCheck(this);
        if (wants && !AppUpdater.hasPermission(this)) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
            catch (android.content.ActivityNotFoundException e) { paintVersion(Language.t("Búscalo en los ajustes del móvil: «Instalar apps desconocidas».", "Look for “Install unknown apps” in your phone settings.")); return; }
        }
        paintVersion("");
    }
    private void version() {
        boolean available = AppUpdater.available(this) != null;
        AppUpdater.error = "";
        checkButton.setEnabled(false);
        checkButton.setText(available ? Language.t("Bajando…", "Downloading…") : Language.t("Buscando…", "Searching…"));
        new Thread(() -> {
            String note = "";
            if (available) {
                try { AppUpdater.install(getApplicationContext(), true); return; }
                catch (java.io.IOException e) { note = Language.t("No he podido bajarla. Mira la conexión.", "Could not download it. Check your connection."); }
            } else if (!AppUpdater.check(getApplicationContext())) note = Language.t("No he podido mirarlo. Prueba en un rato.", "Could not check. Try again in a while.");
            else if (AppUpdater.available(this) == null) note = Language.t("Es la última.", "You have the latest one.");
            String n = note;
            runOnUiThread(() -> paintVersion(n));
        }).start();
    }

    // ---------- places ----------
    private void buildList() {
        List<Integer> places = Places.all(this);
        int s = Pixel.s, width = getResources().getDisplayMetrics().widthPixels - dp(32), height = 74 * s;
        tiles.removeAllViews();
        previews.clear();
        for (int place : places) {
            FrameLayout f = new FrameLayout(this);
            ImageView v = new ImageView(this);
            v.setScaleType(ImageView.ScaleType.FIT_XY);
            v.setAccessibilityDelegate(Pixel.AS_BUTTON);
            v.setOnClickListener(x -> onTap(place));
            f.addView(v, new FrameLayout.LayoutParams(-1, height));
            if (places.size() > 1 && widgetId == 0) {
                TextView q = Pixel.button(this, Language.t("Quitar", "Remove"), false, x -> removePlace(place));
                q.setTextSize(17);
                q.setMinHeight(dp(48));
                q.setContentDescription(Language.t("Quitar ", "Remove ") + Weather.placeName(this, place));
                FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
                p.leftMargin = p.bottomMargin = dp(10);
                f.addView(q, p);
            }
            tiles.addView(f, below(8));
            previews.put(v, null);
            draw(v, place, width, height);
        }
        boolean fits = places.size() < Places.LIMIT;
        addTitle.setText(fits ? Language.t("Añadir otro", "Add another") : Language.t("Ya tienes ", "You already have ") + Places.LIMIT + Language.t(" sitios. Quita uno para añadir otro.", " places. Remove one to add another."));
        for (View v : searchViews) v.setVisibility(fits ? View.VISIBLE : View.GONE);
        if (buttons == null) return;
        widgetText.setText(Language.t("Toca el paisaje para abrir la app, una barra para ver esa hora y el triángulo para pasar el día entero.", "Tap the landscape to open the app, a bar to see that hour and the triangle to play the whole day.")
            + (places.size() > 1 ? Language.t(" Puedes poner uno por cada sitio.", " You can add one for each place.") : Language.t(" Con más sitios puedes poner varios a la vez.", " With more places you can have several at once.")));
        buildWidgetButtons(places);
        buildLandscapes(places.size() > 1);
    }
    /** One thumbnail per landscape, in the current light of the place that was being viewed. */
    private void buildLandscapes(boolean several) {
        int place = Places.viewed(this), own = Weather.automaticLandscape(this, place), manual = Weather.manualLandscape(this, place);
        landscapeTitle.setText(Language.t("El paisaje de ", "The landscape for ") + Weather.placeName(this, place));
        landscapeDetail.setText(Language.t("En automático sale según cómo es el sitio: ", "On automatic it depends on the place: ") + Landscape.name(own).toLowerCase(Locale.ROOT) + "."
            + (several ? Language.t(" Para cambiar el de otro, ábrelo antes en la app.", " To change another one, open it in the app first.") : ""));
        landscapes.removeAllViews();
        int width = (getResources().getDisplayMetrics().widthPixels - dp(48)) / 3, px = Math.max(1, width / 125);
        LinearLayout row = null;
        for (int i = -1; i < Landscape.COUNT; i++) {
            int which = i;
            if ((i + 1) % 3 == 0) { row = new LinearLayout(this); landscapes.addView(row, below(8)); }
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            ImageView v = new ImageView(this);
            v.setScaleType(ImageView.ScaleType.FIT_XY);
            v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            v.setOnClickListener(x -> chooseLandscape(place, which));
            cell.addView(v, new LinearLayout.LayoutParams(-1, width * 5 / 9));
            LinearLayout name = new LinearLayout(this);
            option(name, i < 0 ? "Auto" : Landscape.name(i), i < 0 ? Language.t("Automático", "Automatic") : Landscape.name(i), i == manual, () -> chooseLandscape(place, which));
            TextView t = (TextView) name.getChildAt(0);
            t.setPadding(dp(4), t.getPaddingTop(), dp(4), t.getPaddingBottom());
            cell.addView(name, below(2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (row.getChildCount() > 0) p.leftMargin = dp(8);
            row.addView(cell, p);
            if (worker.isShutdown()) return;
            worker.execute(() -> {
                Weather.Snapshot f = Weather.snapshot(this, place, System.currentTimeMillis());
                f.state.landscape = which < 0 ? own : which;
                f.state.hasData = false;
                Scene e = new Scene(width / px, width * 5 / 9 / px, f.state);
                Bitmap b = Bitmap.createScaledBitmap(Bitmap.createBitmap(e.paint(1), e.w, e.h, Bitmap.Config.ARGB_8888), e.w * px, e.h * px, false);
                runOnUiThread(() -> v.setImageBitmap(b));
            });
        }
    }
    private void chooseLandscape(int place, int which) {
        Weather.setLandscape(this, place, which);
        buildList();
        Context c = getApplicationContext();
        new Thread(() -> Widget.paintAll(c)).start();
    }
    private void buildWidgetButtons(List<Integer> places) {
        buttons.removeAllViews();
        LinearLayout t = new LinearLayout(this);
        String[] n = {"2×2", "4×2", "4×4"};
        for (int i = 0; i < n.length; i++) {
            int which = i;
            option(t, n[i], Language.t("Tamaño ", "Size ") + n[i], i == size, () -> { size = which; buildWidgetButtons(places); });
        }
        buttons.addView(t, below(8));
        for (int place : places) buttons.addView(Pixel.button(this, places.size() == 1 ? Language.t("Poner en la pantalla de inicio", "Add to home screen") : Language.t("Poner el de ", "Add the one for ") + Weather.placeName(this, place), false, v -> pinWidget(place)), below(8));
    }
    private void buildUnits() {
        unitButtons.removeAllViews();
        boolean f = Weather.isFahrenheit(this);
        option(unitButtons, "°C", "Celsius", !f, () -> setUnit(false));
        option(unitButtons, "°F", "Fahrenheit", f, () -> setUnit(true));
        distanceButtons.removeAllViews();
        boolean mi = Weather.isMiles(this);
        option(distanceButtons, "km/h", Language.t("Kilómetros", "Kilometers"), !mi, () -> { Weather.setMiles(this, false); buildUnits(); });
        option(distanceButtons, "mph", Language.t("Millas", "Miles"), mi, () -> { Weather.setMiles(this, true); buildUnits(); });
    }
    private void setUnit(boolean f) {
        Weather.setFahrenheit(this, f);
        buildUnits();
        buildList();
        Context c = getApplicationContext();
        new Thread(() -> Widget.paintAll(c)).start();
    }
    /** One of several options in a row; the selected one is light. */
    private void option(LinearLayout row, String text, String spoken, boolean pickedMinute, Runnable height) {
        TextView b = Pixel.button(this, text, pickedMinute, v -> height.run());
        b.setContentDescription(spoken);
        b.setSelected(pickedMinute);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        if (row.getChildCount() > 0) p.leftMargin = dp(8);
        row.addView(b, p);
    }
    private void draw(ImageView v, int place, int width, int height) {
        if (worker.isShutdown()) return;
        worker.execute(() -> {
            Weather.Snapshot f = Weather.snapshot(this, place, System.currentTimeMillis());
            Bitmap[] b = Painter.paint(this, f, width, height, Scene.FRAMES, false).frames;
            runOnUiThread(() -> {
                if (!previews.containsKey(v)) return;
                previews.put(v, b);
                v.setImageBitmap(b[0]);
                if (place == Places.viewed(this)) {
                    // The screen takes the colors of the place that was being viewed
                    Pixel.pal = Scene.pal(f.state);
                    backdrop.setBackgroundColor(Pixel.color(0));
                    searchBox.setTextColor(Pixel.color(5)); searchBox.setHintTextColor(Pixel.color(4));
                    Pixel.retint(backdrop);
                }
                v.setContentDescription(f.placeName + ", " + (f.state.hasData ? f.state.degrees + Language.t(" grados, ", " degrees, ") : "") + f.text);
            });
        });
    }
    private void refresh(long maxAge) {
        new Thread(() -> {
            boolean ok = Widget.refresh(getApplicationContext(), Places.all(this), true, maxAge);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                buildList();
                if (!ok) notice.setText(Language.t("No he podido bajar todos los datos. Mira la conexión.", "Could not download all the data. Check your connection."));
            });
        }).start();
    }
    /** In the app, opens that place; when configuring a widget, assigns it. */
    private void onTap(int place) {
        if (widgetId == 0) { Places.setViewed(this, place); setResult(RESULT_OK); }
        else {
            Places.setWidget(this, widgetId, place);
            Places.setViewed(this, place);
            Context c = getApplicationContext();
            new Thread(() -> Widget.paintAll(c)).start();
        }
        finish();
    }
    private void removePlace(int place) {
        String n = Weather.placeName(this, place);
        Places.remove(this, place);
        buildList();
        notice.setText(Language.t("He quitado ", "Removed ") + n + Language.t(". Si tenía widget, ahora enseña otro sitio.", ". If it had a widget, it now shows another place."));
        Context c = getApplicationContext();
        new Thread(() -> Widget.paintAll(c)).start();
    }

    private void search() {
        String q = searchBox.getText().toString().trim();
        if (q.length() < 2) { notice.setText(Language.t("Escribe al menos dos letras.", "Type at least two letters.")); return; }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(searchBox.getWindowToken(), 0);
        notice.setText(Language.t("Buscando…", "Searching…"));
        results.removeAllViews();
        new Thread(() -> {
            try {
                JSONArray r = new JSONObject(Weather.fetch("https://geocoding-api.open-meteo.com/v1/search?count=6&language=" + Language.code() + "&name=" + Uri.encode(q))).optJSONArray("results");
                runOnUiThread(() -> showResults(r, q));
            } catch (Exception e) {
                runOnUiThread(() -> notice.setText(Language.t("No he podido buscar. Mira la conexión.", "Could not search. Check your connection.")));
            }
        }).start();
    }

    private void showResults(JSONArray r, String q) {
        results.removeAllViews();
        if (r == null || r.length() == 0) { notice.setText(Language.t("No encuentro «", "Nothing found for “") + q + Language.t("».", "”.")); return; }
        notice.setText(Language.t("Elige una:", "Choose one:"));
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.optJSONObject(i);
            String name = o.optString("name"), region = o.optString("admin1"), country = o.optString("country");
            TextView b = Pixel.button(this, name + (region.isEmpty() ? "" : ", " + region) + (country.isEmpty() ? "" : " (" + country + ")"), false,
                v -> choose(name, o.optDouble("latitude"), o.optDouble("longitude"), false));
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            results.addView(b, below(8));
        }
    }

    private void choose(String name, double lat, double lon, boolean here) {
        int s = Places.add(this, name, lat, lon);
        if (here) Places.setHere(this, s);
        results.removeAllViews();
        searchBox.setText("");
        notice.setText(Language.t("Bajando los datos de ", "Downloading data for ") + name + "…");
        new Thread(() -> {
            boolean ok = Widget.refresh(getApplicationContext(), Collections.singleton(s), true, 10 * Weather.MINUTE);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (ok) onTap(s);
                else { buildList(); notice.setText(Language.t("He añadido ", "Added ") + name + Language.t(", pero no he podido bajar sus datos. Mira la conexión.", ", but could not download its data. Check your connection.")); }
            });
        }).start();
    }

    private void locateMe() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            return;
        }
        LocationManager m = getSystemService(LocationManager.class);
        Location best = DeviceLocation.lastKnown(this, 2 * Weather.HOUR);
        if (best != null) { setLocation(best); return; }
        if (!m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { notice.setText(Language.t("Activa la ubicación del móvil o busca la ciudad.", "Turn on location or search for the city.")); return; }
        notice.setText(Language.t("Buscando dónde estás…", "Finding where you are…"));
        LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location x) { handler.removeCallbacksAndMessages("ubi"); m.removeUpdates(this); setLocation(x); }
            @Override public void onStatusChanged(String p, int s, Bundle e) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
        };
        m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener);
        handler.postAtTime(() -> { m.removeUpdates(listener); notice.setText(Language.t("No doy con tu ubicación. Busca la ciudad.", "Could not find your location. Search for the city.")); }, "ubi", android.os.SystemClock.uptimeMillis() + 15000);
    }
    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
        if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) locateMe();
        else notice.setText(Language.t("Sin permiso de ubicación. Busca la ciudad por su nombre.", "No location permission. Search for the city by name."));
    }
    private void setLocation(Location x) {
        new Thread(() -> {
            String name = DeviceLocation.name(this, x);
            runOnUiThread(() -> choose(name, x.getLatitude(), x.getLongitude(), true));
        }).start();
    }

    private void pinWidget(int place) {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        // Android adds the widget number to this intent, so it has to be mutable
        PendingIntent p = PendingIntent.getBroadcast(this, place * 100 + 97 + size, new Intent(this, TapReceiver.class).putExtra("place", place).putExtra("hour", TapReceiver.PLACED),
            PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
        if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, Widget.SIZES[size]), null, p))
            widgetText.setText(Language.t("Tu pantalla de inicio no deja ponerlo desde aquí. Mantén pulsado un hueco, entra en Widgets y busca Orilla.", "Your home screen does not allow adding it from here. Long-press an empty spot, open Widgets and look for Orilla."));
    }
    // ---------- parts ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams below(int above) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(above);
        return p;
    }
}
