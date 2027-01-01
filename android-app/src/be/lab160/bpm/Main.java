package be.lab160.bpm;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Toont de BPM Playlist Generator. Kopiëren en het CSV-bestand lopen via Android (assets/app.js). */
public class Main extends Activity implements Updater.Listener {
    private static final String HOST = "bpm-playlist-maker.pages.dev";
    private static final List<String> LANGS = Arrays.asList("nl", "en", "fr", "de");
    private static final int SAVE = 1;

    private WebView web;
    private TextView msg, bar;
    private boolean ready, failed;
    private boolean away; // zelf een ander scherm geopend (link, CSV): de gebruiker komt terug, dus nu niet bijwerken
    private static boolean stopped; // gedeeld: na heropenen is er een nieuwe Main, en mag de vorige niets meer installeren
    private byte[] csv;
    private Updater upd;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        upd = new Updater(this, this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B2A30);
        // Vanaf Android 15 tekent een app achter de systeembalken: houd die randen (en het toetsenbord) vrij.
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                v.setPadding(Math.max(i.getSystemWindowInsetLeft(), cutout(i, "Left")),
                    Math.max(i.getSystemWindowInsetTop(), cutout(i, "Top")),
                    Math.max(i.getSystemWindowInsetRight(), cutout(i, "Right")),
                    Math.max(i.getSystemWindowInsetBottom(), cutout(i, "Bottom")));
                return i.consumeSystemWindowInsets();
            }
        });
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B2A30);
        web.setVisibility(View.INVISIBLE);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(), "LAB160BPM"); // enkel onze eigen site komt in deze WebView
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.i("LAB160BPM", m.message());
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                if (failed || !ours(Uri.parse(url))) return;
                v.evaluateJavascript(asset("app.js"), null);
                ready = true;
                getPreferences(MODE_PRIVATE).edit().putString("lang", langOf(Uri.parse(url))).apply();
                msg.setVisibility(View.GONE);
                v.setVisibility(View.VISIBLE);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (!r.isForMainFrame()) return;
                failed = true;
                ready = false;
                v.setVisibility(View.INVISIBLE);
                msg.setText(R.string.offline);
                msg.setVisibility(View.VISIBLE);
            }

            // Bestaat sinds Android 7; geen @Override omdat we tegen Android 6 bouwen.
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (ours(u)) return false;
                String s = u.getScheme();
                if ("https".equals(s) || "http".equals(s) || "mailto".equals(s)) {
                    try {
                        away = true;
                        startActivity(new Intent("mailto".equals(s) ? Intent.ACTION_SENDTO : Intent.ACTION_VIEW, u));
                    } catch (ActivityNotFoundException e) {
                        away = false;
                    }
                }
                return true;
            }
        });
        FrameLayout box = new FrameLayout(this);
        box.addView(web, new FrameLayout.LayoutParams(-1, -1));
        msg = text(20);
        msg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (failed) load();
            }
        });
        box.addView(msg, new FrameLayout.LayoutParams(-1, -1));
        root.addView(box, new LinearLayout.LayoutParams(-1, 0, 1));
        bar = text(16);
        bar.setBackgroundColor(0xFFFFB020);
        bar.setTextColor(0xFF0D2B33);
        int p = (int) (14 * getResources().getDisplayMetrics().density);
        bar.setPadding(p, p, p, p);
        bar.setVisibility(View.GONE);
        bar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                away = true; // Android vraagt misschien een bevestiging in een eigen scherm
                upd.install(false);
            }
        });
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        load();
    }

    private TextView text(int size) {
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Opent de site in de laatst gekozen taal, de eerste keer in de taal van het toestel. */
    private void load() {
        failed = false;
        ready = false;
        msg.setText(R.string.loading);
        String l = getPreferences(MODE_PRIVATE).getString("lang", Locale.getDefault().getLanguage());
        if (!LANGS.contains(l)) l = "en";
        web.loadUrl("https://" + HOST + (l.equals("nl") ? "/" : "/" + l + "/"));
    }

    private static boolean ours(Uri u) {
        return "https".equals(u.getScheme()) && HOST.equals(u.getHost());
    }

    /** De taal staat vooraan in het adres; zonder voorvoegsel is het Nederlands. De privacypagina zet ze achter #. */
    private static String langOf(Uri u) {
        List<String> p = u.getPathSegments();
        String l = p.isEmpty() ? "nl" : p.get(0).equals("privacy") ? String.valueOf(u.getFragment()) : p.get(0);
        return LANGS.contains(l) ? l : "nl";
    }

    /** Rand voor de camera-uitsparing. Bestaat sinds Android 9, wij bouwen tegen Android 6. */
    private static int cutout(WindowInsets i, String side) {
        if (Build.VERSION.SDK_INT < 28) return 0;
        try {
            Object c = WindowInsets.class.getMethod("getDisplayCutout").invoke(i);
            return c == null ? 0 : (Integer) c.getClass().getMethod("getSafeInset" + side).invoke(c);
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------- kopiëren en CSV ----------
    private class Bridge {
        @JavascriptInterface
        public boolean copy(String t) {
            try {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Spotify", t));
                return true;
            } catch (RuntimeException e) {
                Log.i("LAB160BPM", "kopiëren: " + e);
                return false;
            }
        }

        @JavascriptInterface
        public void save(final String name, String base64) {
            final byte[] data = Base64.decode(base64, Base64.DEFAULT);
            runOnUiThread(new Runnable() {
                public void run() {
                    csv = data;
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/csv").putExtra(Intent.EXTRA_TITLE, name);
                    try {
                        away = true;
                        startActivityForResult(i, SAVE);
                    } catch (ActivityNotFoundException e) {
                        away = false;
                        toast(R.string.notsaved);
                    }
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent d) {
        if (code != SAVE || result != RESULT_OK || d == null || d.getData() == null) return;
        try {
            if (csv == null) throw new IOException("geen gegevens meer");
            OutputStream o = getContentResolver().openOutputStream(d.getData());
            try {
                o.write(csv);
            } finally {
                o.close();
            }
            toast(R.string.saved);
        } catch (Exception e) {
            Log.i("LAB160BPM", "csv: " + e);
            toast(R.string.notsaved);
        }
        csv = null;
    }

    private void toast(int s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    // ---------- updates ----------
    @Override
    public void update(String st, String version) {
        bar.setText(st.equals("ready") ? getString(R.string.update, version) : getString(R.string.updatefail));
        bar.setVisibility(View.VISIBLE);
        maybeQuietly();
    }

    /** Even na het verlaten van de app. De playlist blijft bewaard in de opslag van de WebView. */
    private final Runnable quietly = new Runnable() {
        public void run() {
            if (stopped && !away) upd.install(true);
        }
    };

    private void maybeQuietly() {
        main.removeCallbacks(quietly);
        if (stopped && !away && upd.ready() != null) main.postDelayed(quietly, 3000);
    }

    @Override
    protected void onStart() {
        super.onStart();
        stopped = false;
        away = false;
        main.removeCallbacks(quietly);
        upd.check();
    }

    @Override
    protected void onStop() {
        super.onStop();
        stopped = true;
        maybeQuietly();
    }

    @Override
    public void onBackPressed() {
        if (ready && web.canGoBack()) web.goBack();
        else finish();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private String asset(String name) {
        try {
            InputStream in = getAssets().open(name);
            byte[] b = new byte[in.available()];
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            in.close();
            return new String(b, 0, n, "UTF-8");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
