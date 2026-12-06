package com.kotik.fpicon;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;

import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

import io.github.libxposed.api.XposedInterface.Chain;
import io.github.libxposed.api.XposedInterface.Hooker;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam;
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam;

public final class FpIconModule extends XposedModule {
    private static final String TAG = "FpIcon";
    private static final String SYSTEMUI = "com.android.systemui";
    private static final String VIEW_CLASS =
            "com.android.systemui.keyguard.ui.view.DeviceEntryIconView";
    private static final String ICON_TYPE =
            "com.android.systemui.keyguard.ui.view.DeviceEntryIconView$IconType";
    private static final String ACTION_REFRESH = "com.kotik.fpicon.REFRESH";
    private static final int FALLBACK_ACCENT = 0xFF7EC8FF;

    private static Class<?> sViewClass;
    private static Class<?> sIconType;
    private static Method sGetIconState;
    private static Field sIconField;
    private static boolean sReceiverRegistered;
    private static boolean sHooked;
    private static boolean sApplying;

    private static final WeakHashMap<ImageView, Boolean> TRACKED = new WeakHashMap<>();
    private static final WeakHashMap<ImageView, Drawable> ORIGINALS = new WeakHashMap<>();
    private static final WeakHashMap<ImageView, Drawable> APPLIED = new WeakHashMap<>();
    private static WeakReference<ImageView> sLastIcon = new WeakReference<>(null);

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        log(Log.INFO, TAG, "module loaded in " + param.getProcessName());
    }

    @Override
    public void onPackageLoaded(PackageLoadedParam param) {
        if (!SYSTEMUI.equals(param.getPackageName()) || sHooked) {
            return;
        }
        try {
            final ClassLoader cl = param.getDefaultClassLoader();
            sViewClass = cl.loadClass(VIEW_CLASS);
            sIconType = cl.loadClass(ICON_TYPE);
            sGetIconState = sViewClass.getDeclaredMethod("getIconState", sIconType, boolean.class);
            sGetIconState.setAccessible(true);
            sIconField = sViewClass.getDeclaredField("iconView");
            sIconField.setAccessible(true);

            for (final Constructor<?> ctor : sViewClass.getDeclaredConstructors()) {
                hook(ctor).intercept(new Hooker() {
                    @Override
                    public Object intercept(Chain chain) throws Throwable {
                        Object result = chain.proceed();
                        try {
                            Object view = chain.getThisObject();
                            if (view == null) {
                                log(Log.WARN, TAG, "thisObject is null");
                                return result;
                            }
                            ImageView iconView = (ImageView) sIconField.get(view);
                            if (iconView == null) {
                                log(Log.WARN, TAG, "iconView is null");
                                return result;
                            }
                            TRACKED.put(iconView, Boolean.TRUE);
                            sLastIcon = new WeakReference<>(iconView);
                            applyIcon(iconView);
                            registerRefreshReceiver(iconView.getContext());
                        } catch (Throwable t) {
                            log(Log.ERROR, TAG, "constructor apply failed", t);
                        }
                        return result;
                    }
                });
            }

            // SystemUI may replace the icon drawable after construction (unlock, AOD, doze).
            Method setImageDrawable = ImageView.class.getDeclaredMethod(
                    "setImageDrawable", Drawable.class);
            hook(setImageDrawable).intercept(new Hooker() {
                @Override
                public Object intercept(Chain chain) throws Throwable {
                    Object result = chain.proceed();
                    try {
                        Object self = chain.getThisObject();
                        if (sApplying || !(self instanceof ImageView)) {
                            return result;
                        }
                        ImageView view = (ImageView) self;
                        if (!TRACKED.containsKey(view)) {
                            return result;
                        }
                        Drawable current = view.getDrawable();
                        if (current == null || current == APPLIED.get(view)) {
                            return result;
                        }
                        ORIGINALS.put(view, current);
                        applyIcon(view);
                    } catch (Throwable t) {
                        log(Log.ERROR, TAG, "reapply failed", t);
                    }
                    return result;
                }
            });

            sHooked = true;
            log(Log.INFO, TAG, "constructor + ImageView hooks installed");
        } catch (Throwable t) {
            log(Log.ERROR, TAG, "hook failed", t);
        }
    }

    private static void applyIcon(ImageView iconView) {
        if (sApplying) {
            return;
        }
        sApplying = true;
        try {
            Context ctx = iconView.getContext();
            Config config = readConfig(ctx);

            Drawable original = ORIGINALS.get(iconView);
            if (original == null) {
                original = iconView.getDrawable();
                if (original != null) {
                    ORIGINALS.put(iconView, original);
                }
            }

            Drawable custom = new AnimIconDrawable(config.custom, config.icon, config.shape,
                    config.animStyle, config.size / 100f, config.mask, accentColor(ctx),
                    config.speed / 100f);

            // Let the icon draw past its own bounds when the user picks a large size.
            allowOverflow(iconView);

            StateListDrawable replacement = new StateListDrawable();
            int[] lock = stateFor(false);
            int[] aod = stateFor(true);
            if (lock != null) {
                replacement.addState(lock, custom);
            }
            if (aod != null && aod.length > 0) {
                replacement.addState(aod, custom);
            }
            if (original != null) {
                replacement.addState(new int[0], original);
            }

            Drawable old = iconView.getDrawable();
            if (old instanceof AnimIconDrawable && old != custom) {
                ((AnimIconDrawable) old).setVisible(false, false);
            }
            iconView.setImageDrawable(replacement);
            APPLIED.put(iconView, replacement);
            Log.i(TAG, "icon applied: " + config.icon + " shape=" + config.shape
                    + " anim=" + config.animStyle + " size=" + config.size
                    + " mask=" + config.mask + " speed=" + config.speed
                    + " custom=" + (config.custom != null));
        } catch (Throwable t) {
            Log.e(TAG, "applyIcon failed", t);
        } finally {
            sApplying = false;
        }
    }

    private static void allowOverflow(ImageView iconView) {
        try {
            ViewParent parent = iconView.getParent();
            int depth = 0;
            while (parent instanceof ViewGroup && depth < 3) {
                ViewGroup group = (ViewGroup) parent;
                group.setClipChildren(false);
                group.setClipToPadding(false);
                parent = group.getParent();
                depth++;
            }
        } catch (Throwable ignored) {
        }
    }

    private static int accentColor(Context ctx) {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                return ctx.getColor(android.R.color.system_accent1_200);
            } catch (Throwable ignored) {
            }
        }
        return FALLBACK_ACCENT;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int[] stateFor(boolean aod) throws Throwable {
        if (sGetIconState == null || sIconType == null) {
            return null;
        }
        Object fingerprint = Enum.valueOf((Class<? extends Enum>) sIconType, "FINGERPRINT");
        return (int[]) sGetIconState.invoke(null, fingerprint, aod);
    }

    private static Config readConfig(Context ctx) {
        Config config = new Config();
        try {
            Bundle bundle = ctx.getContentResolver().call(
                    IconProvider.CONFIG_URI, "config", null, null);
            if (bundle != null) {
                config.icon = bundle.getString("icon", "star");
                config.shape = bundle.getString("shape", "none");
                config.animStyle = bundle.getString("animstyle", "pulse");
                config.size = bundle.getInt("size", 100);
                config.speed = bundle.getInt("speed", 100);
                config.mask = bundle.getBoolean("mask", false);
                if (bundle.getBoolean("has_custom", false)) {
                    try (InputStream in = ctx.getContentResolver()
                            .openInputStream(IconProvider.ICON_URI)) {
                        if (in != null) {
                            config.custom = BitmapFactory.decodeStream(in);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "config read failed", t);
        }
        if (config.icon == null || config.icon.isEmpty()) {
            config.icon = "star";
        }
        if (config.shape == null || config.shape.isEmpty()) {
            config.shape = "none";
        }
        if (config.animStyle == null || config.animStyle.isEmpty()) {
            config.animStyle = "none";
        }
        if (config.size < 25) {
            config.size = 25;
        }
        if (config.size > 250) {
            config.size = 250;
        }
        if (config.speed < 25) {
            config.speed = 25;
        }
        if (config.speed > 300) {
            config.speed = 300;
        }
        if ("custom".equals(config.icon) && config.custom == null) {
            config.icon = "star";
        }
        return config;
    }

    private static void registerRefreshReceiver(Context ctx) {
        if (sReceiverRegistered || ctx == null) {
            return;
        }
        sReceiverRegistered = true;
        try {
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    ImageView icon = sLastIcon.get();
                    if (icon != null) {
                        applyIcon(icon);
                    }
                }
            };
            IntentFilter filter = new IntentFilter(ACTION_REFRESH);
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                ctx.registerReceiver(receiver, filter);
            }
            Log.i(TAG, "refresh receiver registered");
        } catch (Throwable t) {
            Log.e(TAG, "receiver registration failed", t);
        }
    }

    private static final class Config {
        String icon = "star";
        String shape = "none";
        String animStyle = "pulse";
        int size = 100;
        int speed = 100;
        boolean mask;
        Bitmap custom;
    }
}
