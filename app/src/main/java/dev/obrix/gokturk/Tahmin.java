package dev.obrix.gokturk;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * "Tahmin" — Orhun yazısında bazı sesler ayrı damgayla yazılmaz:
 * ünlüler (a/e, ı/i, o/u, ö/ü) ve ünsüzler (g/ğ, b/v) aynı damgayı paylaşır.
 * Bu yüzden geri çeviride kimi kelimeler yanlış okunabilir: dogruyum (→ doğruyum),
 * güsterdigin (→ gösterdiğin), sebmektir (→ sevmektir), yordumu (→ yurdumu)...
 *
 * Bu sınıf her kelimenin olası okumalarını üretir, Türkçe yazım kurallarına ve
 * gömülü sıklık sözlüğüne göre puanlar; en iyi okumayı kendisi seçer, puanı birbirine
 * yakın olan ("tahmin") okumaları da kullanıcıya seçenek olarak sunar.
 */
public final class Tahmin {

    private static final String SESLI = "aeıioöuü";
    private static final String INCE = "eiöü";

    /** Gömülü sıklık sözlüğü: kelime → sıra (0 = en sık). Yoksa yalnız kurallar çalışır. */
    private static HashMap<String, Integer> sozluk;
    /** Kelime → puanı yüksekten düşüğe sıralı okumalar (ilk eleman en iyi okuma). */
    private static final HashMap<String, String[]> onbellek = new HashMap<>();

    /** Bir kelime için önerilen düzeltme: mevcut okuma → alternatif okuma. */
    public static final class Oneri {
        public final String anahtar; // Göktürk damga dizisi (düzeltme anahtarı)
        public final String mevcut;
        public final String oneri;
        public final int fark;       // puan farkı (0 = başabaş tahmin)
        public final int sira;       // metindeki kelime sırası

        Oneri(String anahtar, String mevcut, String oneri, int fark, int sira) {
            this.anahtar = anahtar;
            this.mevcut = mevcut;
            this.oneri = oneri;
            this.fark = fark;
            this.sira = sira;
        }
    }

    private Tahmin() {
    }

    // ---- sözlük ------------------------------------------------------------------------

    /** Sözlüğü yükler: satır sırası = sıklık sırası. Gzip'li ya da düz metin olabilir. */
    public static synchronized void sozlukYukle(InputStream ham) {
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] tampon = new byte[8192];
            int n;
            while ((n = ham.read(tampon)) > 0) bo.write(tampon, 0, n);
            ham.close();
            byte[] veri = bo.toByteArray();
            InputStream ic = new java.io.ByteArrayInputStream(veri);
            if (veri.length > 2 && (veri[0] & 0xFF) == 0x1f && (veri[1] & 0xFF) == 0x8b) {
                ic = new GZIPInputStream(ic);
            }
            HashMap<String, Integer> m = new HashMap<>(1 << 17);
            BufferedReader r = new BufferedReader(new InputStreamReader(ic, StandardCharsets.UTF_8));
            String s;
            int i = 0;
            while ((s = r.readLine()) != null) {
                s = s.trim();
                if (s.isEmpty()) continue;
                m.put(s, i++);
            }
            r.close();
            sozluk = m;
            onbellek.clear();
        } catch (Throwable t) {
            sozluk = null;
        }
    }

    static Integer sozlukte(String w) {
        return sozluk == null ? null : sozluk.get(w);
    }

    public static boolean sozlukVar() {
        return sozluk != null;
    }

    // ---- metin yardımcıları ------------------------------------------------------------

    /** Metindeki damga dizileri (kelimeler), göründükleri sırayla. */
    public static List<String> kelimeler(String giris) {
        List<String> liste = new ArrayList<>();
        int n = giris.length(), i = 0;
        while (i < n) {
            int cp = giris.codePointAt(i);
            if (!Ceviri.damgaMi(cp)) {
                i += Character.charCount(cp);
                continue;
            }
            StringBuilder dizi = new StringBuilder();
            while (i < n) {
                int c2 = giris.codePointAt(i);
                if (!Ceviri.damgaMi(c2)) break;
                dizi.appendCodePoint(c2);
                i += Character.charCount(c2);
            }
            liste.add(dizi.toString());
        }
        return liste;
    }

    // ---- okumalar ----------------------------------------------------------------------

    /** Kelimenin tüm okumaları, en iyisi başta (önbellekli). */
    public static synchronized String[] siraliOkumalar(String anahtar) {
        String[] v = onbellek.get(anahtar);
        if (v != null) return v;

        List<String> ham = new ArrayList<>(
                new LinkedHashSet<>(Ceviri.okumalar(anahtar)));
        // ilk eleman ünlü uyumuna göre olan okumadır; eşitlikte o kalsın diye yarım puan avantaj
        final List<Double> puanlar = new ArrayList<>(ham.size());
        for (int i = 0; i < ham.size(); i++) puanlar.add(puan(ham.get(i)) + (i == 0 ? 0.5 : 0.0));
        final List<String> liste = ham;
        List<Integer> sira = new ArrayList<>();
        for (int i = 0; i < ham.size(); i++) sira.add(i);
        Collections.sort(sira, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                int c = Double.compare(puanlar.get(b), puanlar.get(a));
                if (c != 0) return c;
                return a - b;
            }
        });
        int boy = Math.min(sira.size(), 12);
        String[] sonuc = new String[boy];
        for (int i = 0; i < boy; i++) sonuc[i] = liste.get(sira.get(i));
        onbellek.put(anahtar, sonuc);
        return sonuc;
    }

    /** Kelimenin en iyi okuması (Tahmin). */
    public static String enIyiOkuma(String anahtar) {
        String[] s = siraliOkumalar(anahtar);
        return s.length == 0 ? Ceviri.latin(anahtar) : s[0];
    }

    /** Göktürk metnini Türkçeye çevirir: en iyi okumalar + kullanıcı düzeltmeleri. */
    public static String turkce(String giris, Map<String, String> duzeltme) {
        StringBuilder out = new StringBuilder();
        int n = giris.length(), i = 0;
        while (i < n) {
            int cp = giris.codePointAt(i);
            if (!Ceviri.damgaMi(cp)) {
                if (cp == Ceviri.AYIRICI || cp == '\u2E31') out.append(' ');
                else out.appendCodePoint(cp);
                i += Character.charCount(cp);
                continue;
            }
            StringBuilder dizi = new StringBuilder();
            while (i < n) {
                int c2 = giris.codePointAt(i);
                if (!Ceviri.damgaMi(c2)) break;
                dizi.appendCodePoint(c2);
                i += Character.charCount(c2);
            }
            String anahtar = dizi.toString();
            String secim = duzeltme == null ? null : duzeltme.get(anahtar);
            out.append(secim != null ? secim : enIyiOkuma(anahtar));
        }
        return out.toString();
    }

    // ---- öneriler ----------------------------------------------------------------------

    /**
     * "Tahmin" bölümü: okuyuşu kesin olmayan (puanı başabaş ya da az farklı) kelimeler için
     * alternatif okumalar. En inandırıcı öneriler önce.
     *
     * @param enFazla toplam öneri satırı üst sınırı
     */
    public static List<Oneri> oneriler(String giris, Map<String, String> duzeltme, int enFazla) {
        List<Oneri> hepsi = new ArrayList<>();
        List<String> kelimeler = kelimeler(giris);
        for (int sira = 0; sira < kelimeler.size(); sira++) {
            String anahtar = kelimeler.get(sira);
            // kullanıcı bu kelime için zaten bir düzeltme seçtiyse alternatif önerme
            if (duzeltme != null && duzeltme.containsKey(anahtar)) continue;
            String[] okumalar = siraliOkumalar(anahtar);
            String mevcut = okumalar.length == 0 ? Ceviri.latin(anahtar) : okumalar[0];
            int mevcutPuan = puan(mevcut);

            int alinan = 0;
            for (String aday : okumalar) {
                if (alinan >= 1) break;
                if (aday.equals(mevcut)) continue;
                int p = puan(aday);
                // sözlükte doğrulanmış her alternatif (kaba→hava) ya da puanı başabaş olan
                // okumalar (yordumu→yurdumu) önerilir; ikisi de değilse önerme
                if (mevcutPuan - p > 1 && sozlukPuani(aday) == 0) continue;
                hepsi.add(new Oneri(anahtar, mevcut, aday, Math.max(0, mevcutPuan - p), sira));
                alinan++;
            }
        }

        Collections.sort(hepsi, new Comparator<Oneri>() {
            @Override
            public int compare(Oneri a, Oneri b) {
                if (a.fark != b.fark) return a.fark - b.fark;
                return a.sira - b.sira;
            }
        });
        if (enFazla > 0 && hepsi.size() > enFazla) hepsi = new ArrayList<>(hepsi.subList(0, enFazla));
        return hepsi;
    }

    // ---- puanlama ----------------------------------------------------------------------

    /** Türkçe yazım kurallarına + sıklık sözlüğüne uygunluk puanı (yüksek = daha olası okuma). */
    static int puan(String w) {
        int s = sozlukPuani(w);
        int p = kuralPuani(w) + s;
        // Orhun'da h'nin kendi damgası yok (k damgası h diye de okunur); h'li okuma
        // ancak sözlük destekliyorsa geçerli (hedefe ✓, ülhüm ✗)
        if (s == 0) {
            if (w.indexOf('h') >= 0) p -= 4;
            // sözlükte doğrulanmış kelimede ünlü uyumu aranmaz (bahçede, kalem...)
            if (uyumsuz(w)) p -= 2;
        }
        return p;
    }

    static int kuralPuani(String w) {
        int n = w.length();
        int p = 0;
        boolean kalin = false, ince = false;
        int sesliNo = 0;
        for (int i = 0; i < n; i++) {
            char c = w.charAt(i);
            boolean sesli = SESLI.indexOf(c) >= 0;
            if (sesli) {
                if (INCE.indexOf(c) >= 0) ince = true;
                else kalin = true;
                // Türkçede o ve ö yalnız ilk hecede bulunur (yordumu ✗, yurdumu ✓)
                if (sesliNo > 0 && (c == 'o' || c == 'ö')) p -= 5;
                sesliNo++;
            } else if (c == 'ğ') {
                // ğ sözcük başında bulunmaz, mutlaka ünlüden sonra gelir
                if (i == 0 || SESLI.indexOf(w.charAt(i - 1)) < 0) p -= 6;
                else if (i + 1 == n) p += 1;
            } else if (c == 'g') {
                // ünlüden sonra gelen g çoğunlukla ğ'dir (dogru ✗ → doğru ✓)
                if (i > 0 && SESLI.indexOf(w.charAt(i - 1)) >= 0) p -= 2;
            } else if (c == 'b') {
                // söz içi b seyrek (sebmek ✗), v daha yaygın (sevmek ✓)
                if (i > 0 && SESLI.indexOf(w.charAt(i - 1)) >= 0) p -= 1;
            } else if (c == 'v') {
                if (i > 0 && SESLI.indexOf(w.charAt(i - 1)) >= 0) p += 1;
            }
        }
        // ünlü uyumu: sözlükte olmayan okumalarda kalın + ince ünlü bir arada olmaz
        // (puan() içinde, sözlük puanı 0 ise uygulanır)
        // yan yana iki ünlü (Türkçe kökenli sözcüklerde bulunmaz)
        for (int i = 1; i < n; i++) {
            if (SESLI.indexOf(w.charAt(i - 1)) >= 0 && SESLI.indexOf(w.charAt(i)) >= 0) p -= 4;
        }
        // tanıdık ek + uyum denetimi
        for (String ek : EKLER) {
            if (w.length() > ek.length() + 1 && w.endsWith(ek)) {
                char govdeSesli = sonSesli(w, w.length() - ek.length());
                int ekSesli = ekInceMi2(ek); // +1 ince, -1 kalın, 0 ünlüsüz
                if (govdeSesli != 0 && ekSesli != 0) {
                    boolean govdeInce = INCE.indexOf(govdeSesli) >= 0;
                    p += (govdeInce == (ekSesli > 0)) ? 1 : -1;
                }
                break;
            }
        }
        return p;
    }

    /** Kalın (a ı o u) ve ince (e i ö ü) ünlüler bir arada mı? */
    private static boolean uyumsuz(String w) {
        boolean kalin = false, ince = false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (SESLI.indexOf(c) < 0) continue;
            if (INCE.indexOf(c) >= 0) ince = true;
            else kalin = true;
        }
        return kalin && ince;
    }

    /** Sözlük puanı: kelime (ya da ekini atınca kökü) sıklık listesinde mi? */
    static int sozlukPuani(String w) {
        HashMap<String, Integer> m = sozluk;
        if (m == null) return 0;
        if (m.get(w) != null) return 12 + siklikBonus(m.get(w));
        if (TARIHI.contains(w)) return 12;
        for (String ek : EKLER) {
            if (w.length() > ek.length() + 2 && w.endsWith(ek)) {
                // ek, gövdenin son ünlüsüyle uyumlu olmalı (yürüyeceğima ✗, yürüyeceğime ✓)
                char gs = sonSesli(w, w.length() - ek.length());
                int ekS = ekInceMi2(ek); // ünlüsüz eklerde (m, n, k...) uyum aranmaz
                if (gs != 0 && ekS != 0 && (INCE.indexOf(gs) >= 0) != (ekS > 0)) continue;
                int kp = kokPuani(w.substring(0, w.length() - ek.length()));
                if (kp > 0) return kp;
            }
        }
        return 0;
    }

    /** Kök (gövde, gövde+mak/mek, gövde ğ→k) sözlükte mi? */
    static int kokPuani(String g) {
        HashMap<String, Integer> m = sozluk;
        // çekimli fiil gövdesi (yordum, gördüm...) isim gibi ek alıp yanıltmasın
        if (g.endsWith("dım") || g.endsWith("dim") || g.endsWith("dum") || g.endsWith("düm")
                || g.endsWith("tım") || g.endsWith("tim") || g.endsWith("tum") || g.endsWith("tüm")) {
            return 0;
        }
        if (m.get(g) != null) return 12 + siklikBonus(m.get(g));
        if (m.get(g + "mak") != null) return 12 + siklikBonus(m.get(g + "mak"));
        if (m.get(g + "mek") != null) return 12 + siklikBonus(m.get(g + "mek"));
        if (g.endsWith("ğ") && m.get(g.substring(0, g.length() - 1) + "k") != null) {
            return 10 + siklikBonus(m.get(g.substring(0, g.length() - 1) + "k"));
        }
        return 0;
    }

    /** Orhun yazıtlarından / eski Türkçeden sık geçen, günlük sözlükte olmayan kelimeler. */
    private static final java.util.HashSet<String> TARIHI = new java.util.HashSet<>(java.util.Arrays.asList(
            "bodun", "budun", "kağan", "hakan", "tengri", "tanrı", "türük", "ötüken", "tigin", "tegin",
            "yabgu", "şad", "hatun", "kül", "bilge", "tarkan", "toygun", "buyruk", "alp", "umay",
            "kut", "töre", "sav", "ög", "uygur", "kırgız", "tatar", "oğuz", "ongun", "ilig",
            "basmıl", "tarduş", "töles", "tokuz", "otuz", "kişi", "yer", "sub", "kümüş", "altun",
            "yılkı", "at", "koy", "sürü", "ordu", "toy", "kurultay", "ıduk", "barq", "balbal", "bitig"
    ));

    /** Çok sık geçen kelimelere ek puan (sıklık listesi gürültülü: "cok", "dogru" gibi yazımlar da var). */
    private static int siklikBonus(int sira) {
        if (sira < 300) return 3;
        if (sira < 2000) return 1;
        return 0;
    }

    private static char sonSesli(String w, int sinir) {
        for (int i = sinir - 1; i >= 0; i--) {
            if (SESLI.indexOf(w.charAt(i)) >= 0) return w.charAt(i);
        }
        return 0;
    }

    private static boolean ekInceMi(String ek) {
        return ekInceMi2(ek) > 0;
    }

    /** Ekin ünlüsü: +1 ince, -1 kalın, 0 hiç ünlü yok. */
    private static int ekInceMi2(String ek) {
        for (int i = 0; i < ek.length(); i++) {
            char c = ek.charAt(i);
            if (SESLI.indexOf(c) >= 0) return INCE.indexOf(c) >= 0 ? 1 : -1;
        }
        return 0;
    }

    /** Sık kullanılan ekler (uzun olanlar önce). */
    private static final String[] EKLER = {
            "lerimizi", "larımızı", "lerimiz", "larımız", "lerinizi", "larınızı",
            "lerine", "larına", "lerini", "larını", "lerimi", "larımı", "lerim", "larım",
            "imizi", "ımızı", "imiz", "ımız", "imi", "ımı", "umu", "ümü",
            "eceğime", "acağıma", "eceğim", "acağım", "eceğin", "acağın", "eceği", "acağı",
            "ecek", "acak", "mektedir", "maktadır", "mektir", "maktır",
            "dığın", "diğin", "duğun", "düğün", "dığı", "diği", "duğu", "düğü",
            "cağına", "ceğine", "cağıma", "ceğime", "cağım", "ceğim", "cağın", "ceğin",
            "madan", "meden", "ların", "lerin", "ları", "leri", "lar", "ler",
            "mış", "miş", "muş", "müş", "dır", "dir", "dur", "dür", "tır", "tir", "tur", "tür",
            "mak", "mek", "sın", "sin", "sun", "sün", "yım", "yim", "yum", "yüm",
            "dan", "den", "tan", "ten", "ın", "in", "un", "ün", "ım", "im", "um", "üm",
            "ya", "ye", "yı", "yi", "yu", "yü", "da", "de", "ta", "te", "a", "e", "ı", "i", "u", "ü",
            "m", "n", "k", "s", "z"
    };
}
