package com.kotik.fpicon;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.drawable.PictureDrawable;

import com.caverock.androidsvg.SVG;

import java.io.InputStream;

/** Rasterises SVG files into transparent bitmaps (SVG support for custom icons). */
public final class SvgLoader {
    private SvgLoader() {
    }

    public static Bitmap rasterize(InputStream input, int max) throws Exception {
        SVG svg = SVG.getFromInputStream(input);
        float docWidth = svg.getDocumentWidth();
        float docHeight = svg.getDocumentHeight();
        if (docWidth <= 0f || docHeight <= 0f) {
            svg.setDocumentWidth(400f);
            svg.setDocumentHeight(400f);
            docWidth = 400f;
            docHeight = 400f;
        }
        float scale = Math.min(max / docWidth, max / docHeight);
        int width = Math.max(1, Math.round(docWidth * scale));
        int height = Math.max(1, Math.round(docHeight * scale));

        Picture picture = svg.renderToPicture(width, height);
        Bitmap bitmap = Bitmap.createBitmap(max, max, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.save();
        canvas.translate((max - width) / 2f, (max - height) / 2f);
        canvas.drawPicture(picture);
        canvas.restore();
        return bitmap;
    }

    public static Bitmap rasterize(PictureDrawable drawable, int max) {
        Bitmap bitmap = Bitmap.createBitmap(max, max, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        int width = drawable.getIntrinsicWidth();
        int height = drawable.getIntrinsicHeight();
        if (width <= 0 || height <= 0) {
            width = max;
            height = max;
        }
        float scale = Math.min((float) max / width, (float) max / height);
        int dw = Math.max(1, Math.round(width * scale));
        int dh = Math.max(1, Math.round(height * scale));
        drawable.setBounds((max - dw) / 2, (max - dh) / 2,
                (max - dw) / 2 + dw, (max - dh) / 2 + dh);
        drawable.draw(canvas);
        return bitmap;
    }
}
