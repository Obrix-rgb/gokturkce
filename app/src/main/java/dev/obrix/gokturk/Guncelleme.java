package dev.obrix.gokturk;

import android.app.Activity;
import android.app.Dialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Sürüm denetimi: GitHub'daki update.json okunur, yeni sürüm varsa bildirim + pencere gösterilir.
 * "İndir" düğmesi APK'yı tarayıcıda indirir (uygulama içi kurulum yok).
 */
public final class Guncelleme {

    public static final String DEPO = "https://github.com/Obrix-rgb/gokturkce";
    public static final String APK_ADI = "Gokturkce-Ceviri.apk";
    public static final String INDIRME_URL = DEPO + "/releases/latest/download/" + APK_ADI;
    public static final String SURUM_SAYFASI = DEPO + "/releases/latest";

    private static final String[] SURUM_ADRESLERI = {
            "https://raw.githubusercontent.com/Obrix-rgb/gokturkce/main/update.json",
            "https://github.com/Obrix-rgb/gokturkce/releases/latest/download/update.json",
            "https://cdn.jsdelivr.net/gh/Obrix-rgb/gokturkce@main/update.json",
    };

    private static final String KANAL = "guncelleme";
    private static final int BILDIRIM_ID = 1001;

    private Guncelleme() {
    }

    public static class Bilgi {
        public int kod;
        public String surum = "";
        public String notlar = "";
        public String adres = INDIRME_URL;
        public long boyut;
        public boolean zorunlu;
    }

    // ---- cihazdaki sürüm ---------------------------------------------------------------

    public static int yerelKod(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return (int) (Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode);
        } catch (Exception e) {
            return 0;
        }
    }

    public static String yerelSurum(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionName == null ? "?" : p.versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    // ---- ağ ----------------------------------------------------------------------------

    /** Bloklayan istek: çağıran iş parçacığı ağ iznine sahip olmalı (arka plan). */
    public static Bilgi denetle(Context c) {
        for (String adres : SURUM_ADRESLERI) {
            try {
                String govde = indir(adres);
                if (govde == null || govde.trim().isEmpty()) continue;
                JSONObject o = new JSONObject(govde);
                Bilgi b = new Bilgi();
                b.kod = o.optInt("kod", 0);
                b.surum = o.optString("surum", "");
                b.notlar = o.optString("notlar", "");
                b.boyut = o.optLong("boyut", 0);
                b.zorunlu = o.optBoolean("zorunlu", false);
                String a = o.optString("adres", "");
                if (a.startsWith("https://")) b.adres = a;
                if (b.kod > 0) return b;
            } catch (Exception e) {
                // sıradaki adresi dene
            }
        }
        return null;
    }

    private static String indir(String adres) {
        HttpURLConnection bag = null;
        try {
            bag = (HttpURLConnection) new URL(adres).openConnection();
            bag.setConnectTimeout(8000);
            bag.setReadTimeout(8000);
            bag.setInstanceFollowRedirects(true);
            bag.setRequestProperty("Accept", "application/json");
            bag.setRequestProperty("User-Agent", "GokturkceCeviri/" + "android");
            bag.setRequestProperty("Cache-Control", "no-cache");
            if (bag.getResponseCode() / 100 != 2) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(bag.getInputStream(), StandardCharsets.UTF_8))) {
                String s;
                while ((s = r.readLine()) != null) sb.append(s).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (bag != null) bag.disconnect();
        }
    }

    // ---- tarayıcı ----------------------------------------------------------------------

    /** APK'yı tarayıcıda açar; kullanıcı indirip kendisi kurar. */
    public static void tarayicidaAc(Context c, String adres) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(adres));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(c, "Tarayıcı açılamadı: " + adres, Toast.LENGTH_LONG).show();
        }
    }

    // ---- bildirim ----------------------------------------------------------------------

    public static void bildirimGoster(Context c, Bilgi b) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel k = new NotificationChannel(KANAL, "Güncellemeler",
                        NotificationManager.IMPORTANCE_DEFAULT);
                k.setDescription("Yeni sürüm bildirimleri");
                nm.createNotificationChannel(k);
            }
            Intent ni = new Intent(Intent.ACTION_VIEW, Uri.parse(b.adres));
            ni.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, 0, ni,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            android.app.Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(c, KANAL)
                    : new android.app.Notification.Builder(c);
            String baslik = "Göktürkçe Çeviri " + b.surum + " hazır";
            nb.setContentTitle(baslik)
                    .setContentText("APK'yı indirmek için dokunun")
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(BILDIRIM_ID, nb.build());
        } catch (Exception e) {
            // bildirim izni yoksa sessizce geç
        }
    }

    // ---- pencere -----------------------------------------------------------------------

    public static void diyalogGoster(final Activity a, final Bilgi b) {
        if (a == null || a.isFinishing()) return;
        try {
            final Dialog d = new Dialog(a, R.style.Tema_Pencere);
            View v = LayoutInflater.from(a).inflate(R.layout.dialog_guncelleme, null);
            d.setContentView(v);
            d.setCancelable(true);

            TextView baslik = v.findViewById(R.id.guncBaslik);
            TextView rozet = v.findViewById(R.id.guncRozet);
            TextView notlar = v.findViewById(R.id.guncNotlar);
            TextView bilgi = v.findViewById(R.id.guncBilgi);
            Button sonra = v.findViewById(R.id.guncSonra);
            Button indir = v.findViewById(R.id.guncIndir);

            baslik.setText(b.zorunlu ? "Güncelleme gerekli" : "Yeni sürüm hazır");
            rozet.setText(b.surum + (b.boyut > 0 ? "  ·  " + String.format("%.1f MB", b.boyut / 1048576.0) : ""));
            if (b.notlar.trim().isEmpty()) {
                notlar.setVisibility(View.GONE);
            } else {
                notlar.setText(bicimle(b.notlar));
            }
            bilgi.setText("Şu anki sürüm: v" + yerelSurum(a) + "  ·  Yeni sürüm: " + b.surum
                    + "\nAPK tarayıcıda indirilir, kurulumu siz yaparsınız.");

            sonra.setVisibility(b.zorunlu ? View.GONE : View.VISIBLE);
            sonra.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    d.dismiss();
                }
            });
            indir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    tarayicidaAc(a, b.adres);
                    d.dismiss();
                }
            });
            d.show();
            Window w = d.getWindow();
            if (w != null) {
                int genislik = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f);
                w.setLayout(genislik, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        } catch (Exception e) {
            Toast.makeText(a, "Yeni sürüm: " + b.surum, Toast.LENGTH_LONG).show();
        }
    }

    /** "- madde", "**kalın**" gibi basit işaretleri biçimlendirir. */
    private static CharSequence bicimle(String md) {
        String s = md.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        s = s.replaceAll("(?m)^\\s*[-*]\\s+", "• ");
        s = s.replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>");
        s = s.replaceAll("`(.+?)`", "$1");
        return Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY);
    }

    // ---- açılışta sessiz denetim -------------------------------------------------------

    /** Açılışta bir kez (6 saatten seyrek) denetler; yeni sürüm varsa pencere + bildirim gösterir. */
    public static void acilistaDenetle(final Activity a) {
        final SharedPreferences p = a.getSharedPreferences("gokturkce", Context.MODE_PRIVATE);
        long son = p.getLong("son_denetim", 0L);
        if (System.currentTimeMillis() - son < 6L * 3600L * 1000L) return;
        p.edit().putLong("son_denetim", System.currentTimeMillis()).apply();

        final Handler h = new Handler(Looper.getMainLooper());
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final Bilgi b = denetle(a);
                if (b == null) return;
                final int yerel = yerelKod(a);
                if (b.kod <= yerel) return;
                // aynı sürüm için bildirim/pencere bir kez
                if (p.getInt("bildirilen_kod", 0) >= b.kod) return;
                p.edit().putInt("bildirilen_kod", b.kod).apply();
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        if (a.isFinishing() || a.isDestroyed()) return;
                        bildirimGoster(a, b);
                        diyalogGoster(a, b);
                    }
                });
            }
        }, "guncelleme-denetle");
        t.setDaemon(true);
        t.start();
    }

    /** Elle "Güncellemeyi denetle" düğmesi. */
    public static void elleDenetle(final Activity a) {
        final SharedPreferences p = a.getSharedPreferences("gokturkce", Context.MODE_PRIVATE);
        final Handler h = new Handler(Looper.getMainLooper());
        Toast.makeText(a, "Güncelleme denetleniyor…", Toast.LENGTH_SHORT).show();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final Bilgi b = denetle(a);
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        if (a.isFinishing()) return;
                        if (b == null) {
                            Toast.makeText(a, "Sunucuya ulaşılamadı (internet yok olabilir).", Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (b.kod > yerelKod(a)) {
                            p.edit().putInt("bildirilen_kod", b.kod).apply();
                            diyalogGoster(a, b);
                        } else {
                            Toast.makeText(a, "Uygulama güncel: v" + yerelSurum(a), Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }, "guncelleme-elle");
        t.setDaemon(true);
        t.start();
    }
}
