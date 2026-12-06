package com.kotik.fpicon;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class SettingsActivity extends Activity {
    private static final int REQ_PICK = 42;
    private static final String ACTION_REFRESH = "com.kotik.fpicon.REFRESH";
    private static final int SIZE_MIN = 25;
    private static final int SIZE_MAX = 250;

    private SharedPreferences prefs;
    private Bitmap customBitmap;

    private String selectedKey = "star";
    private String selectedShape = "none";
    private String selectedAnim = "pulse";
    private int sizePercent = 100;
    private int speedPercent = 100;
    private boolean maskEnabled;

    private int colBg;
    private int colCard;
    private int colCardHigh;
    private int colOn;
    private int colOnVar;
    private int colOutline;
    private int colAccent;
    private int colOnAccent;

    private PreviewView preview;
    private ImageView shapeBadge;
    private SeekBar speedSeek;
    private TextView sizeValue;
    private TextView speedValue;
    private TextView status;
    private Button removePhoto;

    private final Map<String, TextView> shapeChips = new LinkedHashMap<>();
    private final Map<String, TextView> animChips = new LinkedHashMap<>();
    private final Map<String, View> iconTiles = new LinkedHashMap<>();
    private final Map<String, ImageView> iconTileImages = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resolveColors();
        prefs = getSharedPreferences(IconProvider.PREFS, MODE_PRIVATE);
        customBitmap = loadCustom();
        selectedKey = prefs.getString("icon", "star");
        selectedShape = prefs.getString("shape", "none");
        selectedAnim = prefs.getString("animstyle", "pulse");
        sizePercent = clamp(prefs.getInt("size", 100), SIZE_MIN, SIZE_MAX);
        speedPercent = clamp(prefs.getInt("speed", 100), 25, 300);
        maskEnabled = prefs.getBoolean("mask", false);
        buildUi();
    }

    private void resolveColors() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                colBg = getColor(android.R.color.system_neutral1_900);
                colCard = getColor(android.R.color.system_neutral1_800);
                colCardHigh = getColor(android.R.color.system_neutral2_700);
                colOn = getColor(android.R.color.system_neutral1_50);
                colOnVar = getColor(android.R.color.system_neutral2_200);
                colOutline = getColor(android.R.color.system_neutral2_500);
                colAccent = getColor(android.R.color.system_accent1_200);
                colOnAccent = getColor(android.R.color.system_accent1_900);
                return;
            } catch (Throwable ignored) {
            }
        }
        colBg = 0xFF0E1116;
        colCard = 0xFF171C22;
        colCardHigh = 0xFF232A33;
        colOn = 0xFFE7EDF3;
        colOnVar = 0xFFA7B3BF;
        colOutline = 0xFF3A444F;
        colAccent = 0xFF7EC8FF;
        colOnAccent = 0xFF00344F;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(colBg);
        setContentView(scroll);

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        final int padH = dp(18);
        final int padTop = dp(18);
        final int padBottom = dp(36);
        root.setPadding(padH, padTop, padH, padBottom);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars =
                        insets.getInsets(android.view.WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(padH, padTop + top, padH, padBottom + bottom);
            return insets;
        });
        scroll.addView(root, new ViewGroup.LayoutParams(-1, -2));
        scroll.post(() -> scroll.scrollTo(0, 0));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        shapeBadge = new ImageView(this);
        shapeBadge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(shapeBadge, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("Fingerprint");
        title.setTextSize(28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(colOn);
        titles.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Material 3 Expressive • иконка локскрина");
        subtitle.setTextSize(12);
        subtitle.setTextColor(colOnVar);
        titles.addView(subtitle);

        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(header, params(-1, -2, dp(2), 0, 0, dp(18)));

        // Preview card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(rounded(colCardHigh, 0, dp(32), 0));
        card.setClipChildren(false);
        card.setClipToPadding(false);

        preview = new PreviewView(this);
        preview.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(preview, new LinearLayout.LayoutParams(-1, dp(250)));

        root.addView(card, params(-1, -2, 0, 0, 0, dp(18)));

        // Size
        LinearLayout sizeHeader = new LinearLayout(this);
        sizeHeader.setOrientation(LinearLayout.HORIZONTAL);
        sizeHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView sizeTitle = label("Размер", 15, colOn);
        sizeHeader.addView(sizeTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        sizeValue = label("100%", 15, colAccent);
        sizeHeader.addView(sizeValue);
        root.addView(sizeHeader, params(-1, -2, dp(6), 0, dp(6), dp(4)));

        SeekBar seek = new SeekBar(this);
        seek.setMax(SIZE_MAX - SIZE_MIN);
        seek.setProgress(sizePercent - SIZE_MIN);
        seek.setProgressTintList(ColorStateList.valueOf(colAccent));
        seek.setThumbTintList(ColorStateList.valueOf(colAccent));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(withAlpha(colOnVar, 0x40)));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                sizePercent = SIZE_MIN + progress;
                sizeValue.setText(sizePercent + "%");
                updatePreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        root.addView(seek, params(-1, -2, 0, 0, 0, dp(10)));

        // Shape chips
        root.addView(label("Форма", 15, colOn), params(-1, -2, dp(6), 0, 0, dp(6)));
        root.addView(chipScroll(IconRenderer.SHAPES, IconRenderer.SHAPE_LABELS, true, shapeChips),
                params(-1, -2, 0, 0, 0, dp(12)));

        // Animation chips
        root.addView(label("Анимация", 15, colOn), params(-1, -2, dp(6), 0, 0, dp(6)));
        root.addView(chipScroll(IconRenderer.ANIMS, IconRenderer.ANIM_LABELS, false, animChips),
                params(-1, -2, 0, 0, 0, dp(10)));

        LinearLayout speedHeader = new LinearLayout(this);
        speedHeader.setOrientation(LinearLayout.HORIZONTAL);
        speedHeader.setGravity(Gravity.CENTER_VERTICAL);
        speedHeader.addView(label("Скорость", 15, colOn), new LinearLayout.LayoutParams(0, -2, 1f));
        speedValue = label("100%", 15, colAccent);
        speedHeader.addView(speedValue);
        root.addView(speedHeader, params(-1, -2, dp(6), 0, dp(6), dp(4)));

        speedSeek = new SeekBar(this);
        speedSeek.setMax(275);
        speedSeek.setProgress(speedPercent - 25);
        speedSeek.setProgressTintList(ColorStateList.valueOf(colAccent));
        speedSeek.setThumbTintList(ColorStateList.valueOf(colAccent));
        speedSeek.setProgressBackgroundTintList(ColorStateList.valueOf(withAlpha(colOnVar, 0x40)));
        speedSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                speedPercent = 25 + progress;
                speedValue.setText(speedPercent + "%");
                updatePreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        root.addView(speedSeek, params(-1, -2, 0, 0, 0, dp(14)));

        // Mask switch
        LinearLayout maskRow = new LinearLayout(this);
        maskRow.setOrientation(LinearLayout.HORIZONTAL);
        maskRow.setGravity(Gravity.CENTER_VERTICAL);
        maskRow.setPadding(dp(12), dp(10), dp(8), dp(10));
        maskRow.setBackground(rounded(colCard, withAlpha(colOutline, 0x66), dp(18), dp(1)));

        LinearLayout maskText = new LinearLayout(this);
        maskText.setOrientation(LinearLayout.VERTICAL);
        maskText.addView(label("Круглая маска", 15, colOn));
        maskText.addView(label("Обрезать фото под круг", 12, colOnVar));
        maskRow.addView(maskText, new LinearLayout.LayoutParams(0, -2, 1f));

        final M3Switch maskSwitch = new M3Switch(this);
        maskSwitch.setColors(colAccent, colOnAccent, colCardHigh, colOnVar);
        maskSwitch.setChecked(maskEnabled, false);
        maskSwitch.setOnCheckedChangeListener((view, checked) -> {
            maskEnabled = checked;
            updatePreview();
        });
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(-2, -2);
        maskRow.addView(maskSwitch, switchParams);
        root.addView(maskRow, params(-1, -2, 0, dp(4), 0, dp(16)));

        // Icons grid
        root.addView(label("Иконка", 15, colOn), params(-1, -2, dp(6), 0, 0, dp(8)));
        root.addView(iconGrid(), params(-1, -2, 0, 0, 0, dp(12)));

        // Media buttons
        LinearLayout mediaRow = new LinearLayout(this);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);

        Button pick = new Button(this);
        pick.setText("Выбрать PNG / SVG");
        pick.setAllCaps(false);
        pick.setTextColor(colOnAccent);
        pick.setBackground(rounded(colAccent, 0, dp(24), 0));
        pick.setPadding(dp(12), dp(12), dp(12), dp(12));
        pick.setOnClickListener(v -> pickImage());
        mediaRow.addView(pick, new LinearLayout.LayoutParams(0, -2, 1.4f));

        removePhoto = new Button(this);
        removePhoto.setText("Удалить");
        removePhoto.setAllCaps(false);
        removePhoto.setTextColor(colAccent);
        removePhoto.setBackground(rounded(0x00000000, withAlpha(colOutline, 0xAA), dp(24), dp(1)));
        removePhoto.setOnClickListener(v -> removeCustomPhoto());
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(0, -2, 1f);
        removeParams.setMargins(dp(10), 0, 0, 0);
        mediaRow.addView(removePhoto, removeParams);

        root.addView(mediaRow, params(-1, -2, 0, 0, 0, dp(16)));

        Button apply = new Button(this);
        apply.setText("Применить");
        apply.setAllCaps(false);
        apply.setTextSize(16);
        apply.setTextColor(colOnAccent);
        apply.setBackground(rounded(colAccent, 0, dp(26), 0));
        apply.setOnClickListener(v -> apply());
        root.addView(apply, params(-1, dp(54), 0, dp(4), 0, dp(10)));

        status = new TextView(this);
        status.setTextSize(12);
        status.setTextColor(colOnVar);
        status.setGravity(Gravity.CENTER);
        root.addView(status, params(-1, -2, 0, 0, 0, dp(8)));

        TextView hint = new TextView(this);
        hint.setText("Если иконка не сменилась — заблокируй и разблокируй экран.\nPNG и SVG сохраняют прозрачность — фона не будет.");
        hint.setTextSize(12);
        hint.setTextColor(withAlpha(colOnVar, 0x99));
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);

        refreshShapeChips();
        refreshAnimChips();
        refreshIconTiles();
        updatePreview();
        updateStatus();
    }

    private View chipScroll(String[] keys, String[] labels, boolean withShapeIcon,
                            Map<String, TextView> store) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(2), 0, dp(2), 0);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(row, new ViewGroup.LayoutParams(-2, -2));

        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(9), dp(16), dp(9));
            chip.setSingleLine(true);
            if (withShapeIcon && !"none".equals(key)) {
                Bitmap shapeBitmap = IconRenderer.shapePreview(key, dp(18), colAccent);
                chip.setCompoundDrawablesWithIntrinsicBounds(
                        new BitmapDrawable(getResources(), shapeBitmap), null, null, null);
                chip.setCompoundDrawablePadding(dp(7));
            }
            chip.setOnClickListener(v -> {
                if (withShapeIcon) {
                    selectedShape = key;
                    refreshShapeChips();
                } else {
                    selectedAnim = key;
                    refreshAnimChips();
                }
                updatePreview();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, dp(8), 0);
            row.addView(chip, lp);
            store.put(key, chip);
        }
        return scroll;
    }

    private View iconGrid() {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);

        for (int i = 0; i < IconRenderer.KEYS.length; i++) {
            final String key = IconRenderer.KEYS[i];

            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(2), dp(8), dp(2), dp(8));

            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cell.addView(image, new LinearLayout.LayoutParams(dp(44), dp(44)));

            TextView name = new TextView(this);
            name.setText(IconRenderer.labelOf(key));
            name.setTextSize(10);
            name.setTextColor(colOnVar);
            name.setGravity(Gravity.CENTER);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
            nameParams.setMargins(0, dp(5), 0, 0);
            cell.addView(name, nameParams);

            cell.setOnClickListener(v -> {
                if ("custom".equals(key) && !IconProvider.customFile(this).isFile()) {
                    pickImage();
                    return;
                }
                selectedKey = key;
                refreshIconTiles();
                updatePreview();
                updateStatus();
            });

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = -2;
            lp.columnSpec = GridLayout.spec(i % 4, 1f);
            lp.rowSpec = GridLayout.spec(i / 4);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            grid.addView(cell, lp);

            iconTiles.put(key, cell);
            iconTileImages.put(key, image);
        }
        return grid;
    }

    private void refreshShapeChips() {
        for (Map.Entry<String, TextView> e : shapeChips.entrySet()) {
            boolean selected = e.getKey().equals(selectedShape);
            TextView chip = e.getValue();
            chip.setTextColor(selected ? colOnAccent : colOn);
            chip.setBackground(rounded(selected ? colAccent : colCardHigh,
                    selected ? 0 : withAlpha(colOutline, 0x88), dp(20), dp(1)));
        }
    }

    private void refreshAnimChips() {
        for (Map.Entry<String, TextView> e : animChips.entrySet()) {
            boolean selected = e.getKey().equals(selectedAnim);
            TextView chip = e.getValue();
            chip.setTextColor(selected ? colOnAccent : colOn);
            chip.setBackground(rounded(selected ? colAccent : colCardHigh,
                    selected ? 0 : withAlpha(colOutline, 0x88), dp(20), dp(1)));
        }
    }

    private void refreshIconTiles() {
        for (Map.Entry<String, ImageView> e : iconTileImages.entrySet()) {
            String key = e.getKey();
            Bitmap bitmap;
            if ("custom".equals(key) && customBitmap == null) {
                bitmap = IconRenderer.placeholderBitmap(dp(44));
            } else {
                bitmap = IconRenderer.previewBitmap(
                        "custom".equals(key) ? customBitmap : null,
                        key, "none", "none", 1f, false, colAccent, dp(44), 0f);
            }
            e.getValue().setImageBitmap(bitmap);

            View tile = iconTiles.get(key);
            if (tile != null) {
                boolean selected = key.equals(selectedKey);
                tile.setBackground(rounded(selected ? withAlpha(colAccent, 0x2E) : 0x00000000,
                        selected ? colAccent : 0x00000000, dp(16), selected ? dp(1) : 0));
            }
        }
        if (removePhoto != null) {
            boolean has = IconProvider.customFile(this).isFile();
            removePhoto.setEnabled(has);
            removePhoto.setAlpha(has ? 1f : 0.4f);
        }
    }

    private void updatePreview() {
        if (preview == null) {
            return;
        }
        preview.setState(customBitmap, selectedKey, selectedShape, selectedAnim,
                sizePercent / 100f, maskEnabled, colAccent, speedPercent / 100f);
        if (sizeValue != null) {
            sizeValue.setText(sizePercent + "%");
        }
        if (shapeBadge != null) {
            int badgeColor = "none".equals(selectedShape)
                    ? withAlpha(colOnVar, 0x66) : colAccent;
            String badgeShape = "none".equals(selectedShape) ? "circle" : selectedShape;
            shapeBadge.setImageBitmap(
                    IconRenderer.shapePreview(badgeShape, dp(40), badgeColor));
        }
        boolean animated = !"none".equals(selectedAnim);
        if (speedSeek != null) {
            speedSeek.setEnabled(animated);
            speedSeek.setAlpha(animated ? 1f : 0.35f);
        }
        if (speedValue != null) {
            speedValue.setAlpha(animated ? 1f : 0.35f);
        }
    }

    private void updateStatus() {
        if (status == null) {
            return;
        }
        status.setText("Иконка: " + IconRenderer.labelOf(selectedKey)
                + "  •  " + IconRenderer.shapeLabel(selectedShape)
                + "  •  " + IconRenderer.animLabel(selectedAnim)
                + "  •  " + sizePercent + "%"
                + "  •  " + speedPercent + "% скорость");
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "image/svg+xml", "*/*"});
        try {
            startActivityForResult(intent, REQ_PICK);
        } catch (Throwable t) {
            Toast.makeText(this, "Не найден файловый менеджер", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            Bitmap processed = loadImage(uri);
            if (processed == null) {
                throw new IllegalStateException("не удалось прочитать файл");
            }
            try (OutputStream out = new FileOutputStream(IconProvider.customFile(this))) {
                processed.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            customBitmap = processed;
            selectedKey = "custom";
            refreshIconTiles();
            updatePreview();
            updateStatus();
            Toast.makeText(this, "Добавлено. Нажми «Применить».", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Ошибка: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private Bitmap loadImage(Uri uri) throws Exception {
        String mime = null;
        String name = null;
        try {
            mime = getContentResolver().getType(uri);
            try (Cursor cursor = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    name = cursor.getString(0);
                }
            }
        } catch (Throwable ignored) {
        }
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        boolean svg = "image/svg+xml".equals(mime) || lower.endsWith(".svg");

        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IllegalStateException("no stream");
            }
            if (svg) {
                return SvgLoader.rasterize(in, 512);
            }
            Bitmap source = BitmapFactory.decodeStream(in);
            if (source == null) {
                throw new IllegalStateException("decode failed");
            }
            boolean icon = "image/png".equals(mime) || lower.endsWith(".png")
                    || "image/webp".equals(mime) || lower.endsWith(".webp");
            if (icon) {
                return fitIntoSquare(source, 512);
            }
            return centerCropSquare(source, 512);
        }
    }

    private Bitmap fitIntoSquare(Bitmap source, int max) {
        float scale = Math.min((float) max / source.getWidth(), (float) max / source.getHeight());
        int width = Math.max(1, Math.round(source.getWidth() * scale));
        int height = Math.max(1, Math.round(source.getHeight() * scale));
        Bitmap out = Bitmap.createBitmap(max, max, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float left = (max - width) / 2f;
        float top = (max - height) / 2f;
        canvas.drawBitmap(source, null, new RectF(left, top, left + width, top + height), paint);
        return out;
    }

    private Bitmap centerCropSquare(Bitmap source, int max) {
        int width = source.getWidth();
        int height = source.getHeight();
        int square = Math.min(width, height);
        Bitmap cropped = Bitmap.createBitmap(source, (width - square) / 2, (height - square) / 2,
                square, square);
        return Bitmap.createScaledBitmap(cropped, max, max, true);
    }

    private void removeCustomPhoto() {
        File file = IconProvider.customFile(this);
        if (file.delete()) {
            customBitmap = null;
            if ("custom".equals(selectedKey)) {
                selectedKey = "star";
            }
            refreshIconTiles();
            updatePreview();
            updateStatus();
            Toast.makeText(this, "Удалено", Toast.LENGTH_SHORT).show();
        }
    }

    private void apply() {
        String key = selectedKey;
        if ("custom".equals(key) && !IconProvider.customFile(this).isFile()) {
            key = "star";
            selectedKey = key;
            refreshIconTiles();
        }
        prefs.edit()
                .putString("icon", key)
                .putString("shape", selectedShape)
                .putString("animstyle", selectedAnim)
                .putInt("size", sizePercent)
                .putInt("speed", speedPercent)
                .putBoolean("mask", maskEnabled)
                .apply();

        Intent refresh = new Intent(ACTION_REFRESH);
        refresh.setPackage("com.android.systemui");
        sendBroadcast(refresh);
        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        updateStatus();
    }

    private Bitmap loadCustom() {
        File file = IconProvider.customFile(this);
        if (!file.isFile()) {
            return null;
        }
        return BitmapFactory.decodeFile(file.getAbsolutePath());
    }

    private TextView label(String text, int sizeSp, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        return view;
    }

    private GradientDrawable rounded(int fill, int stroke, int radius, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, stroke);
        }
        return drawable;
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout.LayoutParams params(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
        lp.setMargins(left, top, right, bottom);
        return lp;
    }
}
