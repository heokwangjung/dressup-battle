package app.mongle.closet;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final String HOST = "mong.local";
    private WebView web;
    private File root;
    private boolean useLive;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = getFilesDir();
        int bundled = 0;
        try { bundled = Updater.version(getAssets().open("web/" + Updater.VERSION)); } catch (IOException ignored) { }
        useLive = Updater.apply(root, bundled);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setTextZoom(100);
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
        checkUpdate(bundled);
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

    private void checkUpdate(int bundled) {
        final int current = useLive ? Updater.version(new File(root, "live")) : bundled;
        new Thread(new Runnable() { public void run() {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("update_url.txt"), "UTF-8"))) {
                String base = r.readLine();
                if (base == null || !base.startsWith("https://")) { report("업데이트 주소 없음"); return; }
                Updater.fetch(base.trim(), root, current);
                report("지금 버전 " + current + " · " + Updater.status);
            } catch (Throwable e) { report("업데이트 오류: " + e); }
        }}).start();
    }

    private void report(final String text) {
        runOnUiThread(new Runnable() { public void run() {
            android.widget.Toast.makeText(MainActivity.this, text, android.widget.Toast.LENGTH_LONG).show();
        }});
    }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); }
}
