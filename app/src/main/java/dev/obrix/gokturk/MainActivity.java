package dev.obrix.gokturk;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.style.MetricAffectingSpan;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int ISTEK_GORSEL = 4101;

    private static final String[] EMOJILER = {
            "😀", "😍", "❤️", "🔥", "👍", "🙏", "🎉", "⭐", "☀️", "🌙", "🐺", "🇹🇷"
    };

    private EditText giris;
    private TextView cikti, okunus, sayac, durumYon, surumRozet, etiketCikti, bilgi;
    private Button yonDugme, kopyalaDugme, paylasDugme, temizleDugme, gorselDugme, guncellemeDugme;
    private Switch yazitDugme, ayiriciDugme;
    private LinearLayout emojiSatir, tahminKart, tahminListe;
    private TextView tahminAlt;

    /** Kullanıcının "Tahmin" bölümünden uyguladığı düzeltmeler: damga dizisi → Türkçe okuma. */
    private final Map<String, String> duzeltmeler = new LinkedHashMap<>();

    private Typeface orhunYazi;
    private SharedPreferences prefs;

    /** false: Türkçe → Göktürk , true: Göktürk → Türkçe */
    private boolean gokturkceYon = false;
    private boolean spansiYaziliyor = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("gokturkce", Context.MODE_PRIVATE);
        orhunYazi = Typeface.createFromAsset(getAssets(), "NotoSansOldTurkic.ttf");

        giris = findViewById(R.id.giris);
        cikti = findViewById(R.id.cikti);
        okunus = findViewById(R.id.okunus);
        sayac = findViewById(R.id.sayac);
        durumYon = findViewById(R.id.durumYon);
        surumRozet = findViewById(R.id.surumRozet);
        etiketCikti = findViewById(R.id.etiketCikti);
        bilgi = findViewById(R.id.bilgi);
        yonDugme = findViewById(R.id.yon);
        kopyalaDugme = findViewById(R.id.kopyala);
        paylasDugme = findViewById(R.id.paylas);
        temizleDugme = findViewById(R.id.temizle);
        gorselDugme = findViewById(R.id.gorsel);
        guncellemeDugme = findViewById(R.id.guncellemeDugme);
        yazitDugme = findViewById(R.id.yazit);
        ayiriciDugme = findViewById(R.id.ayirici);
        emojiSatir = findViewById(R.id.emojiSatir);
        tahminKart = findViewById(R.id.tahminKart);
        tahminListe = findViewById(R.id.tahminListe);
        tahminAlt = findViewById(R.id.tahminAlt);

        // Tahmin için gömülü sıklık sözlüğü (~60 bin kelime).
        // aapt2 .gz dosyasını açıp kelimeler.txt olarak paketler; ikisini de dene.
        try {
            Tahmin.sozlukYukle(getAssets().open("kelimeler.txt.gz"));
        } catch (Throwable t1) {
            try {
                Tahmin.sozlukYukle(getAssets().open("kelimeler.txt"));
            } catch (Throwable t2) {
                // sözlük yoksa Tahmin yalnız yazım kurallarıyla çalışır
            }
        }

        gokturkceYon = prefs.getBoolean("yon_gokturkce", false);
        yazitDugme.setChecked(prefs.getBoolean("yazit_usulu", false));
        ayiriciDugme.setChecked(prefs.getBoolean("ayirici", false));

        surumRozet.setText("v" + Guncelleme.yerelSurum(this));
        bilgi.setText("Alfabe: Orhun (Göktürk) yazısı, Unicode U+10C00–U+10C48.\n"
                + "Ünsüzlerin kalın/ince biçimi hecedeki ünlüye göre seçilir (Türk → 𐱅𐰇𐰼𐰚).\n"
                + "Emoji, sayı, noktalama ve başka alfabeler aynen korunur.\n"
                + "Yazı sağdan sola okunur; okunuşu sonucun altında görünür.\n"
                + "Görselden çeviri cihaz üstünde çalışır (Google ML Kit, Latin alfabesi, internet gerekmez).\n"
                + "Orhun yazısında a/e, ı/i, o/u, ö/ü aynı damgayla yazıldığı için geri çeviride kimi kelime "
                + "yanlış okunabilir; en iyi okuma kendiliğinden seçilir, kalan kuşkulu kelimeler "
                + "sonuç kartının altındaki Tahmin bölümünde düzeltilebilir; \"Tümünü uygula\" hepsini birden düzeltir.");

        emojiDugmeleriKur();

        giris.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int c, int d) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (spansiYaziliyor) return;
                damgaYazitUygula(s);
                cevir();
            }
        });

        yonDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gokturkceYon = !gokturkceYon;
                prefs.edit().putBoolean("yon_gokturkce", gokturkceYon).apply();
                cevir();
            }
        });

        kopyalaDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = cikti.getText().toString();
                if (s.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Kopyalanacak sonuç yok", Toast.LENGTH_SHORT).show();
                    return;
                }
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Göktürkçe", s));
                Toast.makeText(MainActivity.this, "Kopyalandı", Toast.LENGTH_SHORT).show();
            }
        });

        paylasDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = cikti.getText().toString();
                if (s.isEmpty()) return;
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, s);
                startActivity(Intent.createChooser(i, "Paylaş"));
            }
        });

        temizleDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                duzeltmeler.clear();
                giris.setText("");
            }
        });

        gorselDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gorselSec();
            }
        });

        guncellemeDugme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Guncelleme.elleDenetle(MainActivity.this);
            }
        });

        yazitDugme.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean acik) {
                prefs.edit().putBoolean("yazit_usulu", acik).apply();
                cevir();
            }
        });

        ayiriciDugme.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean acik) {
                prefs.edit().putBoolean("ayirici", acik).apply();
                cevir();
            }
        });

        String ilk = getIntent() == null ? null : getIntent().getStringExtra(Intent.EXTRA_TEXT);
        if (ilk != null && !ilk.trim().isEmpty()) giris.setText(ilk);

        cevir();
        Guncelleme.acilistaDenetle(this);
        bildirimIzniIste();
    }

    private void bildirimIzniIste() {
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---- emoji düğmeleri ---------------------------------------------------------------

    private void emojiDugmeleriKur() {
        int bosluk = (int) (6 * getResources().getDisplayMetrics().density);
        for (final String e : EMOJILER) {
            TextView t = new TextView(this);
            t.setText(e);
            t.setTextSize(20);
            t.setGravity(android.view.Gravity.CENTER);
            int p = (int) (9 * getResources().getDisplayMetrics().density);
            t.setPadding(p, p / 2, p, p / 2);
            t.setBackgroundResource(R.drawable.emoji_dugme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(bosluk);
            t.setLayoutParams(lp);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ekle(e);
                }
            });
            emojiSatir.addView(t);
        }
    }

    private void ekle(String parca) {
        int bas = Math.max(0, giris.getSelectionStart());
        int son = Math.max(0, giris.getSelectionEnd());
        if (bas > son) {
            int t = bas;
            bas = son;
            son = t;
        }
        Editable ed = giris.getText();
        ed.replace(Math.min(bas, ed.length()), Math.min(son, ed.length()), parca);
    }

    // ---- çeviri ------------------------------------------------------------------------

    private void cevir() {
        String s = giris.getText().toString();
        boolean damga = Ceviri.damgaVar(s);
        boolean latin = Ceviri.latinHarfVar(s);
        // Otomatik yön: metinde yalnız damga varsa Göktürk → Türkçe
        boolean yon = gokturkceYon;
        if (damga && !latin) yon = true;
        else if (latin && !damga) yon = false;

        durumYon.setText(yon ? "Göktürk → Türkçe" : "Türkçe → Göktürk");
        yonDugme.setText(yon ? "𐱅𐰇𐰼𐰚  →  Türkçe" : "Türkçe  →  𐱅𐰇𐰼𐰚");
        etiketCikti.setText(yon ? "TÜRKÇE" : "GÖKTÜRKÇE");

        String sonuc;
        if (yon) {
            // en iyi okuma (sözlük + yazım kuralları) ve kullanıcının uyguladığı düzeltmeler
            sonuc = Tahmin.turkce(s, duzeltmeler);
        } else {
            sonuc = Ceviri.gokturk(s, yazitDugme.isChecked(), ayiriciDugme.isChecked());
        }

        yazitGoster(cikti, sonuc, yon);

        if (!yon && !sonuc.trim().isEmpty()) {
            String okunusMetni = Ceviri.latin(sonuc);
            if (!okunusMetni.trim().isEmpty() && !okunusMetni.equalsIgnoreCase(s.trim())) {
                okunus.setText("Okunuşu: " + okunusMetni);
                okunus.setVisibility(View.VISIBLE);
            } else {
                okunus.setVisibility(View.GONE);
            }
        } else {
            okunus.setVisibility(View.GONE);
        }

        int uzunluk = s.codePointCount(0, s.length());
        sayac.setText(uzunluk + " karakter");

        tahminGuncelle(yon ? s : null);
    }

    // ---- Tahmin (kuşkulu okumalar) ------------------------------------------------------

    /** Sonuç kartının altındaki Tahmin bölümünü doldurur: kuşkulu kelimeler + uygulanan düzeltmeler. */
    private void tahminGuncelle(String gokturkMetin) {
        if (tahminKart == null || tahminListe == null) return;
        tahminListe.removeAllViews();
        if (gokturkMetin == null || gokturkMetin.isEmpty()) {
            tahminKart.setVisibility(View.GONE);
            return;
        }
        List<Tahmin.Oneri> liste = Tahmin.oneriler(gokturkMetin, duzeltmeler, 40);

        Set<String> gorulen = new LinkedHashSet<>(Tahmin.kelimeler(gokturkMetin));
        List<String> uygulanan = new ArrayList<>();
        for (Map.Entry<String, String> e : duzeltmeler.entrySet()) {
            if (gorulen.contains(e.getKey())) uygulanan.add(e.getKey());
        }
        if (liste.isEmpty() && uygulanan.isEmpty()) {
            tahminKart.setVisibility(View.GONE);
            return;
        }
        tahminKart.setVisibility(View.VISIBLE);
        if (tahminAlt != null) {
            tahminAlt.setText(liste.isEmpty()
                    ? "Uyguladığın düzeltmeler — geri almak için dokun:"
                    : "Orhun yazısında a/e, ı/i, o/u, ö/ü aynı damga; kuşkulu okumalar — doğrusuna dokun:");
        }
        if (!liste.isEmpty()) {
            // tüm önerileri tek dokunuşla uygula
            final List<Tahmin.Oneri> uygulanacak = new ArrayList<>(liste);
            TextView hepsi = tahminSatiri("✓  Tümünü uygula (" + liste.size() + ")", true);
            hepsi.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (Tahmin.Oneri o : uygulanacak) duzeltmeler.put(o.anahtar, o.oneri);
                    cevir();
                }
            });
            tahminListe.addView(hepsi);
        }
        if (!uygulanan.isEmpty() && !liste.isEmpty()) {
            TextView geriAl = tahminSatiri("↺  Tüm düzeltmeleri geri al", false);
            geriAl.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    duzeltmeler.clear();
                    cevir();
                }
            });
            tahminListe.addView(geriAl);
        }
        for (final String anahtar : uygulanan) {
            final String secim = duzeltmeler.get(anahtar);
            TextView t = tahminSatiri("✓ " + secim + "   ·   geri al", true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    duzeltmeler.remove(anahtar);
                    cevir();
                }
            });
            tahminListe.addView(t);
        }
        for (final Tahmin.Oneri o : liste) {
            TextView t = tahminSatiri(o.mevcut + "  →  " + o.oneri, false);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    duzeltmeler.put(o.anahtar, o.oneri);
                    cevir();
                }
            });
            tahminListe.addView(t);
        }
    }

    private TextView tahminSatiri(String metin, boolean uygulandi) {
        TextView t = new TextView(this);
        t.setText(metin);
        t.setTextSize(14);
        t.setTextColor(getResources().getColor(uygulandi ? R.color.yesil : R.color.altin_acik));
        int p = (int) (10 * getResources().getDisplayMetrics().density);
        t.setPadding(p, p / 2, p, p / 2);
        t.setBackgroundResource(R.drawable.hap);
        t.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
        t.setLayoutParams(lp);
        return t;
    }

    /** Girilen metindeki damgalara da Orhun yazı tipini uygular (klavyeden yapıştırılan Göktürkçe görünsün). */
    private void damgaYazitUygula(Editable ed) {
        spansiYaziliyor = true;
        try {
            for (YazitSpan eski : ed.getSpans(0, ed.length(), YazitSpan.class)) ed.removeSpan(eski);
            int i = 0;
            while (i < ed.length()) {
                int cp = Character.codePointAt(ed, i);
                if (!Ceviri.damgaMi(cp)) {
                    i += Character.charCount(cp);
                    continue;
                }
                int j = i;
                while (j < ed.length()) {
                    int c2 = Character.codePointAt(ed, j);
                    if (!Ceviri.damgaMi(c2)) break;
                    j += Character.charCount(c2);
                }
                ed.setSpan(new YazitSpan(orhunYazi), i, j, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = j;
            }
        } catch (Throwable ignored) {
        } finally {
            spansiYaziliyor = false;
        }
    }

    /** Sonucu yazar: damga dizileri gömülü Orhun yazı tipiyle, ötekiler (emoji vb.) sistem yazı tipiyle. */
    private void yazitGoster(TextView tv, String s, boolean latinCikti) {
        if (s.isEmpty()) {
            tv.setText("");
            return;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(s);
        int i = 0;
        while (i < s.length()) {
            int cp = s.codePointAt(i);
            if (!Ceviri.damgaMi(cp)) {
                i += Character.charCount(cp);
                continue;
            }
            int j = i;
            while (j < s.length()) {
                int c2 = s.codePointAt(j);
                if (!Ceviri.damgaMi(c2)) break;
                j += Character.charCount(c2);
            }
            sb.setSpan(new YazitSpan(orhunYazi), i, j, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            i = j;
        }
        tv.setText(sb);
    }

    /** Damga dizilerine Orhun yazı tipini uygular; emoji ve öteki karakterler sistem yazı tipinde kalır. */
    private static class YazitSpan extends MetricAffectingSpan {
        private final Typeface tf;

        YazitSpan(Typeface tf) {
            this.tf = tf;
        }

        @Override
        public void updateMeasureState(TextPaint p) {
            uygula(p);
        }

        @Override
        public void updateDrawState(TextPaint tp) {
            uygula(tp);
        }

        private void uygula(TextPaint p) {
            Typeface eski = p.getTypeface();
            int stil = eski == null ? Typeface.NORMAL : eski.getStyle();
            p.setTypeface(Typeface.create(tf, stil));
        }
    }

    // ---- görselden çeviri --------------------------------------------------------------

    private void gorselSec() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, ISTEK_GORSEL);
        } catch (Throwable t) {
            Toast.makeText(this, "Galeri açılamadı: " + t, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int istek, int sonuc, Intent veri) {
        super.onActivityResult(istek, sonuc, veri);
        if (istek != ISTEK_GORSEL || sonuc != RESULT_OK || veri == null) return;
        final Uri uri = veri.getData();
        if (uri == null) return;
        Toast.makeText(this, "Görsel taranıyor…", Toast.LENGTH_SHORT).show();
        final android.graphics.Bitmap bmp = Ocr.bitmapYukle(this, uri, 2200);
        if (bmp == null) {
            Toast.makeText(this, "Görsel açılamadı.", Toast.LENGTH_LONG).show();
            return;
        }
        Ocr.tani(bmp, new Ocr.Sonuc() {
            @Override
            public void tamam(final String metin) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        gokturkceYon = false;
                        prefs.edit().putBoolean("yon_gokturkce", false).apply();
                        giris.setText(metin);
                        cevir();
                        Toast.makeText(MainActivity.this,
                                "Görselden okundu (" + metin.length() + " karakter)", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void hata(final String mesaj) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, mesaj, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}
