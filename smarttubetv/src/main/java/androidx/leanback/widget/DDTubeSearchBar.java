package androidx.leanback.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * DDTube: the search screen's text field.
 *
 * <p>Leanback colours the bar from "does anything in the bar have focus", so focusing
 * the microphone turned the text field light grey too, and idle text was drawn at
 * 50 % alpha (measured grey on the emulator). DDTube colours the field from the text
 * editor's own focus only, matching the Home search field: a dark pill with white
 * text when idle, a near-white pill with dark text and glyph while typing.
 *
 * <p>Lives in {@code androidx.leanback.widget} because {@code updateUi} is
 * package-private.
 */
public class DDTubeSearchBar extends SearchBar {
    public DDTubeSearchBar(Context context) {
        this(context, null);
    }

    public DDTubeSearchBar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DDTubeSearchBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate(); // binds mSearchTextEditor
        setupClearButton();
    }

    /**
     * DDTube: the clear button inside the field. Shown only while there is text;
     * clearing goes through the editor, so the fragment sees an empty query and brings
     * back recent searches and recently watched.
     */
    private void setupClearButton() {
        View clear = findViewById(R.id.ddtube_search_clear);
        if (clear == null || mSearchTextEditor == null) {
            return;
        }
        clear.setOnClickListener(v -> {
            mSearchTextEditor.setText("");
            mSearchTextEditor.requestFocus();
        });
        mSearchTextEditor.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                boolean hasText = s != null && s.length() > 0;
                if (!hasText && clear.hasFocus()) {
                    mSearchTextEditor.requestFocus();
                }
                clear.setVisibility(hasText ? View.VISIBLE : View.GONE);
            }
        });
    }

    /**
     * SmartTube's SearchSupportFragment replaces the editor's focus listener (to
     * control when the keyboard appears), so SearchBar's own updateUi call on editor
     * focus never runs: on the emulator the editor held the cursor while the field
     * stayed dark. Watching focus from here keeps the field state correct without
     * touching that keyboard logic.
     */
    private final android.view.ViewTreeObserver.OnGlobalFocusChangeListener mFocusWatcher =
            (oldFocus, newFocus) -> {
                if (isInBar(oldFocus) || isInBar(newFocus)) {
                    updateUi(hasFocus());
                }
            };

    private boolean isInBar(View view) {
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v == this) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusWatcher);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusWatcher);
        super.onDetachedFromWindow();
    }

    @Override
    void updateUi(boolean hasFocus) {
        super.updateUi(hasFocus);

        boolean typing = hasFocus && mSearchTextEditor != null && mSearchTextEditor.hasFocus();
        Context context = getContext();

        View items = findViewById(R.id.lb_search_bar_items);
        if (items != null) {
            Drawable background = items.getBackground();
            if (background instanceof GradientDrawable) {
                GradientDrawable pill = (GradientDrawable) background.mutate();
                pill.setAlpha(255);
                pill.setColor(ContextCompat.getColor(context,
                        typing ? R.color.ddtube_search_field_focused : R.color.ddtube_search_field));
            }
        }

        int content = ContextCompat.getColor(context, typing ? R.color.ddtube_background : R.color.ddtube_on_surface);
        int hint = ContextCompat.getColor(context, typing ? R.color.ddtube_search_hint_focused : R.color.ddtube_on_surface_muted);

        if (mSearchTextEditor != null) {
            mSearchTextEditor.setTextColor(content);
            mSearchTextEditor.setHintTextColor(hint);
        }

        ImageView glyph = findViewById(R.id.ddtube_search_glyph);
        if (glyph != null) {
            glyph.setColorFilter(typing ? content : hint);
        }

        ImageView clear = findViewById(R.id.ddtube_search_clear);
        if (clear != null) {
            clear.setColorFilter(typing || clear.isFocused()
                    ? ContextCompat.getColor(context, R.color.ddtube_background) : content);
        }
    }
}
