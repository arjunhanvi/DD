package com.liskovsoft.smartyoutubetv2.common.utils;

import android.graphics.Bitmap;
import android.graphics.Bitmap.Config;
import android.util.Base64;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * DDTube: QR codes are rendered on the device.
 *
 * <p>Upstream built QR codes by sending the payload to {@code api.qrserver.com} and
 * displaying the returned image. On the sign-in screen that payload is the Google
 * device-activation URL, which carries the pairing code -- so every sign-in disclosed
 * an in-flight authentication URL to a third party that has no part in the flow. The
 * same call also told that service which video the user was sharing. Nothing here
 * leaves the device.
 */
public class QrCodes {
    private static final String TAG = QrCodes.class.getSimpleName();
    /** Quiet zone in modules. Four is the minimum the QR specification requires. */
    private static final int QUIET_ZONE_MODULES = 4;
    private static final int DEFAULT_SIZE_PX = 480;

    private QrCodes() {
        // static only
    }

    /**
     * Encodes {@code data} as a square QR matrix sized to {@code sizePx}.
     *
     * <p>Deliberately pure -- no Android types and no logging, not even on the failure
     * path, so it runs and can be asserted on in a plain JVM unit test. Callers that
     * are already Android-bound do the logging.
     *
     * @return the matrix, or null when the payload cannot be encoded (null, empty, or
     *         longer than a version-40 symbol can hold).
     */
    public static BitMatrix encodeMatrix(String data, int sizePx) {
        if (data == null || data.length() == 0) {
            return null;
        }

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        // A QR code on a television is read by a phone camera several feet away, often
        // off-axis. M gives 15% recovery for a modest size increase.
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, QUIET_ZONE_MODULES);

        try {
            return new QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
        } catch (Exception e) {
            // WriterException, or IllegalArgumentException for payloads past the
            // version-40 limit. Either way there is no QR code to return.
            return null;
        }
    }

    /**
     * @return a black-on-white QR bitmap, or null if the payload cannot be encoded.
     */
    public static Bitmap encodeBitmap(String data, int sizePx) {
        BitMatrix matrix = encodeMatrix(data, sizePx);

        if (matrix == null) {
            Log.e(TAG, "Could not encode a QR code for a " + (data == null ? 0 : data.length()) + " char payload");
            return null;
        }

        int width = matrix.getWidth();
        int height = matrix.getHeight();
        int[] pixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            int offset = y * width;
            for (int x = 0; x < width; x++) {
                pixels[offset + x] = matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }

        try {
            Bitmap bitmap = Bitmap.createBitmap(width, height, Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "QR bitmap alloc failed: " + e);
            return null;
        }
    }

    /**
     * Builds a self-contained {@code data:} URL that renders the QR code for {@code data}
     * centred on a white page. Used where the QR has to be shown by the in-app browser
     * rather than an ImageView. Nothing is fetched.
     *
     * @return the data URL, or null if the payload cannot be encoded.
     */
    public static String toDataUrl(String data) {
        Bitmap bitmap = encodeBitmap(data, DEFAULT_SIZE_PX);

        if (bitmap == null) {
            return null;
        }

        ByteArrayOutputStream png = new ByteArrayOutputStream();

        try {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)) {
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "QR png encode failed: " + e);
            return null;
        } finally {
            bitmap.recycle();
        }

        String imgSrc = "data:image/png;base64," + Base64.encodeToString(png.toByteArray(), Base64.NO_WRAP);

        String html = "<!DOCTYPE html><html><head><meta name=\"viewport\" "
                + "content=\"width=device-width,initial-scale=1\"></head>"
                + "<body style=\"margin:0;height:100%;display:flex;align-items:center;"
                + "justify-content:center;background:#ffffff\">"
                + "<img alt=\"\" src=\"" + imgSrc + "\" style=\"width:60vmin;height:60vmin;"
                + "image-rendering:pixelated\"></body></html>";

        return "data:text/html;base64,"
                + Base64.encodeToString(html.getBytes(java.nio.charset.Charset.forName("UTF-8")), Base64.NO_WRAP);
    }
}
