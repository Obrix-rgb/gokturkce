package dev.obrix.gokturk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;

/** Görseldeki yazıyı cihaz üstünde okur (Google ML Kit, Latin alfabesi, çevrimdışı). */
public final class Ocr {

    public interface Sonuc {
        void tamam(String metin);

        void hata(String mesaj);
    }

    private Ocr() {
    }

    /** Görseli belleğe sığacak biçimde (en fazla enBuyukKenar piksel) yükler. */
    public static Bitmap bitmapYukle(Context c, Uri uri, int enBuyukKenar) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, o);
            }
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            int yan = Math.max(o.outWidth, o.outHeight);
            int oran = 1;
            while (yan / oran > enBuyukKenar) oran *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = oran;
            o2.inPreferredConfig = Bitmap.Config.ARGB_8888;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                return BitmapFactory.decodeStream(in, null, o2);
            }
        } catch (Throwable t) {
            return null;
        }
    }

    /** Metin tanıma; sonuç ana iş parçacığında gelir. */
    public static void tani(final Bitmap bmp, final Sonuc sonuc) {
        if (bmp == null) {
            sonuc.hata("Görsel açılamadı.");
            return;
        }
        final TextRecognizer[] kutu = new TextRecognizer[1];
        try {
            kutu[0] = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            InputImage giris = InputImage.fromBitmap(bmp, 0);
            kutu[0].process(giris).addOnCompleteListener(new OnCompleteListener<Text>() {
                @Override
                public void onComplete(Task<Text> gorev) {
                    try {
                        if (gorev.isSuccessful() && gorev.getResult() != null) {
                            String metin = gorev.getResult().getText();
                            if (metin == null || metin.trim().isEmpty()) {
                                sonuc.hata("Görselde okunacak yazı bulunamadı.");
                            } else {
                                sonuc.tamam(metin.trim());
                            }
                        } else {
                            Throwable e = gorev.getException();
                            sonuc.hata("Metin okunamadı" + (e == null ? "" : ": " + e.getMessage()));
                        }
                    } catch (Throwable t) {
                        sonuc.hata("Metin okunamadı: " + t);
                    } finally {
                        try {
                            if (kutu[0] != null) kutu[0].close();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            });
        } catch (Throwable t) {
            sonuc.hata("Metin tanıma başlatılamadı: " + t);
        }
    }
}
