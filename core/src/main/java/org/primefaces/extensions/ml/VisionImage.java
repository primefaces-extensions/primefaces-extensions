/*
 * Copyright (c) 2011-2026 PrimeFaces Extensions
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package org.primefaces.extensions.ml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Validated image payload captured from a camera stream, file upload, or binary source.
 *
 * @since 17.0.0
 */
public final class VisionImage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String MIME_JPEG = "image/jpeg";
    public static final String MIME_PNG = "image/png";
    public static final String MIME_WEBP = "image/webp";
    public static final String SOURCE_CAMERA = "camera";
    public static final String SOURCE_UPLOAD = "upload";
    public static final int DEFAULT_MAX_DIMENSION = 4096;
    public static final long DEFAULT_MAX_PIXELS = 16_777_216L;

    private final byte[] bytes;
    private final String contentType;
    private final int width;
    private final int height;
    private final String source;

    public VisionImage(final byte[] bytes, final String contentType, final int width, final int height, final String source) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Image bytes must not be empty");
        }
        this.bytes = Arrays.copyOf(bytes, bytes.length);
        this.contentType = contentType != null ? contentType : MIME_JPEG;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.source = source != null ? source : SOURCE_CAMERA;
    }

    public static VisionImage parseDataUri(final String dataUri, final int maxBytes, final int width,
                final int height, final String source) {
        return parseDataUri(dataUri, maxBytes, DEFAULT_MAX_DIMENSION, DEFAULT_MAX_PIXELS, width, height, source);
    }

    public static VisionImage parseDataUri(final String dataUri, final int maxBytes, final int maxDimension,
                final long maxPixels, final int width, final int height, final String source) {
        if (dataUri == null || !dataUri.startsWith("data:")) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Invalid image data URI");
        }

        final int commaIdx = dataUri.indexOf(',');
        if (commaIdx <= 5) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Malformed image data URI");
        }

        final String header = dataUri.substring(5, commaIdx).toLowerCase(Locale.ROOT);
        if (!header.endsWith(";base64")) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Image data URI must be base64-encoded");
        }

        final String mime = header.substring(0, header.length() - 7);
        if (!isAllowedMime(mime)) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Unsupported image type: " + mime);
        }

        final String base64 = dataUri.substring(commaIdx + 1);
        final int effectiveMax = maxBytes > 0 ? maxBytes : 1048576;
        final long maxBase64Length = ((long) effectiveMax * 4L) / 3L + 16L;
        if (base64.isEmpty() || base64.length() > maxBase64Length) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                        "Image payload exceeds maximum size of " + effectiveMax + " bytes");
        }

        final byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64);
        }
        catch (final IllegalArgumentException e) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Invalid base64 image payload", e);
        }

        if (decoded.length == 0 || decoded.length > effectiveMax) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                        "Decoded image exceeds maximum size of " + effectiveMax + " bytes");
        }

        if (!matchesMagicBytes(mime, decoded)) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                        "Image content does not match declared MIME type: " + mime);
        }

        final int[] dims = readAndValidateDimensions(decoded, maxDimension, maxPixels);
        final int resolvedWidth = dims != null ? dims[0] : width;
        final int resolvedHeight = dims != null ? dims[1] : height;
        return new VisionImage(decoded, mime, resolvedWidth, resolvedHeight, source);
    }

    public static int[] readAndValidateDimensions(final byte[] data, final int maxDimension, final long maxPixels) {
        if (data == null || data.length == 0) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Image data must not be empty");
        }

        final int[] dims = isWebp(data) ? readWebpDimensions(data) : readImageIoDimensions(data);
        if (dims == null) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Unable to read image dimensions");
        }
        checkDimensionBounds(dims[0], dims[1], maxDimension, maxPixels);
        return dims;
    }

    public static void checkDimensionBounds(final int width, final int height, final int maxDimension, final long maxPixels) {
        if (width <= 0 || height <= 0) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Image dimensions must be positive");
        }
        if (width > maxDimension || height > maxDimension) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                        "Image dimensions " + width + "x" + height + " exceed maximum allowed dimension " + maxDimension);
        }
        final long pixels = (long) width * (long) height;
        if (pixels > maxPixels) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                        "Image pixel count " + pixels + " exceeds maximum allowed " + maxPixels);
        }
    }

    public static boolean isAllowedMime(final String mime) {
        return MIME_JPEG.equals(mime) || MIME_PNG.equals(mime) || MIME_WEBP.equals(mime);
    }

    public static boolean isWebp(final byte[] data) {
        return data != null && data.length >= 12
                    && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                    && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P';
    }

    private static boolean matchesMagicBytes(final String mime, final byte[] data) {
        if (MIME_JPEG.equals(mime)) {
            return data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF;
        }
        if (MIME_PNG.equals(mime)) {
            return data.length >= 8
                        && (data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47
                        && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A;
        }
        if (MIME_WEBP.equals(mime)) {
            return isWebp(data);
        }
        return false;
    }

    private static int[] readImageIoDimensions(final byte[] data) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            if (iis == null) {
                return null;
            }
            final Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                return null;
            }
            final ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                return new int[] {reader.getWidth(0), reader.getHeight(0)};
            }
            finally {
                reader.dispose();
            }
        }
        catch (final IOException | RuntimeException e) {
            return null;
        }
    }

    private static int[] readWebpDimensions(final byte[] data) {
        if (data.length < 30) {
            return null;
        }
        if (data[12] == 'V' && data[13] == 'P' && data[14] == '8') {
            if (data[15] == ' ') {
                if ((data[23] & 0xFF) != 0x9D || (data[24] & 0xFF) != 0x01 || (data[25] & 0xFF) != 0x2A) {
                    return null;
                }
                final int w = ((data[26] & 0xFF) | ((data[27] & 0xFF) << 8)) & 0x3FFF;
                final int h = ((data[28] & 0xFF) | ((data[29] & 0xFF) << 8)) & 0x3FFF;
                return new int[] {w, h};
            }
            if (data[15] == 'L' && data[20] == 0x2F) {
                final int b0 = data[21] & 0xFF;
                final int b1 = data[22] & 0xFF;
                final int b2 = data[23] & 0xFF;
                final int b3 = data[24] & 0xFF;
                final int w = 1 + (b0 | ((b1 & 0x3F) << 8));
                final int h = 1 + (((b1 & 0xC0) >> 6) | (b2 << 2) | ((b3 & 0x0F) << 10));
                return new int[] {w, h};
            }
            if (data[15] == 'X') {
                final int w = 1 + ((data[24] & 0xFF) | ((data[25] & 0xFF) << 8) | ((data[26] & 0xFF) << 16));
                final int h = 1 + ((data[27] & 0xFF) | ((data[28] & 0xFF) << 8) | ((data[29] & 0xFF) << 16));
                return new int[] {w, h};
            }
        }
        return null;
    }

    public byte[] getBytes() {
        return Arrays.copyOf(bytes, bytes.length);
    }

    public int getSize() {
        return bytes.length;
    }

    public String getContentType() {
        return contentType;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public String getSource() {
        return source;
    }

    public String toDataUri() {
        return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }
}
