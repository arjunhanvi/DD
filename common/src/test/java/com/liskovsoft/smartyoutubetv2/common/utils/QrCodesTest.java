package com.liskovsoft.smartyoutubetv2.common.utils;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Round-trips the locally generated QR codes back through a decoder.
 *
 * <p>This is the whole point of the test: a QR code that is merely "produced" is
 * worthless if a phone camera cannot read it back, and nobody has pointed a camera at
 * a television in this project. Decoding the matrix proves the payload survives
 * encoding exactly, which is what the sign-in flow depends on.
 *
 * <p>Runs on the JVM. {@link QrCodes#encodeMatrix} deliberately touches no Android
 * types so this needs no emulator and no Robolectric.
 */
public class QrCodesTest {
    private static final int SIZE_PX = 480;

    /** Minimal {@link LuminanceSource} over a {@link BitMatrix}: black module = 0. */
    private static final class MatrixLuminanceSource extends LuminanceSource {
        private final BitMatrix mMatrix;

        MatrixLuminanceSource(BitMatrix matrix) {
            super(matrix.getWidth(), matrix.getHeight());
            mMatrix = matrix;
        }

        @Override
        public byte[] getRow(int y, byte[] row) {
            int width = getWidth();

            if (row == null || row.length < width) {
                row = new byte[width];
            }

            for (int x = 0; x < width; x++) {
                row[x] = (byte) (mMatrix.get(x, y) ? 0x00 : (byte) 0xFF);
            }

            return row;
        }

        @Override
        public byte[] getMatrix() {
            int width = getWidth();
            int height = getHeight();
            byte[] matrix = new byte[width * height];

            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    matrix[offset + x] = (byte) (mMatrix.get(x, y) ? 0x00 : (byte) 0xFF);
                }
            }

            return matrix;
        }
    }

    private static String decode(BitMatrix matrix) throws Exception {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);

        Result result = new QRCodeReader().decode(
                new BinaryBitmap(new HybridBinarizer(new MatrixLuminanceSource(matrix))), hints);

        return result.getText();
    }

    @Test
    public void signInActivationUrlSurvivesRoundTrip() throws Exception {
        // The shape of the payload the sign-in screen renders.
        String payload = "https://www.youtube.com/activate?user_code=ABCD-EFGH";

        BitMatrix matrix = QrCodes.encodeMatrix(payload, SIZE_PX);

        assertNotNull("sign-in URL should encode", matrix);
        assertEquals(payload, decode(matrix));
    }

    @Test
    public void shareVideoUrlSurvivesRoundTrip() throws Exception {
        String payload = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=137";

        BitMatrix matrix = QrCodes.encodeMatrix(payload, SIZE_PX);

        assertNotNull(matrix);
        assertEquals(payload, decode(matrix));
    }

    @Test
    public void repositoryUrlSurvivesRoundTrip() throws Exception {
        String payload = "https://github.com/arjunhanvi/DD/releases";

        BitMatrix matrix = QrCodes.encodeMatrix(payload, SIZE_PX);

        assertNotNull(matrix);
        assertEquals(payload, decode(matrix));
    }

    @Test
    public void matrixIsSquareAndNotBlank() {
        BitMatrix matrix = QrCodes.encodeMatrix("https://github.com/arjunhanvi/DD", SIZE_PX);

        assertNotNull(matrix);
        assertEquals(matrix.getWidth(), matrix.getHeight());

        int set = 0;
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                if (matrix.get(x, y)) {
                    set++;
                }
            }
        }

        // A real QR code is roughly half dark. Catches an all-white or all-black matrix.
        assertTrue("suspiciously few dark modules: " + set, set > matrix.getWidth());
    }

    @Test
    public void nullAndEmptyPayloadsReturnNullInsteadOfThrowing() {
        assertNull(QrCodes.encodeMatrix(null, SIZE_PX));
        assertNull(QrCodes.encodeMatrix("", SIZE_PX));
    }

    @Test
    public void payloadTooLongReturnsNullInsteadOfThrowing() {
        StringBuilder huge = new StringBuilder();

        // Past the version-40 byte-mode capacity (2953 bytes).
        for (int i = 0; i < 4000; i++) {
            huge.append('x');
        }

        assertNull(QrCodes.encodeMatrix(huge.toString(), SIZE_PX));
    }
}
