/*
 * SPDX-License-Identifier: Apache-2.0
 */

package io.github.ariank16a.statusbarbrightness;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.UserManager;
import android.util.Log;
import android.view.Display;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Changes the brightness through the same hidden DisplayManager APIs as SystemUI. */
final class BrightnessController {

    private static final String TAG = "StatusBarBrightness";

    private final Handler mHandler;

    private final Method mGetBrightnessInfo;
    private final Method mSetTemporaryBrightness;
    private final Method mSetBrightness;
    private final Field mBrightness;
    private final Field mMinimum;
    private final Field mMaximum;
    private final Field mOverriddenByWindow;

    BrightnessController() throws ReflectiveOperationException {
        mGetBrightnessInfo = Display.class.getMethod("getBrightnessInfo");
        mSetTemporaryBrightness =
                DisplayManager.class.getMethod("setTemporaryBrightness", int.class, float.class);
        mSetBrightness = DisplayManager.class.getMethod("setBrightness", int.class, float.class);

        Class<?> info = mGetBrightnessInfo.getReturnType();
        mBrightness = info.getField("brightness");
        mMinimum = info.getField("brightnessMinimum");
        mMaximum = info.getField("brightnessMaximum");
        Field overridden = null;
        try {
            overridden = info.getField("isBrightnessOverrideByWindow");
        } catch (NoSuchFieldException e) {
            // Not available on older versions
        }
        mOverriddenByWindow = overridden;

        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        mHandler = new Handler(thread.getLooper());
    }

    Drag startDrag(Display display, Context context, float x, int width) {
        Drag drag = new Drag(display, context, x, width);
        mHandler.post(drag::readBrightness);
        return drag;
    }

    /** Moves the brightness relative to where it was when the drag started. */
    final class Drag {
        private final Display mDisplay;
        private final Context mContext;
        private final int mWidth;
        private final Runnable mUpdate = this::update;

        private volatile float mX;

        // Only used on the handler thread
        private DisplayManager mDisplayManager;
        private float mLastX;
        private float mMin;
        private float mMax;
        private float mGamma;
        private boolean mActive;

        private Drag(Display display, Context context, float x, int width) {
            mDisplay = display;
            mContext = context;
            mWidth = Math.max(width, 1);
            mX = x;
            mLastX = x;
        }

        void moveTo(float x) {
            mX = x;
            mHandler.removeCallbacks(mUpdate);
            mHandler.post(mUpdate);
        }

        void finish() {
            mHandler.post(() -> {
                update();
                apply(mSetBrightness);
            });
        }

        private void readBrightness() {
            try {
                if (mContext.getSystemService(UserManager.class)
                        .hasUserRestriction(UserManager.DISALLOW_CONFIG_BRIGHTNESS)) {
                    return;
                }
                Object info = mGetBrightnessInfo.invoke(mDisplay);
                if (info == null || mOverriddenByWindow != null
                        && mOverriddenByWindow.getBoolean(info)) {
                    return;
                }
                mMin = mMinimum.getFloat(info);
                mMax = mMaximum.getFloat(info);
                mGamma = GammaCurve.fromLinear(mBrightness.getFloat(info), mMin, mMax);
                mDisplayManager = mContext.getSystemService(DisplayManager.class);
                mActive = true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                Log.e(TAG, "Failed to read the brightness", e);
            }
        }

        private void update() {
            float x = mX;
            if (!mActive || x == mLastX) {
                return;
            }
            mGamma = Math.clamp(mGamma + (x - mLastX) / mWidth, 0f, 1f);
            mLastX = x;
            apply(mSetTemporaryBrightness);
        }

        private void apply(Method setter) {
            if (!mActive) {
                return;
            }
            try {
                setter.invoke(mDisplayManager, mDisplay.getDisplayId(),
                        GammaCurve.toLinear(mGamma, mMin, mMax));
            } catch (ReflectiveOperationException | RuntimeException e) {
                Log.e(TAG, "Failed to set the brightness", e);
                mActive = false;
            }
        }
    }
}
