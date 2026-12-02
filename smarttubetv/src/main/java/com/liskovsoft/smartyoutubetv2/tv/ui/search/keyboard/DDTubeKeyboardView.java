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
            {"a", "b", "c", "d", "e", "f", "g"},
            {"h", "i", "j", "k", "l", "m", "n"},
            {"o", "p", "q", "r", "s", "t", "u"},
            {"v", "w", "x", "y", "z", "-", "'"},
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

    private void build() {
        for (int row = 0; row < LETTERS.length; row++) {
            LinearLayout line = newRow();
            for (int col = 0; col < LETTERS[row].length; col++) {
                TextView key = newKey(LETTERS[row][col], 1);
                key.setTag(R.id.ddtube_key_kind, null);
                mCharKeys.add(key);
                line.addView(key);
            }
            addView(line);
        }

        LinearLayout bottom = newRow();
        mModeKey = newKey(getContext().getString(R.string.ddtube_kb_symbols), 1);
        mModeKey.setTag(R.id.ddtube_key_kind, KEY_MODE);
        bottom.addView(mModeKey);
        bottom.addView(kindKey(R.string.ddtube_kb_space, KEY_SPACE, 2));
        bottom.addView(kindKey(R.string.ddtube_kb_backspace, KEY_BACKSPACE, 1));
        bottom.addView(kindKey(R.string.ddtube_kb_clear, KEY_CLEAR, 1));
        TextView search = kindKey(R.string.ddtube_kb_search, KEY_SEARCH, 2);
        search.setBackgroundResource(R.drawable.ddtube_key_accent_bg);
        search.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.ddtube_key_accent_text));
        bottom.addView(search);
        addView(bottom);
        applyMode();
    }

    private TextView kindKey(int labelRes, String kind, int span) {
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

    private TextView newKey(String label, int span) {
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
            mListener.onText(((TextView) view).getText().toString());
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
