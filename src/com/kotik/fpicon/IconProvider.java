package com.kotik.fpicon;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

public final class IconProvider extends ContentProvider {
    public static final String AUTHORITY = "com.kotik.fpicon.provider";
    public static final Uri CONFIG_URI = Uri.parse("content://" + AUTHORITY + "/config");
    public static final Uri ICON_URI = Uri.parse("content://" + AUTHORITY + "/icon");
    public static final String PREFS = "fpicon";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (!"config".equals(method)) {
            return null;
        }
        Context ctx = getContext();
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Bundle bundle = new Bundle();
        bundle.putString("icon", prefs.getString("icon", "star"));
        bundle.putString("shape", prefs.getString("shape", "none"));
        bundle.putString("animstyle", prefs.getString("animstyle", "pulse"));
        bundle.putInt("size", prefs.getInt("size", 100));
        bundle.putInt("speed", prefs.getInt("speed", 100));
        bundle.putBoolean("mask", prefs.getBoolean("mask", false));
        bundle.putBoolean("has_custom", customFile(ctx).isFile());
        return bundle;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = customFile(getContext());
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    static File customFile(Context ctx) {
        return new File(ctx.getFilesDir(), "custom_icon.png");
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return "image/png";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
