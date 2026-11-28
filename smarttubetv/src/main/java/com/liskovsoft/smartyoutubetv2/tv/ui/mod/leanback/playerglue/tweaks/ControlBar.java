/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.util.ArrayList;

class ControlBar extends LinearLayout {

    public interface OnChildFocusedListener {

        public void onChildFocusedListener(View child, View focused);
    }

    private int mChildMarginFromCenter;
    private OnChildFocusedListener mOnChildFocusedListener;
    // Can't set to static. Because we have two control bars.
    private int mLastFocusIndex = -1;
    // MOD: Sync focus index between rows
    private static int sSharedFocusIndex = -1;
    private boolean mIsSharedFocusEnabled = true;
    private boolean mDefaultFocusToMiddle = true;
    private boolean mFocusRecovery = true;

    public ControlBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        resetFocus(); // MOD: reset global focus index
    }

    public ControlBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        resetFocus(); // MOD: reset global focus index
    }

    void setDefaultFocusToMiddle(boolean defaultFocusToMiddle) {
        mDefaultFocusToMiddle = defaultFocusToMiddle;
    }

    /**
     * MOD: enable/disable focus restoration
     */
    void setFocusRecovery(boolean focusRecovery) {
        mFocusRecovery = focusRecovery;
    }

    /**
     * MOD: synced navigation between rows
     */
    void setSharedFocusEnabled(boolean enabled) {
        mIsSharedFocusEnabled = enabled;
    }

    void resetFocus() {
        setFocusIndex(-1);
    }

    int getDefaultFocusIndex() {
        return mDefaultFocusToMiddle ? getChildCount() / 2 : 0;
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        if (getChildCount() > 0) {
            // MOD: fix situation when rows have different length
            if (getFocusIndex() >= getChildCount()) {
                setFocusIndex(getChildCount() - 1);
            }

            int index = getFocusIndex() >= 0 && getFocusIndex() < getChildCount()
                    ? getFocusIndex() : getDefaultFocusIndex();

            if (getChildAt(index).requestFocus(direction, previouslyFocusedRect)) {
                return true;
            }
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if ((direction == ViewGroup.FOCUS_UP || direction == ViewGroup.FOCUS_DOWN)) {
            if (getFocusIndex() >= 0 && getFocusIndex() < getChildCount()) {
                views.add(getChildAt(getFocusIndex()));
            } else if (getChildCount() > 0) {
                views.add(getChildAt(getDefaultFocusIndex()));
            }
        } else {
            super.addFocusables(views, direction, focusableMode);
        }
    }

    public void setOnChildFocusedListener(OnChildFocusedListener listener) {
        mOnChildFocusedListener = listener;
    }

    public void setChildMarginFromCenter(int marginFromCenter) {
        mChildMarginFromCenter = marginFromCenter;
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        if (mFocusRecovery) {
            setFocusIndex(indexOfChild(child));
        }
        if (mOnChildFocusedListener != null) {
            mOnChildFocusedListener.onChildFocusedListener(child, focused);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        if (getChildCount() > 0 && getChildAt(0).findViewById(
                com.liskovsoft.smartyoutubetv2.tv.R.id.button) != null) {
            measureDDTubeSpacing();
            return;
        }

        if (mChildMarginFromCenter <= 0) {
            return;
        }

        int totalExtraMargin = 0;
        for (int i = 0; i < getChildCount() - 1; i++) {
            View first = getChildAt(i);
            View second = getChildAt(i+1);
            int measuredWidth = first.getMeasuredWidth() + second.getMeasuredWidth();
            int marginStart = mChildMarginFromCenter - measuredWidth / 2;
            LayoutParams lp = (LayoutParams) second.getLayoutParams();
            int extraMargin = marginStart - lp.getMarginStart();
            lp.setMarginStart(marginStart);
            second.setLayoutParams(lp);
            totalExtraMargin += extraMargin;
        }
        setMeasuredDimension(getMeasuredWidth() + totalExtraMargin, getMeasuredHeight());
    }

    /**
     * DDTube: spaces the controls by their circles, a fixed gap apart.
     *
     * <p>Leanback spaces controls by a fixed distance between centres. A DDTube control
     * is as wide as its label (shown under the circle on focus), so labels such as
     * "Unsubscribed" made the computed margins negative: on the emulator the circles
     * of one group overlapped each other and the centre group ran into the right-hand
     * group. Here only the circle (@id/button) counts. The labels overhang their
     * circles and may overlap neighbouring - invisible - labels, never a circle.
     *
     * <p>The bar's measured width is trimmed to the outer circles, so a group aligned
     * to an edge of the row puts its first or last circle on that edge; the overhang of
     * the outer labels is drawn outside the bar (clipChildren is off on the bar and
     * its dock).
     */
    private void measureDDTubeSpacing() {
        int gap = getResources().getDimensionPixelSize(com.liskovsoft.smartyoutubetv2.tv.R.dimen.ddtube_control_gap);
        int totalExtraMargin = 0;

        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            LayoutParams lp = (LayoutParams) child.getLayoutParams();
            int marginStart;

            if (i == 0) {
                marginStart = -overhang(child);
            } else {
                View previous = getChildAt(i - 1);
                // Distance between the circles' centres: half of each circle plus the gap.
                int centreDistance = circleWidth(previous) / 2 + gap + circleWidth(child) / 2;
                marginStart = centreDistance - (previous.getMeasuredWidth() + child.getMeasuredWidth()) / 2;
            }

            // The last control's label overhang is taken back with a negative end
            // margin rather than by trimming the measured width afterwards. Trimming
            // looked right on the first pass, but when the dock re-measured the bar at
            // exactly that width the last control had too little room and its label
            // was ellipsized ("Settin..." on the emulator).
            int marginEnd = i == getChildCount() - 1 ? -overhang(child) : 0;

            totalExtraMargin += (marginStart - lp.getMarginStart()) + (marginEnd - lp.getMarginEnd());
            if (lp.getMarginStart() != marginStart || lp.getMarginEnd() != marginEnd) {
                lp.setMarginStart(marginStart);
                lp.setMarginEnd(marginEnd);
                child.setLayoutParams(lp);
            }
        }

        setMeasuredDimension(Math.max(0, getMeasuredWidth() + totalExtraMargin), getMeasuredHeight());
    }

    private static int circleWidth(View control) {
        View circle = control.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.button);
        return circle != null && circle.getMeasuredWidth() > 0 ? circle.getMeasuredWidth() : control.getMeasuredWidth();
    }

    /** How far the control's label sticks out beyond its circle on each side. */
    private static int overhang(View control) {
        return Math.max(0, (control.getMeasuredWidth() - circleWidth(control)) / 2);
    }

    private void setFocusIndex(int index) {
        mLastFocusIndex = index;
        if (index != -1) // don't reset global focus between player launches
            sSharedFocusIndex = index;
    }

    private int getFocusIndex() {
        return mIsSharedFocusEnabled ? sSharedFocusIndex : mLastFocusIndex;
    }
}
