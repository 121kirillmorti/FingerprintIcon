package com.kotik.fpicon;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

/** Vector icon set, M3 Expressive shapes and animations. All drawing lives here so the
 * settings preview and the SystemUI drawable stay pixel-identical. */
public final class IconRenderer {
    /** Design-space size; every coordinate below is expressed in this space. */
    public static final float DESIGN = 144f;

    public static final String[] KEYS = {
            "star", "creeper", "tetris", "heart", "skull", "cat", "yinyang",
            "bolt", "ghost", "diamond", "smiley", "paw", "moon", "music", "custom"
    };
    public static final String[] LABELS = {
            "Звезда", "Крипер", "Тетрис", "Сердце", "Череп", "Кот", "Инь-Ян",
            "Молния", "Призрак", "Ромб", "Смайл", "Лапа", "Луна", "Нота", "Своё"
    };

    public static final String[] SHAPES = {
            "none", "circle", "square", "squircle", "slanted", "arch", "fan", "arrow",
            "semicircle", "oval", "pill", "triangle", "diamond", "clamshell", "pentagon",
            "gem", "sunny", "verysunny", "cookie4", "cookie6", "cookie7", "cookie9",
            "cookie12", "clover4", "clover8", "burst", "softburst", "boom", "flower",
            "puffy", "heart"
    };
    public static final String[] SHAPE_LABELS = {
            "Без фона", "Круг", "Квадрат", "Сквиркл", "Наклон", "Арка", "Веер", "Стрелка",
            "Полукруг", "Овал", "Пилюля", "Треугольник", "Ромб", "Ракушка", "Пятиугольник",
            "Кристалл", "Солнце", "Суперсолнце", "Cookie 4", "Cookie 6", "Cookie 7",
            "Cookie 9", "Cookie 12", "Клевер 4", "Клевер 8", "Взрыв", "Soft burst", "Бум",
            "Цветок", "Пуф", "Сердце"
    };

    public static final String[] ANIMS = {
            "none", "pulse", "ripple", "spin", "wobble", "morph", "bounce", "orbit"
    };
    public static final String[] ANIM_LABELS = {
            "Нет", "Pulse", "Ripple", "Кручение", "Wobble", "Morph", "Bounce", "Orbit"
    };

    private static final java.util.HashMap<String, Bitmap> ICON_CACHE = new java.util.HashMap<>();
    private static final java.util.HashMap<String, Path> SHAPE_CACHE = new java.util.HashMap<>();
    private static final float SHAPE_UNIT = 1000f;

    private IconRenderer() {
    }

    public static String labelOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) {
                return LABELS[i];
            }
        }
        return LABELS[0];
    }

    public static String shapeLabel(String key) {
        for (int i = 0; i < SHAPES.length; i++) {
            if (SHAPES[i].equals(key)) {
                return SHAPE_LABELS[i];
            }
        }
        return SHAPE_LABELS[0];
    }

    public static String animLabel(String key) {
        for (int i = 0; i < ANIMS.length; i++) {
            if (ANIMS[i].equals(key)) {
                return ANIM_LABELS[i];
            }
        }
        return ANIM_LABELS[0];
    }

    public static void drawIcon(Canvas canvas, Rect bounds, Bitmap custom, String key,
                                String shape, String anim, float phase, float scale,
                                boolean mask, int accent) {
        if (bounds.isEmpty()) {
            return;
        }
        float base = Math.min(bounds.width(), bounds.height());
        float size = base * clamp(scale, 0.25f, 2.5f);
        float cx = bounds.centerX();
        float cy = bounds.centerY();

        float rotation = 0f;
        float dx = 0f;
        float dy = 0f;
        float shapeScale = 1f;
        float iconScale = 1f;

        if ("spin".equals(anim)) {
            rotation = phase * 360f;
        } else if ("wobble".equals(anim)) {
            rotation = 9f * (float) Math.sin(phase * Math.PI * 2.0);
        } else if ("bounce".equals(anim)) {
            dy = -size * 0.07f * (float) Math.abs(Math.sin(phase * Math.PI * 2.0));
            iconScale = 1f - 0.03f * (float) Math.abs(Math.sin(phase * Math.PI * 2.0));
        } else if ("morph".equals(anim)) {
            shapeScale = 0.92f + 0.10f * (float) Math.sin(phase * Math.PI * 2.0);
            rotation = 12f * (float) Math.sin(phase * Math.PI * 2.0);
        } else if ("pulse".equals(anim)) {
            iconScale = 1f + 0.035f * (float) Math.sin(phase * Math.PI * 2.0);
        }

        boolean hasShape = !"none".equals(shape);

        if ("ripple".equals(anim) || "orbit".equals(anim)) {
            drawRipples(canvas, cx, cy, size, phase, accent);
        }
        if ("pulse".equals(anim) || "morph".equals(anim)) {
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Math.max(1.5f, size * 0.018f));
            ring.setColor(withAlpha(accent, (int) (110 * (1f - phase))));
            canvas.drawCircle(cx + dx, cy + dy, size * (0.47f + 0.09f * phase), ring);
        }

        float shapeRotation = "spin".equals(anim) ? 0f : rotation;

        canvas.save();
        canvas.translate(cx + dx, cy + dy);
        canvas.rotate(shapeRotation);

        if (hasShape) {
            Path unit = unitShape(shape);
            float radius = size * 0.5f * shapeScale;
            float k = radius / SHAPE_UNIT;
            canvas.save();
            canvas.scale(k, k);
            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(withAlpha(accent, 0x46));
            canvas.drawPath(unit, fill);
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1f, size * 0.012f) / k);
            stroke.setColor(withAlpha(accent, 0xB0));
            canvas.drawPath(unit, stroke);
            canvas.restore();
        }

        float iconSize = hasShape ? size * 0.66f * iconScale : size * iconScale;
        canvas.save();
        if (rotation != shapeRotation) {
            canvas.rotate(rotation - shapeRotation);
        }
        drawIconContent(canvas, custom, key, iconSize * 0.5f, mask, accent);
        canvas.restore();
        canvas.restore();

        if ("orbit".equals(anim)) {
            float r = size * 0.52f;
            double a = phase * Math.PI * 2.0;
            float px = cx + (float) (Math.cos(a) * r);
            float py = cy + (float) (Math.sin(a) * r);
            Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
            dot.setColor(accent);
            canvas.drawCircle(px, py, Math.max(2f, size * 0.022f), dot);
        }
    }

    private static void drawIconContent(Canvas canvas, Bitmap custom, String key,
                                        float half, boolean mask, int accent) {
        if ("custom".equals(key) && custom != null) {
            drawBitmap(canvas, custom, half, mask);
            return;
        }
        Bitmap bmp = vectorBitmap(key);
        RectF dst = new RectF(-half, -half, half, half);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(bmp, null, dst, paint);
    }

    private static void drawBitmap(Canvas canvas, Bitmap source, float half, boolean mask) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float w = source.getWidth();
        float h = source.getHeight();
        if (mask) {
            BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix matrix = new Matrix();
            float cover = Math.max(half * 2f / w, half * 2f / h);
            matrix.setScale(cover, cover);
            matrix.postTranslate(-w * cover / 2f, -h * cover / 2f);
            shader.setLocalMatrix(matrix);
            paint.setShader(shader);
            canvas.drawCircle(0, 0, half, paint);
        } else {
            float scale = Math.min(half * 2f / w, half * 2f / h);
            float dw = w * scale;
            float dh = h * scale;
            canvas.drawBitmap(source, null, new RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f), paint);
        }
    }

    private static void drawRipples(Canvas canvas, float cx, float cy, float size,
                                    float phase, int accent) {
        for (int i = 0; i < 2; i++) {
            float p = (phase + i * 0.5f) % 1f;
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Math.max(1.2f, size * 0.014f));
            ring.setColor(withAlpha(accent, (int) (120 * (1f - p))));
            canvas.drawCircle(cx, cy, size * (0.46f + 0.16f * p), ring);
        }
    }

    /** Cached Material 3 Expressive shape path at unit radius. */
    public static synchronized Path unitShape(String shape) {
        Path cached = SHAPE_CACHE.get(shape);
        if (cached != null) {
            return cached;
        }
        Path path = buildShape(shape, SHAPE_UNIT);
        SHAPE_CACHE.put(shape, path);
        return path;
    }

    /** Material 3 Expressive shape silhouettes, centered at (0,0). */
    private static Path buildShape(String shape, float r) {
        switch (shape) {
            case "circle":
                return circlePath(r);
            case "square": {
                Path p = new Path();
                p.addRoundRect(new RectF(-r * 0.88f, -r * 0.88f, r * 0.88f, r * 0.88f),
                        r * 0.18f, r * 0.18f, Path.Direction.CW);
                return p;
            }
            case "squircle": {
                Path p = new Path();
                p.addRoundRect(new RectF(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.95f),
                        r * 0.44f, r * 0.44f, Path.Direction.CW);
                return p;
            }
            case "slanted":
                return polyPath(r, new float[]{-0.74f, 0.86f, 0.74f, -0.86f},
                        new float[]{0.86f, 0.86f, -0.86f, -0.86f}, 0.2f);
            case "arch": {
                Path p = new Path();
                float[] radii = {r * 0.5f, r * 0.5f, r * 0.5f, r * 0.5f,
                        r * 0.16f, r * 0.16f, r * 0.16f, r * 0.16f};
                p.addRoundRect(new RectF(-r * 0.9f, -r * 0.9f, r * 0.9f, r * 0.9f),
                        radii, Path.Direction.CW);
                return p;
            }
            case "fan": {
                Path p = new Path();
                p.moveTo(-r, r);
                p.lineTo(-r, -r * 0.05f);
                RectF arc = new RectF(-r * 3f, -r, r, r * 3f);
                p.arcTo(arc, 270f, 90f, false);
                p.lineTo(r * 0.55f, r);
                p.quadTo(0f, r * 1.12f, -r * 0.55f, r);
                p.close();
                return p;
            }
            case "arrow":
                return polyPath(r,
                        new float[]{0f, 0.62f, 0.24f, 0.24f, -0.24f, -0.24f, -0.62f},
                        new float[]{-1f, -0.36f, -0.36f, 0.95f, 0.95f, -0.36f, -0.36f},
                        0.16f);
            case "semicircle": {
                Path p = new Path();
                p.addRoundRect(new RectF(-r * 0.95f, -r * 0.72f, r * 0.95f, r * 0.72f),
                        new float[]{r * 0.95f, r * 0.95f, r * 0.95f, r * 0.95f,
                                r * 0.22f, r * 0.22f, r * 0.22f, r * 0.22f},
                        Path.Direction.CW);
                return p;
            }
            case "oval": {
                Path p = new Path();
                p.addOval(new RectF(-r, -r * 0.62f, r, r * 0.62f), Path.Direction.CW);
                return p;
            }
            case "pill": {
                Path p = new Path();
                p.addRoundRect(new RectF(-r * 0.78f, -r, r * 0.78f, r),
                        r * 0.78f, r * 0.78f, Path.Direction.CW);
                return p;
            }
            case "triangle":
                return ngonPath(r, 3, -90f, 0.24f);
            case "diamond":
                return ngonPath(r, 4, -90f, 0.2f);
            case "clamshell": {
                Path p = new Path();
                p.moveTo(-r * 0.9f, r * 0.1f);
                p.arcTo(new RectF(-r * 0.9f, -r * 0.9f, r * 0.9f, r * 0.9f), 180f, 180f, false);
                p.lineTo(r * 0.9f, r * 0.1f);
                p.lineTo(r * 0.58f, r * 0.42f);
                p.quadTo(r * 0.3f, r * 0.86f, 0f, r * 0.42f);
                p.quadTo(-r * 0.3f, r * 0.86f, -r * 0.58f, r * 0.42f);
                p.close();
                return p;
            }
            case "pentagon":
                return ngonPath(r, 5, -90f, 0.2f);
            case "gem":
                return polyPath(r,
                        new float[]{0f, 0.62f, 0.52f, 0f, -0.52f, -0.62f},
                        new float[]{-1f, -0.42f, 0.5f, 0.96f, 0.5f, -0.42f}, 0.18f);
            case "sunny":
                return starPath(r, 8, 0.8f, 0f, 0.15f);
            case "verysunny":
                return starPath(r, 16, 0.72f, 0f, 0.07f);
            case "cookie4":
                return starPath(r, 4, 0.8f, 0f, 0.45f);
            case "cookie6":
                return starPath(r, 6, 0.84f, 0f, 0.45f);
            case "cookie7":
                return starPath(r, 7, 0.78f, 0f, 0.5f);
            case "cookie9":
                return starPath(r, 9, 0.8f, 0f, 0.5f);
            case "cookie12":
                return starPath(r, 12, 0.82f, 0f, 0.5f);
            case "clover4":
                return unionCircles(r, 4, 0.54f, 0.52f, 45f);
            case "clover8":
                return unionCircles(r, 8, 0.66f, 0.36f, 0f);
            case "burst":
                return starPath(r, 12, 0.55f, 0f, 0.04f);
            case "softburst":
                return starPath(r, 10, 0.78f, 0f, 0.32f);
            case "boom":
                return starPath(r, 15, 0.5f, 0f, 0.04f);
            case "flower":
                return unionCircles(r, 6, 0.52f, 0.44f, 0f);
            case "puffy":
                return starPath(r, 12, 0.86f, 0f, 0.5f);
            case "heart": {
                Path p = new Path();
                p.moveTo(0f, r * 0.72f);
                p.cubicTo(-r * 0.95f, r * 0.12f, -r * 0.82f, -r * 0.55f, -r * 0.38f, -r * 0.55f);
                p.cubicTo(-r * 0.16f, -r * 0.55f, 0f, -r * 0.34f, 0f, -r * 0.18f);
                p.cubicTo(0f, -r * 0.34f, r * 0.16f, -r * 0.55f, r * 0.38f, -r * 0.55f);
                p.cubicTo(r * 0.82f, -r * 0.55f, r * 0.95f, r * 0.12f, 0f, r * 0.72f);
                p.close();
                return p;
            }
            default:
                return circlePath(r);
        }
    }

    private static Path circlePath(float r) {
        Path p = new Path();
        p.addCircle(0f, 0f, r, Path.Direction.CW);
        return p;
    }

    private static Path starPath(float r, int points, float inner, float rotationDeg, float rounding) {
        int n = points * 2;
        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + Math.toRadians(rotationDeg) + i * Math.PI / points;
            float radius = (i % 2 == 0) ? 1f : inner;
            xs[i] = (float) Math.cos(a) * radius;
            ys[i] = (float) Math.sin(a) * radius;
        }
        return polyPath(r, xs, ys, rounding);
    }

    private static Path ngonPath(float r, int n, float rotationDeg, float rounding) {
        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + Math.toRadians(rotationDeg) + i * 2 * Math.PI / n;
            xs[i] = (float) Math.cos(a);
            ys[i] = (float) Math.sin(a);
        }
        return polyPath(r, xs, ys, rounding);
    }

    /** Polygon with quadratic corner rounding; coordinates are unit-based. */
    private static Path polyPath(float r, float[] xs, float[] ys, float rounding) {
        int n = xs.length;
        float[] ax = new float[n];
        float[] ay = new float[n];
        float[] bx = new float[n];
        float[] by = new float[n];
        float f = Math.min(0.45f, rounding * 0.5f);
        for (int i = 0; i < n; i++) {
            int prev = (i + n - 1) % n;
            int next = (i + 1) % n;
            float dx1 = (xs[prev] - xs[i]) * r;
            float dy1 = (ys[prev] - ys[i]) * r;
            float dx2 = (xs[next] - xs[i]) * r;
            float dy2 = (ys[next] - ys[i]) * r;
            float l1 = Math.max(0.0001f, (float) Math.hypot(dx1, dy1));
            float l2 = Math.max(0.0001f, (float) Math.hypot(dx2, dy2));
            ax[i] = xs[i] * r + dx1 / l1 * l1 * f;
            ay[i] = ys[i] * r + dy1 / l1 * l1 * f;
            bx[i] = xs[i] * r + dx2 / l2 * l2 * f;
            by[i] = ys[i] * r + dy2 / l2 * l2 * f;
        }
        Path p = new Path();
        p.moveTo(ax[0], ay[0]);
        for (int i = 0; i < n; i++) {
            p.quadTo(xs[i] * r, ys[i] * r, bx[i], by[i]);
            int next = (i + 1) % n;
            p.lineTo(ax[next], ay[next]);
        }
        p.close();
        return p;
    }

    private static Path unionCircles(float r, int count, float offset, float radius, float startDeg) {
        Path base = circlePath(r * 0.55f);
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians(startDeg) + i * 2 * Math.PI / count;
            Path lobe = new Path();
            lobe.addCircle((float) Math.cos(a) * r * offset,
                    (float) Math.sin(a) * r * offset, r * radius, Path.Direction.CW);
            base.op(lobe, Path.Op.UNION);
        }
        return base;
    }

    /** Small preview for a shape chip. */
    public static Bitmap shapePreview(String shape, int size, int accent) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(withAlpha(accent, 0x50));
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, size * 0.03f));
        stroke.setColor(withAlpha(accent, 0xD0));
        canvas.save();
        canvas.translate(size / 2f, size / 2f);
        float k = (size * 0.42f) / SHAPE_UNIT;
        canvas.scale(k, k);
        Path p = unitShape(shape);
        stroke.setStrokeWidth(Math.max(1f, size * 0.03f) / k);
        canvas.drawPath(p, fill);
        canvas.drawPath(p, stroke);
        canvas.restore();
        return out;
    }

    public static Bitmap placeholderBitmap(int size) {
        Bitmap temp = Bitmap.createBitmap((int) DESIGN, (int) DESIGN, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(temp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6f);
        paint.setColor(0x66FFFFFF);
        canvas.drawRoundRect(new RectF(26, 32, 118, 112), 16f, 16f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x66FFFFFF);
        canvas.drawCircle(52, 58, 9, paint);

        Path mountain = new Path();
        mountain.moveTo(34, 104);
        mountain.lineTo(62, 70);
        mountain.lineTo(82, 94);
        mountain.lineTo(94, 82);
        mountain.lineTo(110, 104);
        mountain.close();
        canvas.drawPath(mountain, paint);

        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas scaled = new Canvas(out);
        Paint filter = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        scaled.drawBitmap(temp, null, new RectF(0, 0, size, size), filter);
        return out;
    }

    /** Static preview with the given animation phase (used by the settings UI). */
    public static Bitmap previewBitmap(Bitmap custom, String key, String shape, String anim,
                                       float scale, boolean mask, int accent, int px, float phase) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        drawIcon(canvas, new Rect(0, 0, px, px), custom, key, shape, anim, phase, scale, mask, accent);
        return out;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public static synchronized Bitmap vectorBitmap(String key) {
        Bitmap cached = ICON_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Bitmap bitmap = Bitmap.createBitmap((int) DESIGN, (int) DESIGN, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);

        Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        if ("creeper".equals(key)) {
            canvas.drawRoundRect(new RectF(18, 18, 126, 126), 10, 10, paint);
            canvas.drawRect(38, 38, 58, 72, clear);
            canvas.drawRect(86, 38, 106, 72, clear);
            canvas.drawRect(58, 72, 86, 112, clear);
            canvas.drawRect(38, 88, 58, 112, clear);
            canvas.drawRect(86, 88, 106, 112, clear);
        } else if ("tetris".equals(key)) {
            float s = 30f, gap = 4f;
            float x = (DESIGN - 3 * s - 2 * gap) / 2f;
            float y = (DESIGN - 2 * s - gap) / 2f;
            canvas.drawRect(x, y, x + s, y + s, paint);
            canvas.drawRect(x + s + gap, y, x + 2 * s + gap, y + s, paint);
            canvas.drawRect(x + 2 * (s + gap), y, x + 3 * s + 2 * gap, y + s, paint);
            canvas.drawRect(x + s + gap, y + s + gap, x + 2 * s + gap, y + 2 * s + gap, paint);
        } else if ("heart".equals(key)) {
            Path path = new Path();
            path.moveTo(72, 122);
            path.cubicTo(18, 84, 20, 38, 46, 34);
            path.cubicTo(60, 32, 72, 48, 72, 60);
            path.cubicTo(72, 48, 84, 32, 98, 34);
            path.cubicTo(124, 38, 126, 84, 72, 122);
            canvas.drawPath(path, paint);
        } else if ("skull".equals(key)) {
            canvas.drawCircle(72, 62, 44, paint);
            canvas.drawRoundRect(new RectF(50, 92, 94, 122), 8, 8, paint);
            canvas.drawCircle(56, 60, 10, clear);
            canvas.drawCircle(88, 60, 10, clear);
            Path nose = new Path();
            nose.moveTo(72, 72);
            nose.lineTo(66, 86);
            nose.lineTo(78, 86);
            nose.close();
            canvas.drawPath(nose, clear);
        } else if ("cat".equals(key)) {
            Path ears = new Path();
            ears.moveTo(30, 54);
            ears.lineTo(58, 28);
            ears.lineTo(58, 66);
            ears.close();
            ears.moveTo(114, 54);
            ears.lineTo(86, 28);
            ears.lineTo(86, 66);
            ears.close();
            canvas.drawCircle(72, 78, 42, paint);
            canvas.drawPath(ears, paint);
            canvas.drawCircle(58, 74, 8, clear);
            canvas.drawCircle(86, 74, 8, clear);
            Path nose = new Path();
            nose.moveTo(72, 84);
            nose.lineTo(66, 92);
            nose.lineTo(78, 92);
            nose.close();
            canvas.drawPath(nose, clear);
        } else if ("yinyang".equals(key)) {
            canvas.drawCircle(72, 72, 50, paint);
            canvas.drawRect(72, 22, 122, 122, clear);
            canvas.drawCircle(72, 50, 22, paint);
            canvas.drawCircle(72, 94, 22, clear);
            canvas.drawCircle(72, 50, 6, clear);
            canvas.drawCircle(72, 94, 6, paint);
        } else if ("bolt".equals(key)) {
            Path path = new Path();
            path.moveTo(82, 18);
            path.lineTo(42, 82);
            path.lineTo(68, 82);
            path.lineTo(58, 126);
            path.lineTo(104, 60);
            path.lineTo(78, 60);
            path.close();
            canvas.drawPath(path, paint);
        } else if ("ghost".equals(key)) {
            Path path = new Path();
            path.moveTo(36, 116);
            path.lineTo(36, 64);
            path.cubicTo(36, 26, 108, 26, 108, 64);
            path.lineTo(108, 116);
            path.lineTo(92, 104);
            path.lineTo(76, 116);
            path.lineTo(60, 104);
            path.lineTo(44, 116);
            path.close();
            canvas.drawPath(path, paint);
            canvas.drawCircle(58, 70, 8, clear);
            canvas.drawCircle(86, 70, 8, clear);
        } else if ("diamond".equals(key)) {
            Path path = new Path();
            path.moveTo(72, 18);
            path.lineTo(122, 62);
            path.lineTo(72, 126);
            path.lineTo(22, 62);
            path.close();
            canvas.drawPath(path, paint);
        } else if ("smiley".equals(key)) {
            canvas.drawCircle(72, 72, 52, paint);
            canvas.drawCircle(58, 60, 9, clear);
            canvas.drawCircle(86, 60, 9, clear);
            Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(7);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            canvas.drawArc(new RectF(48, 72, 96, 110), 20, 140, false, arc);
        } else if ("paw".equals(key)) {
            canvas.drawCircle(72, 86, 30, paint);
            canvas.drawCircle(38, 56, 13, paint);
            canvas.drawCircle(60, 42, 13, paint);
            canvas.drawCircle(84, 42, 13, paint);
            canvas.drawCircle(106, 56, 13, paint);
        } else if ("moon".equals(key)) {
            canvas.drawCircle(72, 72, 50, paint);
            canvas.drawCircle(94, 58, 44, clear);
        } else if ("music".equals(key)) {
            canvas.drawOval(new RectF(42, 96, 80, 124), paint);
            canvas.drawRect(72, 36, 80, 112, paint);
            Path flag = new Path();
            flag.moveTo(80, 36);
            flag.lineTo(108, 50);
            flag.lineTo(80, 66);
            flag.close();
            canvas.drawPath(flag, paint);
        } else {
            Path star = new Path();
            float cx = DESIGN / 2f;
            float cy = DESIGN / 2f;
            float outer = DESIGN * 0.40f;
            float inner = outer * 0.45f;
            for (int i = 0; i < 10; i++) {
                double rr = (i % 2 == 0) ? outer : inner;
                double angle = Math.PI / 2.0 + i * Math.PI / 5.0;
                float x = (float) (cx + rr * Math.cos(angle));
                float y = (float) (cy - rr * Math.sin(angle));
                if (i == 0) {
                    star.moveTo(x, y);
                } else {
                    star.lineTo(x, y);
                }
            }
            star.close();
            canvas.drawPath(star, paint);
        }
        ICON_CACHE.put(key, bitmap);
        return bitmap;
    }
}
