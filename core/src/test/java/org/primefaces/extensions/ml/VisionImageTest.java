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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class VisionImageTest {

    @Test
    void parsesValidJpegPngAndWebpDataUris() throws IOException {
        final byte[] jpegBytes = encodeSolidImage("jpg", 32, 24);
        final String jpegUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpegBytes);
        final VisionImage jpeg = VisionImage.parseDataUri(jpegUri, 65536, 999, 999, VisionImage.SOURCE_CAMERA);
        assertArrayEquals(jpegBytes, jpeg.getBytes());
        assertEquals(VisionImage.MIME_JPEG, jpeg.getContentType());
        assertEquals(32, jpeg.getWidth());
        assertEquals(24, jpeg.getHeight());
        assertEquals(jpegUri, jpeg.toDataUri());

        final byte[] pngBytes = encodeSolidImage("png", 40, 30);
        final String pngUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes);
        final VisionImage png = VisionImage.parseDataUri(pngUri, 65536, 0, 0, VisionImage.SOURCE_UPLOAD);
        assertArrayEquals(pngBytes, png.getBytes());
        assertEquals(VisionImage.MIME_PNG, png.getContentType());
        assertEquals(40, png.getWidth());
        assertEquals(30, png.getHeight());
        assertEquals(VisionImage.SOURCE_UPLOAD, png.getSource());

        final byte[] webpBytes = buildVp8xHeader(320, 240);
        final String webpUri = "data:image/webp;base64," + Base64.getEncoder().encodeToString(webpBytes);
        final VisionImage webp = VisionImage.parseDataUri(webpUri, 65536, 0, 0, VisionImage.SOURCE_CAMERA);
        assertArrayEquals(webpBytes, webp.getBytes());
        assertEquals(VisionImage.MIME_WEBP, webp.getContentType());
        assertEquals(320, webp.getWidth());
        assertEquals(240, webp.getHeight());
    }

    @Test
    void rejectsUnsupportedMimeOversizedAndSpoofedPayloads() throws IOException {
        final String svgUri = "data:image/svg+xml;base64," + Base64.getEncoder().encodeToString("<svg/>".getBytes());
        final MlException mimeEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(svgUri, 1024, 100, 100, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, mimeEx.getErrorCode());

        final String spoofedJpeg = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString("not-a-jpeg".getBytes());
        final MlException spoofEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(spoofedJpeg, 1024, 100, 100, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, spoofEx.getErrorCode());

        final byte[] pngBytes = encodeSolidImage("png", 64, 64);
        final String bigUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes);
        final MlException sizeEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(bigUri, 32, 64, 64, VisionImage.SOURCE_CAMERA));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, sizeEx.getErrorCode());
    }

    @Test
    void rejectsExcessiveImageDimensionsBeforeDecoding() throws IOException {
        final byte[] bombPng = encodeSolidImage("png", 256, 256);
        final String bombUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(bombPng);
        final MlException dimEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(bombUri, 65536, 128, 16384L, 256, 256, VisionImage.SOURCE_UPLOAD));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, dimEx.getErrorCode());

        final byte[] hugeWebp = buildVp8xHeader(8000, 8000);
        final String hugeWebpUri = "data:image/webp;base64," + Base64.getEncoder().encodeToString(hugeWebp);
        final MlException webpDimEx = assertThrows(MlException.class,
                    () -> VisionImage.parseDataUri(hugeWebpUri, 65536, 8000, 8000, VisionImage.SOURCE_UPLOAD));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, webpDimEx.getErrorCode());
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

    private static byte[] encodeSolidImage(final String format, final int width, final int height) throws IOException {
        final BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    private static byte[] buildVp8xHeader(final int width, final int height) {
        final byte[] data = new byte[30];
        data[0] = 'R';
        data[1] = 'I';
        data[2] = 'F';
        data[3] = 'F';
        data[8] = 'W';
        data[9] = 'E';
        data[10] = 'B';
        data[11] = 'P';
        data[12] = 'V';
        data[13] = 'P';
        data[14] = '8';
        data[15] = 'X';
        final int wMinus1 = width - 1;
        final int hMinus1 = height - 1;
        data[24] = (byte) (wMinus1 & 0xFF);
        data[25] = (byte) ((wMinus1 >> 8) & 0xFF);
        data[26] = (byte) ((wMinus1 >> 16) & 0xFF);
        data[27] = (byte) (hMinus1 & 0xFF);
        data[28] = (byte) ((hMinus1 >> 8) & 0xFF);
        data[29] = (byte) ((hMinus1 >> 16) & 0xFF);
        return data;
    }
}
