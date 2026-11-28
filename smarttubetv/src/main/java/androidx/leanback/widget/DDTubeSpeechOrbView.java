package androidx.leanback.widget;

import android.content.Context;
import android.util.AttributeSet;

/**
 * DDTube: the search screen's microphone.
 *
 * <p>While idle it uses the same flat focus inversion as every other round control
 * ({@link DDTubeOrbStyle}). While listening it keeps leanback's recording visuals -
 * the coloured orb that grows with the sound level - because that is the only sign
 * the user gets that the microphone is open.
 */
public class DDTubeSpeechOrbView extends SpeechOrbView {
    // No initialiser: the superclass constructor calls showNotListening() before
    // this class's field initialisers would run.
    private boolean mListeningUi;

    public DDTubeSpeechOrbView(Context context) {
        this(context, null);
    }

    public DDTubeSpeechOrbView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DDTubeSpeechOrbView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    @Override
    public void showListening() {
        mListeningUi = true;
        super.showListening();
    }

    @Override
    public void showNotListening() {
        mListeningUi = false;
        super.showNotListening();
    }

    @Override
    void animateOnFocus(boolean hasFocus) {
        if (mListeningUi) {
            super.animateOnFocus(hasFocus);
        } else {
            DDTubeOrbStyle.apply(this, hasFocus);
        }
    }

    @Override
    void setSearchOrbZ(float fraction) {
        DDTubeOrbStyle.flatten(this);
    }
}
