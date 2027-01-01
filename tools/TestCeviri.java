import dev.obrix.gokturk.Ceviri;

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
        bekle("gidiş-dönüş", "türk bodun kagan bilge", Ceviri.latin(Ceviri.gokturk("Türk budun kağan bilge")));
        bekle("damgaVar", "true", String.valueOf(Ceviri.damgaVar("\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1A")));
        bekle("latinHarfVar", "true", String.valueOf(Ceviri.latinHarfVar("Türk")));
        System.out.println("gecen " + gecen + " / kalan " + kalan);
        if (kalan > 0) System.exit(1);
    }
}
