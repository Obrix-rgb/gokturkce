package dev.obrix.gokturk;

/**
 * Türkçe (Latin) ↔ Göktürk (Orhun) yazı çevrimi.
 *
 * Alfabede karşılığı olmayan her şey (emoji, sayı, noktalama, başka alfabeler) AYNEN korunur.
 * Ünsüzlerin kalın/ince biçimi (𐰉/𐰋 gibi) hecedeki ünlüye göre seçilir.
 */
public final class Ceviri {

    private Ceviri() {
    }

    // ---- Orhun damgaları (Unicode 10C00–10C48) -------------------------------------------
    public static final int A = 0x10C00, Y_A = 0x10C01, Y_AE = 0x10C02,
            I = 0x10C03, Y_I = 0x10C04, Y_E = 0x10C05,
            O = 0x10C06, OE = 0x10C07, Y_OE = 0x10C08,
            AB = 0x10C09, Y_AB = 0x10C0A, AEB = 0x10C0B, Y_AEB = 0x10C0C,
            AG = 0x10C0D, Y_AG = 0x10C0E, AEG = 0x10C0F, Y_AEG = 0x10C10,
            AD = 0x10C11, Y_AD = 0x10C12, AED = 0x10C13,
            EZ = 0x10C14, Y_EZ = 0x10C15, AY = 0x10C16, Y_AY = 0x10C17, AEY = 0x10C18, Y_AEY = 0x10C19,
            AEK = 0x10C1A, Y_AEK = 0x10C1B, OEK = 0x10C1C, Y_OEK = 0x10C1D,
            AL = 0x10C1E, Y_AL = 0x10C1F, AEL = 0x10C20, ELT = 0x10C21,
            EM = 0x10C22, AN = 0x10C23, AEN = 0x10C24, Y_AEN = 0x10C25,
            ENT = 0x10C26, Y_ENT = 0x10C27, ENC = 0x10C28, Y_ENC = 0x10C29,
            ENY = 0x10C2A, Y_ENY = 0x10C2B, ANG = 0x10C2C, ENG = 0x10C2D, Y_AENG = 0x10C2E,
            EP = 0x10C2F, OP = 0x10C30, IC = 0x10C31, EC = 0x10C32, Y_EC = 0x10C33,
            AQ = 0x10C34, Y_AQ = 0x10C35, IQ = 0x10C36, Y_IQ = 0x10C37, OQ = 0x10C38, Y_OQ = 0x10C39,
            AR = 0x10C3A, Y_AR = 0x10C3B, AER = 0x10C3C,
            AS = 0x10C3D, AES = 0x10C3E, ASH = 0x10C3F, Y_ASH = 0x10C40, ESH = 0x10C41, Y_ESH = 0x10C42,
            AT = 0x10C43, Y_AT = 0x10C44, AET = 0x10C45, Y_AET = 0x10C46, OT = 0x10C47,
            BASH = 0x10C48;

    /** Yazıtlarda kelime ayırıcı: iki üst üste nokta (⁚). */
    public static final char AYIRICI = '\u205A';

    private static final String HARFLER = "abcçdefgğhıijklmnoöprsştuüvyzqwx";
    private static final String SESLILER = "aeıioöuü";
    private static final String INCE = "eiöü";

    // ---- yön ---------------------------------------------------------------------------
    /** Metinde Göktürk damgası var mı? */
    public static boolean damgaVar(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (cp >= 0x10C00 && cp <= 0x10C48) return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    /** Metinde Latin (Türkçe) harf var mı? */
    public static boolean latinHarfVar(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            char c = trKucukKucult(cp);
            if (c != 0 && HARFLER.indexOf(c) >= 0) return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    // ---- ileri: Türkçe → Göktürk -------------------------------------------------------

    public static String gokturk(String giris) {
        return gokturk(giris, false, false);
    }

    /** @param yazitUsulu yazıtlardaki gibi ünlüleri kıs (a/e yalnız ilk, ı/i yalnız son hecede)
     *  @param ayirici kelimeler arasına ⁚ koy */
    public static String gokturk(String giris, boolean yazitUsulu, boolean ayirici) {
        StringBuilder sb = new StringBuilder();
        int n = giris.length();
        int i = 0;
        while (i < n) {
            int cp = giris.codePointAt(i);
            int ilerle = Character.charCount(cp);
            char c = trKucukKucult(cp);
            if (c == 0 || HARFLER.indexOf(c) < 0) {
                sb.appendCodePoint(cp);
                i += ilerle;
                continue;
            }
            // kelimeyi topla (ardışık Latin harfleri)
            StringBuilder kelime = new StringBuilder();
            int j = i;
            while (j < n) {
                int cp2 = giris.codePointAt(j);
                char c2 = trKucukKucult(cp2);
                if (c2 == 0 || HARFLER.indexOf(c2) < 0) break;
                kelime.append(c2);
                j += Character.charCount(cp2);
            }
            sb.append(kelimeCevir(kelime.toString(), yazitUsulu));
            if (ayirici) {
                sb.append(AYIRICI);
                // kelimeler arası boşlukların yerini ⁚ alır
                while (j < n && (giris.charAt(j) == ' ' || giris.charAt(j) == '\t')) j++;
            }
            i = j;
        }
        // sonda kalan ayırıcıyı at
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == AYIRICI) sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    private static String kelimeCevir(String w, boolean yazitUsulu) {
        int n = w.length();
        boolean[] yaz = new boolean[n];
        if (yazitUsulu) {
            boolean aeYazildi = false;
            int sonII = -1;
            for (int k = 0; k < n; k++) {
                char c = w.charAt(k);
                if (c == 'a' || c == 'e') {
                    if (!aeYazildi) {
                        yaz[k] = true;
                        aeYazildi = true;
                    }
                } else if (c == 'ı' || c == 'i') {
                    sonII = k;
                } else {
                    yaz[k] = true;
                }
            }
            if (sonII >= 0) yaz[sonII] = true;
        } else {
            for (int k = 0; k < n; k++) yaz[k] = true;
        }

        StringBuilder out = new StringBuilder();
        int k = 0;
        while (k < n) {
            char c = w.charAt(k);
            if (c == 'n' && k + 1 < n) {
                char s = w.charAt(k + 1);
                if (s == 'g' || s == 'ğ') {
                    out.appendCodePoint(inceMi(w, k + 2) ? ENG : ANG);
                    k += 2;
                    continue;
                }
                if (s == 'ç') {
                    out.appendCodePoint(ENC);
                    k += 2;
                    continue;
                }
            }
            if (c == 'l' && k + 1 < n && w.charAt(k + 1) == 't') {
                out.appendCodePoint(ELT);
                k += 2;
                continue;
            }
            boolean ince = inceMi(w, k);
            switch (c) {
                case 'a':
                case 'e':
                    if (yaz[k]) out.appendCodePoint(A);
                    break;
                case 'ı':
                case 'i':
                    if (yaz[k]) out.appendCodePoint(I);
                    break;
                case 'o':
                case 'u':
                    out.appendCodePoint(O);
                    break;
                case 'ö':
                case 'ü':
                    out.appendCodePoint(OE);
                    break;
                case 'b':
                case 'v':
                case 'w':
                    out.appendCodePoint(ince ? AEB : AB);
                    break;
                case 'c':
                case 'ç':
                    out.appendCodePoint(EC);
                    break;
                case 'd':
                    out.appendCodePoint(ince ? AED : AD);
                    break;
                case 'f':
                    out.appendCodePoint(EP);
                    break;
                case 'g':
                case 'ğ':
                    out.appendCodePoint(ince ? AEG : AG);
                    break;
                case 'h':
                    out.appendCodePoint(ince ? AEK : AQ);
                    break;
                case 'j':
                    out.appendCodePoint(ince ? AEY : AY);
                    break;
                case 'k':
                case 'q':
                    out.appendCodePoint(ince ? AEK : AQ);
                    break;
                case 'l':
                    out.appendCodePoint(ince ? AEL : AL);
                    break;
                case 'm':
                    out.appendCodePoint(EM);
                    break;
                case 'n':
                    out.appendCodePoint(ince ? AEN : AN);
                    break;
                case 'p':
                    out.appendCodePoint(EP);
                    break;
                case 'r':
                    out.appendCodePoint(ince ? AER : AR);
                    break;
                case 's':
                    out.appendCodePoint(ince ? AES : AS);
                    break;
                case 'ş':
                    out.appendCodePoint(ESH);
                    break;
                case 't':
                    out.appendCodePoint(ince ? AET : AT);
                    break;
                case 'x':
                    out.appendCodePoint(ince ? AEK : AQ);
                    out.appendCodePoint(ince ? AES : AS);
                    break;
                case 'y':
                    out.appendCodePoint(ince ? AEY : AY);
                    break;
                case 'z':
                    out.appendCodePoint(EZ);
                    break;
                default:
                    break;
            }
            k++;
        }
        return out.toString();
    }

    /** k konumundaki ünsüz ince mi? Önce sağındaki, yoksa solundaki ünlüye bakılır. */
    private static boolean inceMi(String w, int k) {
        for (int p = k + 1; p < w.length(); p++) {
            char c = w.charAt(p);
            if (SESLILER.indexOf(c) >= 0) return INCE.indexOf(c) >= 0;
        }
        for (int p = k - 1; p >= 0; p--) {
            char c = w.charAt(p);
            if (SESLILER.indexOf(c) >= 0) return INCE.indexOf(c) >= 0;
        }
        for (int p = 0; p < w.length(); p++) {
            char c = w.charAt(p);
            if (SESLILER.indexOf(c) >= 0) return INCE.indexOf(c) >= 0;
        }
        return false;
    }

    // ---- geri: Göktürk → Türkçe -------------------------------------------------------

    public static String latin(String giris) {
        StringBuilder out = new StringBuilder();
        int n = giris.length();
        int i = 0;
        while (i < n) {
            int cp = giris.codePointAt(i);
            if (!damgaMi(cp)) {
                if (cp == AYIRICI || cp == '\u2E31') out.append(' ');
                else out.appendCodePoint(cp);
                i += Character.charCount(cp);
                continue;
            }
            // damga dizisini topla
            int inceSay = 0, kalinSay = 0;
            int j = i;
            StringBuilder dizi = new StringBuilder();
            while (j < n) {
                int c2 = giris.codePointAt(j);
                if (!damgaMi(c2)) break;
                dizi.appendCodePoint(c2);
                int h = harmoniKatki(c2);
                if (h > 0) inceSay++;
                else if (h < 0) kalinSay++;
                j += Character.charCount(c2);
            }
            boolean ince = inceSay > kalinSay || (inceSay == kalinSay && inceSay > 0);
            boolean ilkSesli = true;
            StringBuilder kelime = new StringBuilder();
            for (int p = 0; p < dizi.length(); ) {
                int c2 = dizi.codePointAt(p);
                boolean sesli = c2 == A || c2 == I || c2 == O || c2 == OE;
                kelime.append(tersDamga(c2, ince, ilkSesli));
                if (sesli) ilkSesli = false;
                p += Character.charCount(c2);
            }
            out.append(yumusat(kelime.toString()));
            i = j;
        }
        return out.toString();
    }

    /** +1 ince, -1 kalın, 0 nötr */
    private static int harmoniKatki(int cp) {
        switch (cp) {
            case AEB: case AEG: case AED: case AEY: case AEK: case OEK:
            case AEL: case AEN: case AER: case AES: case AET: case ESH:
            case ENG: case Y_AE: case Y_I: case Y_E: case Y_AEB:
            case Y_AEG: case Y_AD: case Y_AEY: case Y_AEK: case Y_OEK:
            case Y_AL: case Y_AEN: case Y_ESH: case Y_AET:
            case OE: case Y_OE: case IC: case EC: case Y_EC:
                return 1;
            case AB: case AG: case AD: case AY: case AQ: case IQ: case OQ:
            case AL: case AN: case AR: case AS: case AT: case ANG:
            case Y_AB: case Y_AG: case Y_AY: case Y_AQ: case Y_IQ:
            case Y_OQ: case Y_AR: case Y_AT: case ASH: case Y_ASH:
            case O:
                return -1;
            default:
                return 0;
        }
    }

    private static String tersDamga(int cp, boolean ince, boolean ilkSesli) {
        switch (cp) {
            case A: return ince ? "e" : "a";
            case Y_A: case Y_AE: return "a";
            case I: return ince ? "i" : "ı";
            case Y_I: return "i";
            case Y_E: return "e";
            case O: return ilkSesli ? "o" : "u";   // Türkçede o/ö yalnız ilk hecede bulunur
            case OE: case Y_OE: return "ü";
            case AB: case Y_AB: case AEB: case Y_AEB: return "b";
            case AG: case Y_AG: case AEG: case Y_AEG: return "g";
            case AD: case Y_AD: case AED: return "d";
            case EZ: case Y_EZ: return "z";
            case AY: case Y_AY: case AEY: case Y_AEY: return "y";
            case AEK: case Y_AEK: case OEK: case Y_OEK: return "k";
            case AL: case Y_AL: case AEL: return "l";
            case ELT: return "lt";
            case EM: return "m";
            case AN: case AEN: case Y_AEN: return "n";
            case ENT: case Y_ENT: return "nt";
            case ENC: case Y_ENC: return "nç";
            case ENY: case Y_ENY: return "ny";
            case ANG: case ENG: case Y_AENG: return "ng";
            case EP: return "p";
            case OP: return "p";
            case IC: return "iç";
            case EC: case Y_EC: return "ç";
            case AQ: case Y_AQ: case IQ: case Y_IQ: case OQ: case Y_OQ: return "k";
            case AR: case Y_AR: case AER: return "r";
            case AS: case AES: return "s";
            case ASH: case Y_ASH: case ESH: case Y_ESH: return "ş";
            case AT: case Y_AT: case AET: case Y_AET: case OT: return "t";
            case BASH: return " ";
            default: return "";
        }
    }

    public static boolean damgaMi(int cp) {
        return cp >= 0x10C00 && cp <= 0x10C48;
    }

    /** Yazıtta yumuşak g (ğ) için ayrı damga yoktur; g damgasıyla yazılır.
     *  Geri çeviride ünlüden sonra gelen g'yi ğ yapar: {@code dogruyum → doğruyum},
     *  {@code actigin → açtığın}. Ünsüzden sonraki g korunur (tengri, bilge). */
    public static String yumusat(String w) {
        int n = w.length();
        if (n < 2 || w.indexOf('g') < 0) return w;
        StringBuilder sb = new StringBuilder(w);
        for (int i = 1; i < n; i++) {
            if (w.charAt(i) != 'g') continue;
            if (SESLILER.indexOf(w.charAt(i - 1)) < 0) continue;
            sb.setCharAt(i, 'ğ');
        }
        return sb.toString();
    }

    /** Bir damga dizisinin (kelimenin) olası tüm Türkçe okumaları, en olası önce.
     *  Ünlüler (a/e, ı/i, o/u, ö/ü) ve g/ğ, b/v aynı damgayla yazıldığı için birden çok okuma doğar;
     *  ilk eleman yazının kendi kuralına (ünlü uyumuna) göre olan okumadır. */
    public static java.util.List<String> okumalar(String run) {
        java.util.List<Integer> cps = new java.util.ArrayList<>();
        for (int i = 0; i < run.length(); ) {
            int cp = run.codePointAt(i);
            if (damgaMi(cp)) cps.add(cp);
            i += Character.charCount(cp);
        }
        java.util.List<String> sonuc = new java.util.ArrayList<>();
        if (cps.isEmpty()) return sonuc;
        int inceSay = 0, kalinSay = 0;
        for (int c : cps) {
            int h = harmoniKatki(c);
            if (h > 0) inceSay++;
            else if (h < 0) kalinSay++;
        }
        boolean ince = inceSay > kalinSay || (inceSay == kalinSay && inceSay > 0);

        java.util.List<String> liste = new java.util.ArrayList<>();
        liste.add("");
        boolean ilkSesli = true;
        for (int c : cps) {
            String[] sec = secenekler(c, ince, ilkSesli);
            java.util.List<String> yeni = new java.util.ArrayList<>(liste.size() * sec.length);
            for (String a : liste) {
                for (String e : sec) yeni.add(a + e);
            }
            if (yeni.size() > 1024) yeni = yeni.subList(0, 1024);
            liste = yeni;
            if (c == A || c == I || c == O || c == OE) ilkSesli = false;
        }
        java.util.LinkedHashSet<String> benzersiz = new java.util.LinkedHashSet<>();
        for (String w : liste) {
            benzersiz.add(yumusat(w)); // g → ğ (dogruyum → doğruyum)
            if (w.indexOf('g') >= 0) benzersiz.add(w); // yumuşatılmamış hâli de (sigara, migren...)
        }
        sonuc.addAll(benzersiz);
        return sonuc;
    }

    /** Tek damganın okuma seçenekleri; ilk seçenek esas (ünlü uyumuna göre) okumadır. */
    private static String[] secenekler(int cp, boolean ince, boolean ilkSesli) {
        switch (cp) {
            case A:
            case Y_A:
            case Y_AE:
                return ince ? new String[]{"e", "a"} : new String[]{"a", "e"};
            case I:
                return ince ? new String[]{"i", "ı"} : new String[]{"ı", "i"};
            case Y_I:
                return ilkSesli ? new String[]{"i", "ı"} : new String[]{"ı", "i"};
            case Y_E:
                return new String[]{"e", "a"};
            case O:
                return new String[]{"o", "u"};
            case OE:
            case Y_OE:
                return ince ? new String[]{"ü", "ö"} : new String[]{"ö", "ü"};
            case AB:
            case Y_AB:
            case AEB:
            case Y_AEB:
                return new String[]{"b", "v"};
            case AG:
            case Y_AG:
            case AEG:
            case Y_AEG:
                return new String[]{"g", "ğ"};
            case EC:
            case Y_EC:
                return new String[]{"ç", "c"};
            case AQ:
            case Y_AQ:
            case IQ:
            case Y_IQ:
            case OQ:
            case Y_OQ:
            case AEK:
            case Y_AEK:
            case OEK:
            case Y_OEK:
                // Orhun'da h için ayrı damga yok: k damgası hem k hem h okunur (hedefe / kedepe)
                return new String[]{"k", "h"};
            case EP:
            case OP:
                // f için de ayrı damga yok: p damgası p ve f okunur (hedefe / kedepe)
                return new String[]{"p", "f"};
            default:
                return new String[]{tersDamga(cp, ince, ilkSesli)};
        }
    }

    // ---- ortak ------------------------------------------------------------------------

    /** Türkçe küçük harfe çevirir; Latin harfi değilse 0 döner.
     *  Alfabede olmayan Latin harfleri (q, w, x) ve aksanlılar en yakın karşılığa indirgenir. */
    private static char trKucukKucult(int cp) {
        if (cp < 0x80) {
            char c = (char) cp;
            if (c >= 'A' && c <= 'Z') {
                if (c == 'I') return 'ı';
                c = (char) (c + 32);
            }
            return HARFLER.indexOf(c) >= 0 ? c : 0;
        }
        switch (cp) {
            case 'İ': return 'i';
            case 'I': return 'ı';
            case 'ı': return 'ı';
            case 'ç': case 'Ç': return 'ç';
            case 'ğ': case 'Ğ': return 'ğ';
            case 'ö': case 'Ö': return 'ö';
            case 'ş': case 'Ş': return 'ş';
            case 'ü': case 'Ü': return 'ü';
            case 'â': case 'Â': case 'á': case 'à': return 'a';
            case 'î': case 'Î': case 'í': return 'i';
            case 'û': case 'Û': case 'ú': return 'u';
            case 'é': case 'É': return 'e';
            case 'ó': case 'Ó': return 'ö';
            default: return 0;
        }
    }
}
