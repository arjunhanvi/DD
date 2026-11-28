package androidx.leanback.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * DDTube: the focus treatment for round controls (mic, search settings, submit).
 *
 * <p>Idle: a dark grey circle with a white glyph. Focused: a near-white circle with a
 * dark glyph. No zoom, no raised shadow and no colour pulse - leanback's orb does all
 * three, and its pulse repeats for as long as the orb holds focus.
 *
 * <p>Lives in {@code androidx.leanback.widget} because {@code SearchOrbView.setOrbViewColor}
 * is package-private.
 */
final class DDTubeOrbStyle {
    private DDTubeOrbStyle() {
    }

    static void apply(SearchOrbView orb, boolean focused) {
        Context context = orb.getContext();

        orb.enableOrbColorAnimation(false);
        orb.animate().cancel();
        orb.setScaleX(1f);
        orb.setScaleY(1f);

        flatten(orb);

        orb.setOrbViewColor(ContextCompat.getColor(context,
                focused ? R.color.ddtube_search_field_focused : R.color.ddtube_search_field));

        ImageView icon = orb.findViewById(R.id.icon);
        if (icon != null) {
            icon.setColorFilter(ContextCompat.getColor(context,
                    focused ? R.color.ddtube_background : R.color.ddtube_on_surface));
        }
    }

    /**
     * Keeps the circle at Z = 0 and gives it its own drawable state.
     *
     * <p>The mutate matters: setOrbViewColor recolours the background GradientDrawable
     * in place, and every orb inflated from the same resource shares that drawable's
     * constant state. Without it, focusing the mic would paint the settings and submit
     * circles white as well.
     */
    static void flatten(SearchOrbView orb) {
        View background = orb.findViewById(R.id.search_orb);
        if (background != null) {
            Drawable drawable = background.getBackground();
            if (drawable != null) {
                drawable.mutate();
            }
            ViewCompat.setZ(background, 0f);
        }
    }
}
