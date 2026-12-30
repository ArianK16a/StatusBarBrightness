/*
 * SPDX-License-Identifier: Apache-2.0
 */

package io.github.ariank16a.statusbarbrightness;

import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import io.github.libxposed.api.XposedModule;

import java.lang.reflect.Method;

public final class BrightnessModule extends XposedModule {

    private static final String TAG = "StatusBarBrightness";
    private static final String SYSTEMUI = "com.android.systemui";
    private static final String STATUS_BAR_WINDOW =
            "com.android.systemui.statusbar.window.StatusBarWindowView";

    private boolean mIsMainProcess;
    private boolean mInitialized;
    private Class<?> mWindowClass;
    private DragGesture mGesture;
    private boolean mFailed;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        mIsMainProcess = SYSTEMUI.equals(param.getProcessName());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!mIsMainProcess || !SYSTEMUI.equals(param.getPackageName())) {
            return;
        }
        // Called again when SystemUI's package is reloaded in the same process. Another hook would
        // see the cancel sent by the first one and end the drag.
        if (mInitialized) {
            return;
        }
        mInitialized = true;
        try {
            mWindowClass = Class.forName(STATUS_BAR_WINDOW, false, param.getClassLoader());
            mGesture = new DragGesture(new BrightnessController());
            // The window is above both the legacy and the Compose touch handling of the status
            // bar. It doesn't override dispatchTouchEvent, so hook the inherited method.
            Method dispatchTouchEvent =
                    ViewGroup.class.getDeclaredMethod("dispatchTouchEvent", MotionEvent.class);
            hook(dispatchTouchEvent)
                    .setExceptionMode(ExceptionMode.PASSTHROUGH)
                    .intercept(this::onDispatchTouchEvent);
            log(Log.INFO, TAG, "Hooked the status bar");
        } catch (ReflectiveOperationException | RuntimeException e) {
            log(Log.ERROR, TAG, "Unsupported SystemUI, not hooking", e);
        }
    }

    private Object onDispatchTouchEvent(Chain chain) throws Throwable {
        if (chain.getThisObject().getClass() != mWindowClass || mFailed) {
            return chain.proceed();
        }

        MotionEvent event = (MotionEvent) chain.getArg(0);
        DragGesture.Result result;
        try {
            result = mGesture.onTouch((View) chain.getThisObject(), event);
        } catch (RuntimeException e) {
            log(Log.ERROR, TAG, "Disabled until SystemUI restarts", e);
            mFailed = true;
            return chain.proceed();
        }

        switch (result) {
            case STARTED:
                // SystemUI has seen the start of this gesture and could still expand the shade.
                MotionEvent cancel = MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                try {
                    chain.proceed(new Object[] {cancel});
                } finally {
                    cancel.recycle();
                }
                return true;
            case DRAGGING:
                return true;
            default:
                return chain.proceed();
        }
    }
}
