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

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Pure Java {@link VisionEngine} requiring no native libraries or external model files. Provides a lightweight heuristic baseline suitable for demos and
 * development; production biometric workloads should configure OpenCV ONNX models or a dedicated
 * {@link org.primefaces.extensions.ml.faceauth.FaceAuthenticator}.
 *
 * @since 17.0.0
 */
public class DefaultVisionEngine implements VisionEngine {

    public static final String ENGINE_NAME = "Java (LBPH)";
    public static final String FACE_MODEL_ID = "java-lbph";

    private static final int LOCAL_TILES = 4;

    private final VisionEngineConfig config;

    public DefaultVisionEngine() {
        this(VisionEngineConfig.defaults());
    }

    public DefaultVisionEngine(final VisionEngineConfig config) {
        this.config = config != null ? config : VisionEngineConfig.defaults();
    }

    @Override
    public String getName() {
        return ENGINE_NAME;
    }

    @Override
    public String getFaceModelId() {
        return FACE_MODEL_ID;
    }

    @Override
    public double getRecommendedFaceThreshold() {
        return VisionMath.DEFAULT_LBPH_THRESHOLD;
    }

    @Override
    public ImageQuality assessQuality(final byte[] imageBytes) {
        final BufferedImage image = decodeImage(imageBytes);
        final int width = image.getWidth();
        final int height = image.getHeight();
        final int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
        return VisionMath.assessGrayQuality(toGray(argb), width, height, config.getMinSharpness());
    }

    @Override
    public List<Detection> detectFaces(final byte[] imageBytes) {
        final BufferedImage image = decodeImage(imageBytes);
        final int width = image.getWidth();
        final int height = image.getHeight();
        final int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
        return VisionMath.locateHeuristicFace(argb, width, height, config.getMinFaceSize());
    }

    @Override
    public FaceAnalysis analyzeFace(final byte[] imageBytes) {
        final BufferedImage image = decodeImage(imageBytes);
        final int width = image.getWidth();
        final int height = image.getHeight();
        final int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
        final ImageQuality quality = VisionMath.assessGrayQuality(toGray(argb), width, height, config.getMinSharpness());

        final List<Detection> faces = VisionMath.locateHeuristicFace(argb, width, height, config.getMinFaceSize());
        if (faces.isEmpty()) {
            return new FaceAnalysis(quality, faces, null, null);
        }

        final Detection primary = faces.get(0);
        final byte[] patch = resizeRegionToGrayPatch(argb, width, primary.getBounds());
        normalizeLocalContrast(patch);
        final byte[] smoothed = gaussianSmooth3x3(patch);
        final Embedding embedding = new Embedding(VisionMath.extractDescriptor(smoothed), FACE_MODEL_ID);
        return new FaceAnalysis(quality, faces, primary, embedding);
    }

    private BufferedImage decodeImage(final byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Image data must not be empty");
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(imageBytes))) {
            if (iis == null) {
                throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Unable to read image stream");
            }
            final Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                if (VisionImage.isWebp(imageBytes)) {
                    throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                                "WebP decoding requires OpenCV or a WebP ImageIO plugin");
                }
                throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Unable to decode image");
            }
            final ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                VisionImage.checkDimensionBounds(reader.getWidth(0), reader.getHeight(0),
                            config.getMaxImageDimension(), config.getMaxImagePixels());
                final BufferedImage image = reader.read(0);
                if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                    throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Unable to decode image");
                }
                return image;
            }
            finally {
                reader.dispose();
            }
        }
        catch (final MlException e) {
            throw e;
        }
        catch (final IOException | RuntimeException e) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Failed to read image", e);
        }
    }

    private static byte[] toGray(final int[] argb) {
        final byte[] gray = new byte[argb.length];
        for (int i = 0; i < argb.length; i++) {
            final int rgb = argb[i];
            final int r = (rgb >> 16) & 0xFF;
            final int g = (rgb >> 8) & 0xFF;
            final int b = rgb & 0xFF;
            gray[i] = (byte) ((77 * r + 150 * g + 29 * b) >> 8);
        }
        return gray;
    }

    private static byte[] resizeRegionToGrayPatch(final int[] argb, final int imgWidth, final BoundingBox box) {
        final int size = VisionMath.PATCH_SIZE;
        final byte[] out = new byte[size * size];
        final int rx = box.getX();
        final int ry = box.getY();
        final int rw = box.getWidth();
        final int rh = box.getHeight();

        final float scaleX = rw > 1 ? (float) (rw - 1) / (size - 1) : 0.0f;
        final float scaleY = rh > 1 ? (float) (rh - 1) / (size - 1) : 0.0f;

        for (int y = 0; y < size; y++) {
            final float sy = ry + y * scaleY;
            final int y0 = (int) sy;
            final int y1 = Math.min(ry + rh - 1, y0 + 1);
            final float fy = sy - y0;
            final int row0 = y0 * imgWidth;
            final int row1 = y1 * imgWidth;

            for (int x = 0; x < size; x++) {
                final float sx = rx + x * scaleX;
                final int x0 = (int) sx;
                final int x1 = Math.min(rx + rw - 1, x0 + 1);
                final float fx = sx - x0;

                final float l00 = luminance(argb[row0 + x0]);
                final float l10 = luminance(argb[row0 + x1]);
                final float l01 = luminance(argb[row1 + x0]);
                final float l11 = luminance(argb[row1 + x1]);

                final float top = l00 + (l10 - l00) * fx;
                final float bottom = l01 + (l11 - l01) * fx;
                final int value = Math.max(0, Math.min(255, Math.round(top + (bottom - top) * fy)));
                out[y * size + x] = (byte) value;
            }
        }
        return out;
    }

    private static float luminance(final int rgb) {
        final int r = (rgb >> 16) & 0xFF;
        final int g = (rgb >> 8) & 0xFF;
        final int b = rgb & 0xFF;
        return 0.299f * r + 0.587f * g + 0.114f * b;
    }

    private static void normalizeLocalContrast(final byte[] patch) {
        final int size = VisionMath.PATCH_SIZE;
        final int tileSize = size / LOCAL_TILES;
        final int[][] luts = new int[LOCAL_TILES * LOCAL_TILES][256];
        final int clipLimit = (tileSize * tileSize * 3) / 256 + 2;

        for (int ty = 0; ty < LOCAL_TILES; ty++) {
            for (int tx = 0; tx < LOCAL_TILES; tx++) {
                final int[] hist = new int[256];
                for (int y = ty * tileSize; y < (ty + 1) * tileSize; y++) {
                    final int row = y * size;
                    for (int x = tx * tileSize; x < (tx + 1) * tileSize; x++) {
                        hist[patch[row + x] & 0xFF]++;
                    }
                }
                int excess = 0;
                for (int i = 0; i < 256; i++) {
                    if (hist[i] > clipLimit) {
                        excess += hist[i] - clipLimit;
                        hist[i] = clipLimit;
                    }
                }
                final int redist = excess / 256;
                final int total = tileSize * tileSize;
                final int[] lut = luts[ty * LOCAL_TILES + tx];
                int cdf = 0;
                for (int i = 0; i < 256; i++) {
                    cdf += hist[i] + redist;
                    lut[i] = Math.min(255, (cdf * 255) / total);
                }
            }
        }

        for (int y = 0; y < size; y++) {
            final float fy = ((float) y + 0.5f) / tileSize - 0.5f;
            final int ty0 = Math.max(0, Math.min(LOCAL_TILES - 1, (int) Math.floor(fy)));
            final int ty1 = Math.min(LOCAL_TILES - 1, ty0 + 1);
            final float wy = Math.max(0.0f, Math.min(1.0f, fy - ty0));
            final int row = y * size;

            for (int x = 0; x < size; x++) {
                final float fx = ((float) x + 0.5f) / tileSize - 0.5f;
                final int tx0 = Math.max(0, Math.min(LOCAL_TILES - 1, (int) Math.floor(fx)));
                final int tx1 = Math.min(LOCAL_TILES - 1, tx0 + 1);
                final float wx = Math.max(0.0f, Math.min(1.0f, fx - tx0));

                final int v = patch[row + x] & 0xFF;
                final float c00 = luts[ty0 * LOCAL_TILES + tx0][v];
                final float c10 = luts[ty0 * LOCAL_TILES + tx1][v];
                final float c01 = luts[ty1 * LOCAL_TILES + tx0][v];
                final float c11 = luts[ty1 * LOCAL_TILES + tx1][v];
                final float top = c00 + (c10 - c00) * wx;
                final float bottom = c01 + (c11 - c01) * wx;
                patch[row + x] = (byte) Math.max(0, Math.min(255, Math.round(top + (bottom - top) * wy)));
            }
        }
    }

    private static byte[] gaussianSmooth3x3(final byte[] src) {
        final int size = VisionMath.PATCH_SIZE;
        final byte[] dst = new byte[src.length];
        for (int y = 0; y < size; y++) {
            final int ym = Math.max(0, y - 1) * size;
            final int yc = y * size;
            final int yp = Math.min(size - 1, y + 1) * size;
            for (int x = 0; x < size; x++) {
                final int xm = Math.max(0, x - 1);
                final int xp = Math.min(size - 1, x + 1);
                final int sum = (src[ym + xm] & 0xFF) + 2 * (src[ym + x] & 0xFF) + (src[ym + xp] & 0xFF)
                            + 2 * (src[yc + xm] & 0xFF) + 4 * (src[yc + x] & 0xFF) + 2 * (src[yc + xp] & 0xFF)
                            + (src[yp + xm] & 0xFF) + 2 * (src[yp + x] & 0xFF) + (src[yp + xp] & 0xFF);
                dst[yc + x] = (byte) (sum >> 4);
            }
        }
        return dst;
    }
}
