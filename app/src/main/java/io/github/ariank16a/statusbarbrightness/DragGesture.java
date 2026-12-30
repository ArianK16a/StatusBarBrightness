/*
 * SPDX-License-Identifier: Apache-2.0
 */

package io.github.ariank16a.statusbarbrightness;

import android.view.Display;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Detects horizontal drags and turns them into brightness changes. */
final class DragGesture {

    enum Result {
        /** Not ours, SystemUI should handle the event. */
        IGNORED,
        /** The drag was recognized with this event. */
        STARTED,
        DRAGGING,
    }

    private final BrightnessController mController;

    private BrightnessController.Drag mDrag;
    private boolean mCanStart;
    private int mPointerId;
    private float mDownX;
    private float mDownY;

    DragGesture(BrightnessController controller) {
        mController = controller;
    }

    Result onTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                finishDrag();
                Display display = view.getDisplay();
                mCanStart = event.isFromSource(InputDevice.SOURCE_TOUCHSCREEN)
                        && display != null
                        && display.getDisplayId() == Display.DEFAULT_DISPLAY;
                mPointerId = event.getPointerId(0);
                mDownX = event.getX();
                mDownY = event.getY();
                return Result.IGNORED;

            case MotionEvent.ACTION_POINTER_DOWN:
                mCanStart = false;
                break;

            case MotionEvent.ACTION_MOVE:
                if (mDrag != null) {
                    int index = event.findPointerIndex(mPointerId);
                    if (index >= 0) {
                        mDrag.moveTo(event.getX(index));
                    }
                } else if (mCanStart && isHorizontal(view, event)) {
                    mCanStart = false;
                    mDrag = mController.startDrag(view.getDisplay(), view.getContext(),
                            event.getX(), view.getWidth());
                    return Result.STARTED;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mCanStart = false;
                return finishDrag() ? Result.DRAGGING : Result.IGNORED;
        }
        return mDrag != null ? Result.DRAGGING : Result.IGNORED;
    }

    private boolean isHorizontal(View view, MotionEvent event) {
        int touchSlop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
        float dx = Math.abs(event.getX() - mDownX);
        float dy = Math.abs(event.getY() - mDownY);
        if (dx > touchSlop && dx > 2 * dy) {
            return true;
        }
        if (dy > touchSlop) {
            mCanStart = false;
        }
        return false;
    }

    private boolean finishDrag() {
        if (mDrag == null) {
            return false;
        }
        mDrag.finish();
        mDrag = null;
        return true;
    }
}
