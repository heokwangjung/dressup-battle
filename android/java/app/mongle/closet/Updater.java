package app.mongle.closet;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * version.txt 형식: 첫 줄은 버전 번호, 다음 줄부터 "sha256 파일경로".
 * 새 버전을 모두 받아 확인한 뒤에만 pending 폴더로 옮기고, 다음에 앱을 켤 때 live 로 바꾼다.
 */
public final class Updater {
    public static final String VERSION = "version.txt";
    /** 마지막 확인 결과를 사람이 읽을 수 있게 적어 둔다. */
    public static volatile String status = "";

    public static int version(InputStream in) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            return Integer.parseInt(r.readLine().trim());
        } catch (Exception e) { return 0; }
    }

    static int version(File dir) {
        try { return version(new FileInputStream(new File(dir, VERSION))); } catch (IOException e) { return 0; }
    }

    public static void delete(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) delete(k);
        f.delete();
    }

    /** 시작할 때 부른다. 돌려주는 값이 true 면 live 폴더를, false 면 앱에 든 파일을 쓴다. */
    public static boolean apply(File root, int bundled) {
        File live = new File(root, "live"), pending = new File(root, "pending");
        if (version(pending) > 0) { delete(live); pending.renameTo(live); }
        if (version(live) > bundled) return true;
        delete(live);
        return false;
    }

    /** 받아 놓고 아직 적용하지 않은 버전. 없으면 0. */
    public static int pending(File root) {
        return version(new File(root, "pending"));
    }

    static boolean safe(String name) {
        return name.matches("[A-Za-z0-9_\\-./]+") && !name.contains("..") && !name.startsWith("/");
    }

    static byte[] get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                for (int n; (n = in.read(buf)) > 0; ) {
                    out.write(buf, 0, n);
                    if (out.size() > 30_000_000) throw new IOException("too large");
                }
                return out.toByteArray();
            }
        } finally { c.disconnect(); }
    }

    static String sha256(byte[] b) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x & 255));
        return s.toString();
    }

    /** 새 버전을 받았으면 true. 무엇이든 실패하면 아무것도 바꾸지 않는다. */
    public static boolean fetch(String base, File root, int current) {
        File tmp = new File(root, "tmp"), pending = new File(root, "pending");
        try {
            String bust = "?t=" + System.currentTimeMillis();
            byte[] list = get(base + VERSION + bust);
            int next = version(new ByteArrayInputStream(list));
            int have = Math.max(current, Math.max(version(pending), version(new File(root, "live"))));
            if (next <= have) { status = next == 0 ? "업데이트 목록을 읽지 못함" : "최신 버전입니다 (" + have + ")"; return false; }
            delete(tmp);
            String[] lines = new String(list, "UTF-8").split("\n");
            boolean page = false;
            for (int i = 1; i < lines.length; i++) {
                if (lines[i].trim().isEmpty()) continue;
                String[] p = lines[i].trim().split(" ", 2);
                if (p.length != 2 || !safe(p[1])) throw new IOException("bad line");
                byte[] data = get(base + p[1] + bust);
                if (!sha256(data).equals(p[0])) throw new IOException("hash mismatch " + p[1]);
                File f = new File(tmp, p[1]);
                f.getParentFile().mkdirs();
                try (OutputStream o = new FileOutputStream(f)) { o.write(data); }
                page |= p[1].equals("index.html");
            }
            if (!page) throw new IOException("no index.html");
            try (OutputStream o = new FileOutputStream(new File(tmp, VERSION))) { o.write(list); }
            delete(pending);
            boolean moved = tmp.renameTo(pending);
            status = moved ? "새 버전 " + next + " 받음. 앱을 껐다 켜면 적용됩니다" : "받은 파일을 옮기지 못함";
            return moved;
        } catch (Exception e) {
            status = "업데이트 실패: " + e.getClass().getSimpleName() + " " + e.getMessage();
            delete(tmp);
            return false;
        }
    }
}
