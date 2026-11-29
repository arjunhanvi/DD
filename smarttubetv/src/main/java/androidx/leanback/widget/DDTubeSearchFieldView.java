package androidx.leanback.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * DDTube: the search affordance in the browse title bar, as a wide rounded field.
 *
 * <p>Leanback's {@link SearchOrbView} is a red circle that pulses. YouTube TV shows a
 * wide dark pill reading "Search" that inverts to near-white when focused, and that
 * single element is the most conspicuous difference between the two interfaces at the
 * top of the home screen.
 *
 * <p><b>Why this class lives in {@code androidx.leanback.widget}:</b> the two hooks it
 * needs -- {@code getLayoutResourceId()} and {@code animateOnFocus(boolean)} -- are
 * package-private in {@code SearchOrbView}. Subclassing from inside the package is the
 * only way to replace the orb's layout and its focus animation without forking the
 * widget. The rest of leanback keeps working unchanged: {@code TitleView} still finds
 * this view by {@code R.id.title_orb}, {@code BrowseSupportFragment} still hands it the
 * search click listener, and focus still moves in and out of it normally.
 *
 * <p>The inflated layout must keep the ids {@code search_orb} and {@code icon}; the
 * superclass constructor looks both up and will throw without them.
 */
public class DDTubeSearchFieldView extends SearchOrbView {
    private TextView mHint;
    private ImageView mGlyph;

    public DDTubeSearchFieldView(Context context) {
        this(context, null);
    }

    public DDTubeSearchFieldView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DDTubeSearchFieldView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);

        mHint = findViewById(R.id.ddtube_search_hint);
        mGlyph = findViewById(R.id.icon);

        // The superclass tints the pill background through its orb colours, so the
        // unfocused and focused fills are expressed as orb colours rather than being
        // baked into the drawable.
        setOrbColors(new Colors(
                ContextCompat.getColor(context, R.color.ddtube_search_field),
                ContextCompat.getColor(context, R.color.ddtube_search_field_focused),
                ContextCompat.getColor(context, R.color.ddtube_text_secondary)));

        applyFocusState(false);
    }

    /**
     * DDTube: the field keeps its own colours. BrowseFragment applies the brand
     * "search affordance" colour (yellow) to the title's search view on every resume;
     * on this field that painted the whole pill yellow after returning from Search.
     */
    @Override
    public void setOrbColors(Colors colors) {
        Context context = getContext();
        super.setOrbColors(new Colors(
                ContextCompat.getColor(context, R.color.ddtube_search_field),
                ContextCompat.getColor(context, R.color.ddtube_search_field_focused),
                ContextCompat.getColor(context, R.color.ddtube_text_secondary)));
        applyFocusState(hasFocus());
    }

    @Override
    public void setOrbColor(int color) {
        applyFocusState(hasFocus());
    }

    @Override
    int getLayoutResourceId() {
        return R.layout.ddtube_search_field;
    }

    /**
     * Replaces the orb's zoom-and-pulse with YouTube's inversion.
     *
     * <p>Deliberately does not call through to the superclass. {@code animateOnFocus}
     * scales the whole root view, raises its elevation and starts a repeating colour
     * pulse -- all of which read as "old TV launcher" on a wide pill, and the pulse
     * animates forever while the field holds focus.
     */
    @Override
    void animateOnFocus(boolean hasFocus) {
        applyFocusState(hasFocus);
    }

    private void applyFocusState(boolean hasFocus) {
        Context context = getContext();

        int fill = ContextCompat.getColor(context,
                hasFocus ? R.color.ddtube_search_field_focused : R.color.ddtube_search_field);
        int content = ContextCompat.getColor(context,
                hasFocus ? R.color.ddtube_background : R.color.ddtube_text_secondary);

        // setOrbViewColor tints the pill drawable; it is the superclass's own path for
        // colouring @id/search_orb, so the drawable stays shared and nothing is mutated
        // that another orb also draws.
        setOrbViewColor(fill);

        if (mGlyph != null) {
            mGlyph.setColorFilter(content);
        }

        if (mHint != null) {
            mHint.setTextColor(content);
        }
    }

    /**
     * Keeps the field flat and its content visible.
     */
    @Override
    public void setSearchOrbZ(float fraction) {
        // FIX (found on the emulator): leanback raises the orb background's Z, and an
        // elevated view draws above its non-elevated siblings regardless of XML
        // order. The pill background was therefore painting OVER the "Search" label
        // and the glyph, and the field rendered as an empty grey bar. Keeping the
        // background at Z = 0 restores XML order: pill first, content on top.
        //
        // Deliberately does not call super, which would set Z = unfocusedZ > 0.
        // Called from the superclass constructor, after inflation, so the view exists.
        View background = findViewById(R.id.search_orb);

        if (background != null) {
            androidx.core.view.ViewCompat.setZ(background, 0f);
        }
    }

    @Override
    public void setVisibility(int visibility) {
        super.setVisibility(visibility);

        // Re-assert the unfocused look when the title bar is re-shown after a
        // transition; leanback can leave the orb mid-animation.
        if (visibility == View.VISIBLE && !hasFocus()) {
            applyFocusState(false);
        }
    }
}
