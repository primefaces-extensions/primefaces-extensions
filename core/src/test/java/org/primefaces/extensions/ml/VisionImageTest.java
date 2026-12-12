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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class VisionImageTest {

    @Test
    void parsesValidJpegPngAndWebpDataUris() {
        final byte[] jpegBytes = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        final String jpegUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpegBytes);
        final VisionImage jpeg = VisionImage.parseDataUri(jpegUri, 1024, 320, 240, VisionImage.SOURCE_CAMERA);
        assertArrayEquals(jpegBytes, jpeg.getBytes());
        assertEquals(VisionImage.MIME_JPEG, jpeg.getContentType());
        assertEquals(320, jpeg.getWidth());
        assertEquals(240, jpeg.getHeight());
        assertEquals(jpegUri, jpeg.toDataUri());

        final byte[] pngBytes = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        final String pngUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes);
        final VisionImage png = VisionImage.parseDataUri(pngUri, 1024, 160, 160, VisionImage.SOURCE_UPLOAD);
        assertArrayEquals(pngBytes, png.getBytes());
        assertEquals(VisionImage.MIME_PNG, png.getContentType());
        assertEquals(VisionImage.SOURCE_UPLOAD, png.getSource());

        final byte[] webpBytes = new byte[] {'R', 'I', 'F', 'F', 0x10, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'};
        final String webpUri = "data:image/webp;base64," + Base64.getEncoder().encodeToString(webpBytes);
        final VisionImage webp = VisionImage.parseDataUri(webpUri, 1024, 160, 160, VisionImage.SOURCE_CAMERA);
        assertArrayEquals(webpBytes, webp.getBytes());
        assertEquals(VisionImage.MIME_WEBP, webp.getContentType());
    }

    @Test
    void rejectsUnsupportedMimeOversizedAndSpoofedPayloads() {
        final String svgUri = "data:image/svg+xml;base64," + Base64.getEncoder().encodeToString("<svg/>".getBytes());
        final MlException mimeEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(svgUri, 1024, 100, 100, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, mimeEx.getErrorCode());

        final String spoofedJpeg = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString("not-a-jpeg".getBytes());
        final MlException spoofEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(spoofedJpeg, 1024, 100, 100, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, spoofEx.getErrorCode());

        final byte[] bigJpeg = new byte[256];
        bigJpeg[0] = (byte) 0xFF;
        bigJpeg[1] = (byte) 0xD8;
        bigJpeg[2] = (byte) 0xFF;
        final String bigUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bigJpeg);
        final MlException sizeEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(bigUri, 64, 100, 100, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, sizeEx.getErrorCode());
    }

    @Test
    void embeddingSimilarityAndCompatibility() {
        final Embedding a = new Embedding(new float[] {1.0f, 0.0f}, "model-v1");
        final Embedding b = new Embedding(new float[] {1.0f, 0.0f}, "model-v1");
        final Embedding c = new Embedding(new float[] {0.0f, 1.0f}, "model-v1");
        final Embedding otherModel = new Embedding(new float[] {1.0f, 0.0f}, "model-v2");

        assertTrue(a.isCompatibleWith(b));
        assertFalse(a.isCompatibleWith(otherModel));
        assertEquals(1.0d, a.cosineSimilarity(b), 0.0001d);
        assertEquals(0.0d, a.cosineSimilarity(c), 0.0001d);
        assertEquals(Math.sqrt(2.0d), a.l2Distance(c), 0.0001d);

        final MlException ex = assertThrows(MlException.class, () -> a.cosineSimilarity(otherModel));
        assertEquals(MlException.ErrorCode.INCOMPATIBLE_MODEL, ex.getErrorCode());
    }
}
