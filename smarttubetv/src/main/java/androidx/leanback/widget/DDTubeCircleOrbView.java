package androidx.leanback.widget;

import android.content.Context;
import android.util.AttributeSet;

/**
 * DDTube: a round control with YouTube-TV focus inversion. See {@link DDTubeOrbStyle}.
 * Otherwise identical to {@link SearchOrbView}: click listener, focus handling and
 * icon attributes are unchanged.
 */
public class DDTubeCircleOrbView extends SearchOrbView {
    public DDTubeCircleOrbView(Context context) {
        this(context, null);
    }

    public DDTubeCircleOrbView(Context context, AttributeSet attrs) {
        this(context, attrs, androidx.leanback.R.attr.searchOrbViewStyle);
    }

    public DDTubeCircleOrbView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        DDTubeOrbStyle.apply(this, false);
    }

    @Override
    void animateOnFocus(boolean hasFocus) {
        DDTubeOrbStyle.apply(this, hasFocus);
    }

    @Override
    public void setOrbColors(Colors colors) {
        super.setOrbColors(colors);
        // The superclass paints colors.color straight away; re-assert DDTube's fill.
        DDTubeOrbStyle.apply(this, hasFocus());
    }

    @Override
    void setSearchOrbZ(float fraction) {
        DDTubeOrbStyle.flatten(this);
    }
}
