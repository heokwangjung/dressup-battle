package app.mongle.closet;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Toast;
import android.webkit.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final String HOST = "mong.local";
    private WebView web;
    private File root;
    private static final long APPLY_WITHIN = 20_000, CHECK_EVERY = 10 * 60_000;
    private volatile boolean useLive;
    private boolean checking;
    private long lastCheck;
    private int bundled;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = getFilesDir();
        bundled = 0;
        try { bundled = Updater.version(getAssets().open("web/" + Updater.VERSION)); } catch (IOException ignored) { }
        useLive = Updater.apply(root, bundled);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setTextZoom(100);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (!HOST.equals(r.getUrl().getHost())) return null;
                String name = r.getUrl().getPath();
                name = name == null || name.length() <= 1 ? "index.html" : name.substring(1);
                return open(name);
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return !HOST.equals(android.net.Uri.parse(url).getHost());
            }
        });
        setContentView(web);
        web.loadUrl("https://" + HOST + "/");
        checkUpdate();
    }

    private WebResourceResponse open(String name) {
        String type = name.endsWith(".html") ? "text/html" : name.endsWith(".js") ? "application/javascript"
                : name.endsWith(".glb") ? "model/gltf-binary" : name.endsWith(".png") ? "image/png" : "application/octet-stream";
        try {
            if (name.contains("..")) throw new FileNotFoundException(name);
            InputStream in = useLive ? new FileInputStream(new File(root, "live/" + name)) : getAssets().open("web/" + name);
            return new WebResourceResponse(type, type.startsWith("text") || type.endsWith("script") ? "utf-8" : null, in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0]));
        }
    }

    /**
     * 새 버전을 받아 곧바로 화면에 적용한다. 놀던 중에 갑자기 바뀌지 않도록,
     * 받는 데 오래 걸렸으면 적용하지 않고 다음에 켤 때로 미룬다.
     */
    private void checkUpdate() {
        if (checking) return;
        checking = true;
        final long started = SystemClock.elapsedRealtime();
        lastCheck = started;
        final int current = useLive ? Updater.version(new File(root, "live")) : bundled;
        new Thread(new Runnable() { public void run() {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("update_url.txt"), "UTF-8"))) {
                String base = r.readLine();
                if (base != null && base.startsWith("https://")) Updater.fetch(base.trim(), root, current);
            } catch (Throwable ignored) { }
            runOnUiThread(new Runnable() { public void run() {
                checking = false;
                if (isFinishing() || isDestroyed()) return;
                if (Updater.pending(root) <= current) return;
                if (SystemClock.elapsedRealtime() - started > APPLY_WITHIN) return;
                useLive = Updater.apply(root, bundled);
                web.reload();
                Toast.makeText(MainActivity.this, "새로운 게 추가됐어요!", Toast.LENGTH_SHORT).show();
            }});
        }}).start();
    }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        // 홈 화면에 나갔다가 한참 뒤 돌아온 경우에도 새 버전을 확인
        if (SystemClock.elapsedRealtime() - lastCheck > CHECK_EVERY) checkUpdate();
    }
}
