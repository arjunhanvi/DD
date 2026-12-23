package com.liskovsoft.smartyoutubetv2.tv.ui.search.keyboard;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * DDTube: the on-screen keyboard that is part of the Search screen. It is driven only
 * by the remote (D-pad + OK) and never opens the Android input method.
 *
 * <p>Two layouts share one grid of seven columns: letters (a-z, plus - and ') and
 * numbers/symbols. The bottom row holds the mode switch, Space, Backspace, Clear and
 * Search. Every key is an ordinary focusable view, so Android's focus search moves
 * between them by position.
 */
public class DDTubeKeyboardView extends LinearLayout {
    public interface Listener {
        void onText(String text);

        void onBackspace();

        void onClear();

        void onSearch();
    }

    private static final String[][] LETTERS = {
            {"A", "B", "C", "D", "E", "F", "G"},
            {"H", "I", "J", "K", "L", "M", "N"},
            {"O", "P", "Q", "R", "S", "T", "U"},
            {"V", "W", "X", "Y", "Z", "-", "'"},
    };

    private static final String[][] SYMBOLS = {
            {"1", "2", "3", "4", "5", "6", "7"},
            {"8", "9", "0", ".", ",", "?", "!"},
            {"@", "#", "&", "(", ")", ":", ";"},
            {"\"", "/", "+", "=", "_", "$", "%"},
    };

    private static final String KEY_MODE = "mode";
    private static final String KEY_SPACE = "space";
    private static final String KEY_BACKSPACE = "backspace";
    private static final String KEY_CLEAR = "clear";
    private static final String KEY_SEARCH = "search";

    /** Called for LEFT on the first key of a row; return true if focus was moved. */
    public interface LeftEdgeHandler {
        boolean onLeftEdge(int row);
    }

    private LeftEdgeHandler mLeftEdgeHandler;

    /** Called for DOWN on the bottom row; return true if focus was moved. */
    public interface BottomEdgeHandler {
        boolean onBottomEdge();
    }

    private BottomEdgeHandler mBottomEdgeHandler;

    public void setBottomEdgeHandler(BottomEdgeHandler handler) {
        mBottomEdgeHandler = handler;
    }

    public void setLeftEdgeHandler(LeftEdgeHandler handler) {
        mLeftEdgeHandler = handler;
    }

    private final List<TextView> mCharKeys = new ArrayList<>();
    private TextView mModeKey;
    private boolean mSymbols;
    private Listener mListener;
    private View mLastFocused;

    public DDTubeKeyboardView(Context context) {
        this(context, null);
    }

    public DDTubeKeyboardView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        build();
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    /** Focus the key that last had focus (the first letter the first time). */
    public boolean focusKeys() {
        View target = mLastFocused != null && mLastFocused.isShown() ? mLastFocused
                : (!mCharKeys.isEmpty() ? mCharKeys.get(0) : null);
        return target != null && target.requestFocus();
    }

    /**
     * Seven letter columns plus a narrow column on the right for Delete and the
     * letters/symbols switch. Under the grid: SPACE, CLEAR and SEARCH as pills.
     * Keys show capitals; what they type is lower case (see onKey).
     */
    private void build() {
        for (int row = 0; row < LETTERS.length; row++) {
            LinearLayout line = newRow();
            for (int col = 0; col < LETTERS[row].length; col++) {
                TextView key = newKey(LETTERS[row][col], 1);
                key.setTag(R.id.ddtube_key_kind, null);
                mCharKeys.add(key);
                line.addView(key);
            }
            if (row == 0) {
                TextView backspace = kindKey(R.string.ddtube_kb_backspace, KEY_BACKSPACE, 1.3f);
                backspace.setContentDescription(backspace.getText());
                android.graphics.drawable.Drawable icon = ContextCompat.getDrawable(getContext(), R.drawable.ddtube_key_backspace).mutate();
                backspace.setText(iconLabel(icon));
                // The glyph is an image, so it is inverted by hand on the white focus fill.
                backspace.setOnFocusChangeListener((v, hasFocus) -> {
                    if (hasFocus) {
                        mLastFocused = v;
                    }
                    icon.setColorFilter(hasFocus ? 0xFF000000 : 0xFFFFFFFF, android.graphics.PorterDuff.Mode.SRC_IN);
                    v.invalidate();
                });
                line.addView(backspace);
            } else if (row == 1) {
                mModeKey = kindKey(R.string.ddtube_kb_symbols, KEY_MODE, 1.3f);
                mModeKey.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_kb_small_text));
                line.addView(mModeKey);
            } else {
                line.addView(spacer(1.3f));
            }
            addView(line);
        }

        LinearLayout bottom = newRow();
        bottom.setPadding(0, getResources().getDimensionPixelSize(R.dimen.ddtube_kb_gap), 0, 0);
        bottom.addView(pill(R.string.ddtube_kb_space, KEY_SPACE));
        bottom.addView(pill(R.string.ddtube_kb_clear, KEY_CLEAR));
        TextView search = pill(R.string.ddtube_kb_search, KEY_SEARCH);
        search.setBackgroundResource(R.drawable.ddtube_key_accent_bg);
        search.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.ddtube_key_accent_text));
        bottom.addView(search);
        bottom.addView(spacer(2.3f));
        addView(bottom);
        applyMode();
    }

    private TextView pill(int labelRes, String kind) {
        TextView key = kindKey(labelRes, kind, 2);
        key.setText(key.getText().toString().toUpperCase(java.util.Locale.getDefault()));
        key.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_kb_small_text));
        key.setBackgroundResource(R.drawable.ddtube_key_pill_bg);
        return key;
    }

    private View spacer(float span) {
        View view = new View(getContext());
        view.setLayoutParams(new LayoutParams(0, LayoutParams.MATCH_PARENT, span));
        return view;
    }

    private CharSequence iconLabel(android.graphics.drawable.Drawable icon) {
        int size = getResources().getDimensionPixelSize(R.dimen.ddtube_kb_icon);
        icon.setBounds(0, 0, size, size);
        android.text.SpannableString text = new android.text.SpannableString(" ");
        text.setSpan(new android.text.style.ImageSpan(icon, android.text.style.DynamicDrawableSpan.ALIGN_BOTTOM),
                0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    private TextView kindKey(int labelRes, String kind, float span) {
        TextView key = newKey(getContext().getString(labelRes), span);
        key.setTag(R.id.ddtube_key_kind, kind);
        return key;
    }

    private LinearLayout newRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT,
                getResources().getDimensionPixelSize(R.dimen.ddtube_kb_key_height));
        lp.bottomMargin = getResources().getDimensionPixelSize(R.dimen.ddtube_kb_gap);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView newKey(String label, float span) {
        TextView key = new TextView(getContext());
        LayoutParams lp = new LayoutParams(0, LayoutParams.MATCH_PARENT, span);
        int gap = getResources().getDimensionPixelSize(R.dimen.ddtube_kb_gap);
        lp.setMarginEnd(gap);
        key.setLayoutParams(lp);
        key.setGravity(Gravity.CENTER);
        key.setText(label);
        key.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.ddtube_kb_text));
        key.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        key.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.ddtube_content_on_surface));
        key.setBackgroundResource(R.drawable.ddtube_key_bg);
        key.setFocusable(true);
        key.setClickable(true);
        key.setSingleLine(true);
        key.setOnClickListener(this::onKey);
        key.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                mLastFocused = v;
            }
        });
        return key;
    }

    private void onKey(View view) {
        Object kind = view.getTag(R.id.ddtube_key_kind);
        if (KEY_MODE.equals(kind)) {
            mSymbols = !mSymbols;
            applyMode();
            return;
        }
        if (mListener == null) {
            return;
        }
        if (KEY_SPACE.equals(kind)) {
            mListener.onText(" ");
        } else if (KEY_BACKSPACE.equals(kind)) {
            mListener.onBackspace();
        } else if (KEY_CLEAR.equals(kind)) {
            mListener.onClear();
        } else if (KEY_SEARCH.equals(kind)) {
            mListener.onSearch();
        } else {
            // Keys are labelled in capitals; search text is typed in lower case.
            mListener.onText(((TextView) view).getText().toString().toLowerCase(java.util.Locale.getDefault()));
        }
    }

    private void applyMode() {
        String[][] keys = mSymbols ? SYMBOLS : LETTERS;
        int i = 0;
        for (String[] row : keys) {
            for (String key : row) {
                mCharKeys.get(i++).setText(key);
            }
        }
        mModeKey.setText(mSymbols ? R.string.ddtube_kb_letters : R.string.ddtube_kb_symbols);
    }

    /** The remote's DEL key (some remotes have one) deletes a character too. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN && event.getAction() == KeyEvent.ACTION_DOWN
                && mBottomEdgeHandler != null) {
            View focused = findFocus();
            if (focused != null && focused.getParent() == getChildAt(getChildCount() - 1)
                    && mBottomEdgeHandler.onBottomEdge()) {
                return true;
            }
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT && event.getAction() == KeyEvent.ACTION_DOWN
                && mLeftEdgeHandler != null) {
            View focused = findFocus();
            if (focused != null && focused.getParent() instanceof LinearLayout
                    && ((LinearLayout) focused.getParent()).indexOfChild(focused) == 0
                    && mLeftEdgeHandler.onLeftEdge(indexOfChild((View) focused.getParent()))) {
                return true;
            }
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN && mListener != null) {
            mListener.onBackspace();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
