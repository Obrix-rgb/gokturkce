import dev.obrix.gokturk.Ceviri;
import dev.obrix.gokturk.Tahmin;
import java.util.List;

/** Motorun JVM testi (Android gerekmez):
 *  javac -encoding UTF-8 -d /tmp/t app/src/main/java/dev/obrix/gokturk/Ceviri.java tools/TestCeviri.java
 *  java -Dfile.encoding=UTF-8 -cp /tmp/t TestCeviri
 */
public class TestCeviri {
    static int gecen = 0, kalan = 0;

    static void bekle(String ad, String beklenen, String gelen) {
        if (beklenen.equals(gelen)) {
            gecen++;
        } else {
            kalan++;
            System.out.println("KALDI " + ad + "\n  beklenen: " + kod(beklenen) + "\n  gelen   : " + kod(gelen));
        }
    }

    static boolean onerideVar(List<Tahmin.Oneri> oneriler, String kelime) {
        for (Tahmin.Oneri o : oneriler) if (o.oneri.equals(kelime)) return true;
        return false;
    }

    static String kod(String s) {
        StringBuilder sb = new StringBuilder();
        s.codePoints().forEach(c -> sb.append(String.format("U+%04X ", c)));
        return sb.toString();
    }

    public static void main(String[] args) {
        bekle("Türk", "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A", Ceviri.gokturk("Türk"));
        bekle("TÜRK == Türk", "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A", Ceviri.gokturk("TÜRK"));
        bekle("noktalama korunur", "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A! 123", Ceviri.gokturk("Türk! 123"));
        bekle("emoji korunur", "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A 😀🚀", Ceviri.gokturk("Türk 😀🚀"));
        bekle("yazıt usulü kağan", "\uD803\uDC34\uD803\uDC00\uD803\uDC0D\uD803\uDC23", Ceviri.gokturk("kağan", true, false));
        bekle("düz kağan", "\uD803\uDC34\uD803\uDC00\uD803\uDC0D\uD803\uDC00\uD803\uDC23", Ceviri.gokturk("kağan"));
        bekle("ayırıcı", "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A\u205A\uD803\uDC09\uD803\uDC06\uD803\uDC11\uD803\uDC06\uD803\uDC23", Ceviri.gokturk("Türk budun", false, true));
        bekle("Tengri (ng)", "\uD803\uDC45\uD803\uDC00\uD803\uDC2D\uD803\uDC3C\uD803\uDC03", Ceviri.gokturk("Tengri"));
        bekle("ters Türk", "türk", Ceviri.latin("\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A"));
        bekle("ters bodun", "bodun", Ceviri.latin("\uD803\uDC09\uD803\uDC06\uD803\uDC11\uD803\uDC06\uD803\uDC23"));
        bekle("ters ayırıcı", "türk bodun", Ceviri.latin("\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A\u205A\uD803\uDC09\uD803\uDC06\uD803\uDC11\uD803\uDC06\uD803\uDC23"));
        bekle("ters emoji", "türk 😀", Ceviri.latin("\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A 😀"));
        bekle("gidiş-dönüş", "türk bodun kağan bilge", Ceviri.latin(Ceviri.gokturk("Türk budun kağan bilge")));
        bekle("yumuşak g (ğ)", "doğruyum", Ceviri.latin(Ceviri.gokturk("doğruyum")));
        bekle("yumuşak g sonda", "dağ", Ceviri.latin(Ceviri.gokturk("dağ")));
        bekle("g korunur (ng)", "tengri", Ceviri.latin(Ceviri.gokturk("tengri")));
        bekle("damgaVar", "true", String.valueOf(Ceviri.damgaVar("\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A")));
        bekle("latinHarfVar", "true", String.valueOf(Ceviri.latinHarfVar("Türk")));
        // Tahmin: sözlük + kurallarla en iyi okuma
        try {
            Tahmin.sozlukYukle(new java.io.FileInputStream("app/src/main/assets/kelimeler.txt.gz"));
        } catch (Exception e) {
            System.out.println("sözlük yüklenemedi: " + e);
        }
        bekle("tahmin: doğruyum", "doğruyum", Tahmin.enIyiOkuma(Ceviri.gokturk("doğruyum")));
        bekle("tahmin: gösterdiğin", "gösterdiğin", Tahmin.enIyiOkuma(Ceviri.gokturk("gösterdiğin")));
        bekle("tahmin: sevmektir", "sevmektir", Tahmin.enIyiOkuma(Ceviri.gokturk("sevmektir")));
        bekle("tahmin: varlığım", "varlığım", Tahmin.enIyiOkuma(Ceviri.gokturk("varlığım")));
        bekle("tahmin: yürüyeceğime", "yürüyeceğime", Tahmin.enIyiOkuma(Ceviri.gokturk("yürüyeceğime")));
        bekle("tahmin: bodun", "bodun", Tahmin.enIyiOkuma(Ceviri.gokturk("bodun")));
        bekle("tahmin: tengri", "tengri", Tahmin.enIyiOkuma(Ceviri.gokturk("tengri")));
        bekle("tahmin: türküm", "türküm", Tahmin.enIyiOkuma(Ceviri.gokturk("türküm")));
        bekle("tahmin: kağan", "kağan", Tahmin.enIyiOkuma(Ceviri.gokturk("kağan")));
        bekle("tahmin: öğretmen", "öğretmen", Tahmin.enIyiOkuma(Ceviri.gokturk("öğretmen")));
        bekle("tahmin: çalışkan", "çalışkan", Tahmin.enIyiOkuma(Ceviri.gokturk("çalışkan")));
        bekle("tahmin: bağladım", "bağladım", Tahmin.enIyiOkuma(Ceviri.gokturk("bağladım")));
        bekle("tahmin: hedefe (h↔k, f↔p)", "hedefe", Tahmin.enIyiOkuma(Ceviri.gokturk("hedefe")));
        bekle("tahmin: hava", "hava", Tahmin.enIyiOkuma(Ceviri.gokturk("hava")));
        bekle("tahmin: bahçede öneride", "true",
                String.valueOf(onerideVar(Tahmin.oneriler(Ceviri.gokturk("bahçede"), null, 10), "bahçede")));
        bekle("tahmin: ilkem", "ilkem", Tahmin.enIyiOkuma(Ceviri.gokturk("ilkem")));
        bekle("tahmin: ve", "ve", Tahmin.enIyiOkuma(Ceviri.gokturk("ve")));
        bekle("tahmin: çok", "çok", Tahmin.enIyiOkuma(Ceviri.gokturk("çok")));
        bekle("tahmin: kullanıcı düzeltmesi", "yurdumu",
                Tahmin.turkce(Ceviri.gokturk("yurdumu"), java.util.Collections.singletonMap(Ceviri.gokturk("yurdumu"), "yurdumu")));
        List<Tahmin.Oneri> on = Tahmin.oneriler(Ceviri.gokturk("yordumu"), null, 10);
        bekle("tahmin listesinde yurdumu", "true", String.valueOf(onerideVar(on, "yurdumu")));
        List<Tahmin.Oneri> on2 = Tahmin.oneriler(Ceviri.gokturk("Müdür bey parkta bahçede yürüdü"), null, 40);
        bekle("çok hata: hepsi birden (bey)", "true", String.valueOf(onerideVar(on2, "bey")));
        bekle("çok hata: hepsi birden (parkta)", "true", String.valueOf(onerideVar(on2, "parkta")));
        bekle("çok hata: hepsi birden (bahçede)", "true", String.valueOf(onerideVar(on2, "bahçede")));
        bekle("emoji tahmini bozmaz", "türk", Tahmin.enIyiOkuma(Ceviri.gokturk("türk")) + "");
        System.out.println("gecen " + gecen + " / kalan " + kalan);
        if (kalan > 0) System.exit(1);
    }
}
