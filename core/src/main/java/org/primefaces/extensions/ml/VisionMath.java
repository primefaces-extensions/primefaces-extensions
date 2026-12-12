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

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class VisionMath {

    static final int PATCH_SIZE = 96;
    static final int GRID_SIZE = 6;
    static final int CELL_SIZE = PATCH_SIZE / GRID_SIZE;
    static final int LBP_BINS = 59;
    static final int HOG_BINS = 8;
    static final int MACRO_SIZE = 16;
    static final double DEFAULT_LBPH_THRESHOLD = 0.65d;

    private static final int[] UNIFORM_LBP_LUT = buildUniformLbpLut();
    private static final float[] CELL_WEIGHTS = {
                0.5f, 0.8f, 1.0f, 1.0f, 0.8f, 0.5f,
                0.7f, 1.4f, 1.5f, 1.5f, 1.4f, 0.7f,
                0.7f, 1.3f, 1.6f, 1.6f, 1.3f, 0.7f,
                0.6f, 1.2f, 1.5f, 1.5f, 1.2f, 0.6f,
                0.5f, 1.0f, 1.3f, 1.3f, 1.0f, 0.5f,
                0.4f, 0.7f, 0.9f, 0.9f, 0.7f, 0.4f
    };

    private static final double MIN_STD_DEV = 6.0d;
    private static final double MIN_MEAN_GRADIENT = 2.0d;
    private static final int SKIN_GRID = 16;

    private VisionMath() {
    }

    static float[] extractDescriptor(final byte[] grayPatch) {
        if (grayPatch == null || grayPatch.length != PATCH_SIZE * PATCH_SIZE) {
            throw new IllegalArgumentException("Expected " + PATCH_SIZE + "x" + PATCH_SIZE + " grayscale patch");
        }

        final int cellFeatures = LBP_BINS + HOG_BINS;
        final int macroFeatures = MACRO_SIZE * MACRO_SIZE;
        final float[] descriptor = new float[GRID_SIZE * GRID_SIZE * cellFeatures + macroFeatures];

        final float[] lbpHist = new float[LBP_BINS];
        final float[] hogHist = new float[HOG_BINS];

        int offset = 0;
        for (int gy = 0; gy < GRID_SIZE; gy++) {
            final int yStart = gy * CELL_SIZE;
            final int yEnd = yStart + CELL_SIZE;
            for (int gx = 0; gx < GRID_SIZE; gx++) {
                final int xStart = gx * CELL_SIZE;
                final int xEnd = xStart + CELL_SIZE;
                final float weight = CELL_WEIGHTS[gy * GRID_SIZE + gx];

                Arrays.fill(lbpHist, 0.0f);
                Arrays.fill(hogHist, 0.0f);

                for (int y = yStart; y < yEnd; y++) {
                    if (y == 0 || y == PATCH_SIZE - 1) {
                        continue;
                    }
                    final int row = y * PATCH_SIZE;
                    final int prevRow = row - PATCH_SIZE;
                    final int nextRow = row + PATCH_SIZE;
                    for (int x = xStart; x < xEnd; x++) {
                        if (x == 0 || x == PATCH_SIZE - 1) {
                            continue;
                        }
                        final int c = grayPatch[row + x] & 0xFF;
                        int code = 0;
                        if ((grayPatch[prevRow + x - 1] & 0xFF) >= c) {
                            code |= 128;
                        }
                        if ((grayPatch[prevRow + x] & 0xFF) >= c) {
                            code |= 64;
                        }
                        if ((grayPatch[prevRow + x + 1] & 0xFF) >= c) {
                            code |= 32;
                        }
                        if ((grayPatch[row + x + 1] & 0xFF) >= c) {
                            code |= 16;
                        }
                        if ((grayPatch[nextRow + x + 1] & 0xFF) >= c) {
                            code |= 8;
                        }
                        if ((grayPatch[nextRow + x] & 0xFF) >= c) {
                            code |= 4;
                        }
                        if ((grayPatch[nextRow + x - 1] & 0xFF) >= c) {
                            code |= 2;
                        }
                        if ((grayPatch[row + x - 1] & 0xFF) >= c) {
                            code |= 1;
                        }
                        lbpHist[UNIFORM_LBP_LUT[code]] += 1.0f;

                        final int dx = (grayPatch[row + x + 1] & 0xFF) - (grayPatch[row + x - 1] & 0xFF);
                        final int dy = (grayPatch[nextRow + x] & 0xFF) - (grayPatch[prevRow + x] & 0xFF);
                        final float mag = (float) Math.hypot(dx, dy);
                        if (mag > 0.0f) {
                            double angle = Math.atan2(dy, dx);
                            if (angle < 0.0d) {
                                angle += Math.PI;
                            }
                            int bin = (int) (angle * HOG_BINS / Math.PI);
                            if (bin >= HOG_BINS) {
                                bin = HOG_BINS - 1;
                            }
                            hogHist[bin] += mag;
                        }
                    }
                }

                normalizeHellingerCentered(lbpHist, weight);
                System.arraycopy(lbpHist, 0, descriptor, offset, LBP_BINS);
                offset += LBP_BINS;

                normalizeHellingerCentered(hogHist, weight * 0.85f);
                System.arraycopy(hogHist, 0, descriptor, offset, HOG_BINS);
                offset += HOG_BINS;
            }
        }

        final float[] macro = new float[macroFeatures];
        final int step = PATCH_SIZE / MACRO_SIZE;
        double macroMean = 0.0d;
        for (int my = 0; my < MACRO_SIZE; my++) {
            for (int mx = 0; mx < MACRO_SIZE; mx++) {
                int sum = 0;
                for (int dy = 0; dy < step; dy++) {
                    final int row = (my * step + dy) * PATCH_SIZE + mx * step;
                    for (int dx = 0; dx < step; dx++) {
                        sum += grayPatch[row + dx] & 0xFF;
                    }
                }
                final float avg = (float) sum / (step * step);
                macro[my * MACRO_SIZE + mx] = avg;
                macroMean += avg;
            }
        }
        macroMean /= macroFeatures;
        double macroNormSq = 0.0d;
        for (int i = 0; i < macroFeatures; i++) {
            final float centered = (float) (macro[i] - macroMean);
            macro[i] = centered;
            macroNormSq += centered * centered;
        }
        final float macroScale = macroNormSq > 1e-8d ? (float) (3.2d / Math.sqrt(macroNormSq)) : 0.0f;
        for (int i = 0; i < macroFeatures; i++) {
            descriptor[offset + i] = macro[i] * macroScale;
        }

        l2Normalize(descriptor);
        return descriptor;
    }

    static double cosineSimilarity(final float[] a, final float[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            return 0.0d;
        }
        double dot = 0.0d;
        double normA = 0.0d;
        double normB = 0.0d;
        for (int i = 0; i < a.length; i++) {
            final double va = a[i];
            final double vb = b[i];
            dot += va * vb;
            normA += va * va;
            normB += vb * vb;
        }
        if (normA <= 1e-12d || normB <= 1e-12d) {
            return 0.0d;
        }
        final double cosine = dot / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(0.0d, Math.min(1.0d, cosine));
    }

    static void l2Normalize(final float[] vector) {
        double sumSq = 0.0d;
        for (int i = 0; i < vector.length; i++) {
            sumSq += vector[i] * vector[i];
        }
        if (sumSq <= 1e-12d) {
            return;
        }
        final float invNorm = (float) (1.0d / Math.sqrt(sumSq));
        for (int i = 0; i < vector.length; i++) {
            vector[i] *= invNorm;
        }
    }

    static ImageQuality assessGrayQuality(final byte[] gray, final int width, final int height, final double minSharpness) {
        final int total = width * height;
        double sum = 0.0d;
        double sumSq = 0.0d;
        for (int i = 0; i < total; i++) {
            final double v = gray[i] & 0xFF;
            sum += v;
            sumSq += v * v;
        }
        final double brightness = sum / total;
        final double contrast = Math.sqrt(Math.max(0.0d, (sumSq / total) - (brightness * brightness)));

        double lapSum = 0.0d;
        double lapSumSq = 0.0d;
        int lapCount = 0;
        for (int y = 1; y < height - 1; y++) {
            final int row = y * width;
            for (int x = 1; x < width - 1; x++) {
                final double lap = (gray[row - width + x] & 0xFF)
                            + (gray[row + width + x] & 0xFF)
                            + (gray[row + x - 1] & 0xFF)
                            + (gray[row + x + 1] & 0xFF)
                            - 4.0d * (gray[row + x] & 0xFF);
                lapSum += lap;
                lapSumSq += lap * lap;
                lapCount++;
            }
        }
        final double lapMean = lapCount > 0 ? lapSum / lapCount : 0.0d;
        final double sharpness = lapCount > 0 ? Math.max(0.0d, (lapSumSq / lapCount) - (lapMean * lapMean)) : 0.0d;

        return buildQuality(sharpness, brightness, contrast, minSharpness);
    }

    static ImageQuality buildQuality(final double sharpness, final double brightness, final double contrast,
                final double minSharpness) {
        if (brightness < 25.0d) {
            return new ImageQuality(sharpness, brightness, contrast, false, ImageQuality.STATUS_TOO_DARK);
        }
        if (brightness > 240.0d) {
            return new ImageQuality(sharpness, brightness, contrast, false, ImageQuality.STATUS_TOO_BRIGHT);
        }
        if (contrast < MIN_STD_DEV) {
            return new ImageQuality(sharpness, brightness, contrast, false, ImageQuality.STATUS_LOW_CONTRAST);
        }
        if (sharpness < minSharpness) {
            return new ImageQuality(sharpness, brightness, contrast, false, ImageQuality.STATUS_BLURRY);
        }
        return new ImageQuality(sharpness, brightness, contrast, true, ImageQuality.STATUS_OK);
    }

    static boolean hasSufficientDetail(final byte[] gray, final int width, final int height) {
        if (gray == null || width < 16 || height < 16 || gray.length < width * height) {
            return false;
        }
        final int total = width * height;
        double sum = 0.0d;
        double sumSq = 0.0d;
        for (int i = 0; i < total; i++) {
            final double v = gray[i] & 0xFF;
            sum += v;
            sumSq += v * v;
        }
        final double mean = sum / total;
        final double variance = Math.max(0.0d, (sumSq / total) - (mean * mean));
        if (Math.sqrt(variance) < MIN_STD_DEV) {
            return false;
        }

        double gradSum = 0.0d;
        int gradCount = 0;
        for (int y = 1; y < height - 1; y += 2) {
            final int row = y * width;
            for (int x = 1; x < width - 1; x += 2) {
                final int dx = Math.abs((gray[row + x + 1] & 0xFF) - (gray[row + x - 1] & 0xFF));
                final int dy = Math.abs((gray[row + width + x] & 0xFF) - (gray[row - width + x] & 0xFF));
                gradSum += dx + dy;
                gradCount++;
            }
        }
        return gradCount > 0 && (gradSum / (2.0d * gradCount)) >= MIN_MEAN_GRADIENT;
    }

    static List<Detection> locateHeuristicFace(final int[] argb, final int width, final int height, final int minFaceSize) {
        if (width < minFaceSize || height < minFaceSize) {
            return Collections.emptyList();
        }

        final byte[] gray = new byte[width * height];
        final float[] skinDensity = new float[SKIN_GRID * SKIN_GRID];
        final int[] cellCounts = new int[SKIN_GRID * SKIN_GRID];
        int totalSkin = 0;
        int colorPixels = 0;

        for (int y = 0; y < height; y++) {
            final int gy = Math.min(SKIN_GRID - 1, (y * SKIN_GRID) / height);
            final int row = y * width;
            for (int x = 0; x < width; x++) {
                final int rgb = argb[row + x];
                final int r = (rgb >> 16) & 0xFF;
                final int g = (rgb >> 8) & 0xFF;
                final int b = rgb & 0xFF;

                final int lum = (77 * r + 150 * g + 29 * b) >> 8;
                gray[row + x] = (byte) lum;

                final int maxC = Math.max(r, Math.max(g, b));
                final int minC = Math.min(r, Math.min(g, b));
                if (maxC - minC > 12) {
                    colorPixels++;
                }

                final int gx = Math.min(SKIN_GRID - 1, (x * SKIN_GRID) / width);
                final int cellIdx = gy * SKIN_GRID + gx;
                cellCounts[cellIdx]++;

                final double cb = 128.0d - 0.168736d * r - 0.331264d * g + 0.5d * b;
                final double cr = 128.0d + 0.5d * r - 0.418688d * g - 0.081312d * b;
                if (lum >= 35 && lum <= 245 && cb >= 77.0d && cb <= 127.0d && cr >= 133.0d && cr <= 173.0d) {
                    skinDensity[cellIdx] += 1.0f;
                    totalSkin++;
                }
            }
        }

        if (!hasSufficientDetail(gray, width, height)) {
            return Collections.emptyList();
        }

        final double totalPixels = (double) width * height;
        if (colorPixels > totalPixels * 0.05d) {
            if (totalSkin <= totalPixels * 0.03d) {
                return Collections.emptyList();
            }
            final Detection skinDetection = findSkinCluster(skinDensity, cellCounts, width, height, minFaceSize);
            if (skinDetection != null && hasFaceStructure(gray, width, skinDetection.getBounds(), 0.35d, false)) {
                return Collections.singletonList(skinDetection);
            }
            return Collections.emptyList();
        }

        final int boxSize = Math.min(width, height) * 72 / 100;
        if (boxSize < minFaceSize) {
            return Collections.emptyList();
        }
        final int cx = (width - boxSize) / 2;
        final int cy = Math.max(0, (height - boxSize) * 45 / 100);
        final BoundingBox centered = new BoundingBox(cx, cy, Math.min(boxSize, width - cx), Math.min(boxSize, height - cy));
        if (!hasFaceStructure(gray, width, centered, 0.55d, true)) {
            return Collections.emptyList();
        }
        return Collections.singletonList(new Detection(Detection.LABEL_FACE, centered, 0.70d));
    }

    private static Detection findSkinCluster(final float[] skinDensity, final int[] cellCounts,
                final int width, final int height, final int minFaceSize) {
        final boolean[] active = new boolean[SKIN_GRID * SKIN_GRID];
        for (int i = 0; i < active.length; i++) {
            active[i] = cellCounts[i] > 0 && (skinDensity[i] / cellCounts[i]) >= 0.30f;
        }

        final boolean[] visited = new boolean[SKIN_GRID * SKIN_GRID];
        int bestCells = 0;
        int bestMinX = 0;
        int bestMaxX = 0;
        int bestMinY = 0;
        int bestMaxY = 0;

        final ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int idx = 0; idx < active.length; idx++) {
            if (!active[idx] || visited[idx]) {
                continue;
            }
            visited[idx] = true;
            queue.add(Integer.valueOf(idx));
            int count = 0;
            int minX = SKIN_GRID;
            int maxX = 0;
            int minY = SKIN_GRID;
            int maxY = 0;

            while (!queue.isEmpty()) {
                final int cur = queue.poll().intValue();
                final int cy = cur / SKIN_GRID;
                final int cx = cur % SKIN_GRID;
                count++;
                minX = Math.min(minX, cx);
                maxX = Math.max(maxX, cx);
                minY = Math.min(minY, cy);
                maxY = Math.max(maxY, cy);

                final int[] neighbors = {
                            cy > 0 ? cur - SKIN_GRID : -1,
                            cy < SKIN_GRID - 1 ? cur + SKIN_GRID : -1,
                            cx > 0 ? cur - 1 : -1,
                            cx < SKIN_GRID - 1 ? cur + 1 : -1
                };
                for (int n = 0; n < neighbors.length; n++) {
                    final int next = neighbors[n];
                    if (next >= 0 && active[next] && !visited[next]) {
                        visited[next] = true;
                        queue.add(Integer.valueOf(next));
                    }
                }
            }

            if (count > bestCells) {
                bestCells = count;
                bestMinX = minX;
                bestMaxX = maxX;
                bestMinY = minY;
                bestMaxY = maxY;
            }
        }

        if (bestCells < 4 || bestCells > (SKIN_GRID * SKIN_GRID * 85) / 100) {
            return null;
        }

        int rx = (bestMinX * width) / SKIN_GRID;
        int ry = (bestMinY * height) / SKIN_GRID;
        int rw = ((bestMaxX - bestMinX + 1) * width) / SKIN_GRID;
        int rh = ((bestMaxY - bestMinY + 1) * height) / SKIN_GRID;

        final int padX = rw / 10;
        final int padY = rh / 10;
        rx = Math.max(0, rx - padX);
        ry = Math.max(0, ry - padY);
        rw = Math.min(width - rx, rw + padX * 2);
        rh = Math.min(height - ry, rh + padY * 2);

        if (rw < minFaceSize || rh < minFaceSize) {
            return null;
        }
        final double aspect = (double) rw / rh;
        if (aspect < 0.55d || aspect > 1.65d) {
            return null;
        }

        final double fillRatio = Math.min(1.0d, (double) bestCells / ((bestMaxX - bestMinX + 1) * (bestMaxY - bestMinY + 1)));
        return new Detection(Detection.LABEL_FACE, new BoundingBox(rx, ry, rw, rh), 0.70d + 0.25d * fillRatio);
    }

    private static boolean hasFaceStructure(final byte[] fullGray, final int fullWidth, final BoundingBox box,
                final double minSymmetry, final boolean requirePortraitContrast) {
        final int w = box.getWidth();
        final int h = box.getHeight();
        final byte[] crop = new byte[w * h];
        for (int y = 0; y < h; y++) {
            System.arraycopy(fullGray, (box.getY() + y) * fullWidth + box.getX(), crop, y * w, w);
        }
        if (!hasSufficientDetail(crop, w, h)) {
            return false;
        }

        final int grid = 16;
        final double[] cells = new double[grid * grid];
        for (int gy = 0; gy < grid; gy++) {
            final int y0 = (gy * h) / grid;
            final int y1 = Math.max(y0 + 1, ((gy + 1) * h) / grid);
            for (int gx = 0; gx < grid; gx++) {
                final int x0 = (gx * w) / grid;
                final int x1 = Math.max(x0 + 1, ((gx + 1) * w) / grid);
                double sum = 0.0d;
                int count = 0;
                for (int y = y0; y < y1; y++) {
                    final int row = y * w;
                    for (int x = x0; x < x1; x++) {
                        sum += crop[row + x] & 0xFF;
                        count++;
                    }
                }
                cells[gy * grid + gx] = count > 0 ? sum / count : 0.0d;
            }
        }

        final int half = grid / 2;
        final int pairs = grid * half;
        double meanL = 0.0d;
        double meanR = 0.0d;
        for (int y = 0; y < grid; y++) {
            for (int x = 0; x < half; x++) {
                meanL += cells[y * grid + x];
                meanR += cells[y * grid + (grid - 1 - x)];
            }
        }
        meanL /= pairs;
        meanR /= pairs;

        double cov = 0.0d;
        double varL = 0.0d;
        double varR = 0.0d;
        for (int y = 0; y < grid; y++) {
            for (int x = 0; x < half; x++) {
                final double dl = cells[y * grid + x] - meanL;
                final double dr = cells[y * grid + (grid - 1 - x)] - meanR;
                cov += dl * dr;
                varL += dl * dl;
                varR += dr * dr;
            }
        }
        if (varL <= 1e-6d || varR <= 1e-6d) {
            return false;
        }
        final double symmetry = cov / Math.sqrt(varL * varR);
        if (symmetry < minSymmetry) {
            return false;
        }

        double eyeSum = 0.0d;
        double eyeSumSq = 0.0d;
        int eyeCount = 0;
        for (int y = 3; y <= 8; y++) {
            for (int x = 2; x <= 13; x++) {
                final double v = cells[y * grid + x];
                eyeSum += v;
                eyeSumSq += v * v;
                eyeCount++;
            }
        }
        final double eyeMean = eyeSum / eyeCount;
        final double eyeStd = Math.sqrt(Math.max(0.0d, (eyeSumSq / eyeCount) - (eyeMean * eyeMean)));
        if (eyeStd < 6.0d) {
            return false;
        }

        if (requirePortraitContrast) {
            double centerSum = 0.0d;
            int centerCount = 0;
            for (int y = 4; y <= 11; y++) {
                for (int x = 4; x <= 11; x++) {
                    centerSum += cells[y * grid + x];
                    centerCount++;
                }
            }
            final double cornerMean = (cells[0] + cells[1] + cells[grid - 2] + cells[grid - 1]
                        + cells[grid] + cells[2 * grid - 1]
                        + cells[(grid - 1) * grid] + cells[grid * grid - 1]) / 8.0d;
            if (Math.abs((centerSum / centerCount) - cornerMean) < 15.0d) {
                return false;
            }
        }
        return true;
    }

    private static void normalizeHellingerCentered(final float[] hist, final float weight) {
        float l1 = 0.0f;
        for (int i = 0; i < hist.length; i++) {
            l1 += hist[i];
        }
        if (l1 <= 1e-6f) {
            return;
        }

        double mean = 0.0d;
        for (int i = 0; i < hist.length; i++) {
            final float root = (float) Math.sqrt(hist[i] / l1);
            hist[i] = root;
            mean += root;
        }
        mean /= hist.length;

        double normSq = 0.0d;
        for (int i = 0; i < hist.length; i++) {
            final float centered = (float) (hist[i] - mean);
            hist[i] = centered;
            normSq += centered * centered;
        }
        if (normSq <= 1e-10d) {
            Arrays.fill(hist, 0.0f);
            return;
        }
        final float scale = (float) (weight / Math.sqrt(normSq));
        for (int i = 0; i < hist.length; i++) {
            hist[i] *= scale;
        }
    }

    private static int[] buildUniformLbpLut() {
        final int[] lut = new int[256];
        int nextBin = 0;
        for (int pattern = 0; pattern < 256; pattern++) {
            int transitions = 0;
            for (int bit = 0; bit < 8; bit++) {
                final int current = (pattern >> bit) & 1;
                final int next = (pattern >> ((bit + 1) & 7)) & 1;
                if (current != next) {
                    transitions++;
                }
            }
            if (transitions <= 2) {
                lut[pattern] = nextBin++;
            }
            else {
                lut[pattern] = 58;
            }
        }
        return lut;
    }
}
