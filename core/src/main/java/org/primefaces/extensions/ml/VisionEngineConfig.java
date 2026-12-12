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

import java.io.Serial;
import java.io.Serializable;
import java.nio.file.Path;

/**
 * Configuration options for {@link VisionEngine} implementations.
 *
 * @since 17.0.0
 */
public final class VisionEngineConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String detectorModelPath;
    private final String recognizerModelPath;
    private final String cascadeModelPath;
    private final float detectionScoreThreshold;
    private final float detectionNmsThreshold;
    private final int minFaceSize;
    private final double minSharpness;
    private final int maxImageDimension;
    private final long maxImagePixels;

    private VisionEngineConfig(final Builder builder) {
        this.detectorModelPath = builder.detectorModelPath;
        this.recognizerModelPath = builder.recognizerModelPath;
        this.cascadeModelPath = builder.cascadeModelPath;
        this.detectionScoreThreshold = builder.detectionScoreThreshold;
        this.detectionNmsThreshold = builder.detectionNmsThreshold;
        this.minFaceSize = builder.minFaceSize;
        this.minSharpness = builder.minSharpness;
        this.maxImageDimension = builder.maxImageDimension;
        this.maxImagePixels = builder.maxImagePixels;
    }

    public static VisionEngineConfig defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getDetectorModelPath() {
        return detectorModelPath;
    }

    public String getRecognizerModelPath() {
        return recognizerModelPath;
    }

    public String getCascadeModelPath() {
        return cascadeModelPath;
    }

    public float getDetectionScoreThreshold() {
        return detectionScoreThreshold;
    }

    public float getDetectionNmsThreshold() {
        return detectionNmsThreshold;
    }

    public int getMinFaceSize() {
        return minFaceSize;
    }

    public double getMinSharpness() {
        return minSharpness;
    }

    public int getMaxImageDimension() {
        return maxImageDimension;
    }

    public long getMaxImagePixels() {
        return maxImagePixels;
    }

    public boolean hasExternalModels() {
        return detectorModelPath != null || recognizerModelPath != null || cascadeModelPath != null;
    }

    public static final class Builder {

        private String detectorModelPath;
        private String recognizerModelPath;
        private String cascadeModelPath;
        private float detectionScoreThreshold = 0.85f;
        private float detectionNmsThreshold = 0.3f;
        private int minFaceSize = 48;
        private double minSharpness = 12.0d;
        private int maxImageDimension = VisionImage.DEFAULT_MAX_DIMENSION;
        private long maxImagePixels = VisionImage.DEFAULT_MAX_PIXELS;

        public Builder detectorModelPath(final Path path) {
            this.detectorModelPath = path != null ? path.toAbsolutePath().toString() : null;
            return this;
        }

        public Builder detectorModelPath(final String path) {
            this.detectorModelPath = path != null && !path.isBlank() ? path : null;
            return this;
        }

        public Builder recognizerModelPath(final Path path) {
            this.recognizerModelPath = path != null ? path.toAbsolutePath().toString() : null;
            return this;
        }

        public Builder recognizerModelPath(final String path) {
            this.recognizerModelPath = path != null && !path.isBlank() ? path : null;
            return this;
        }

        public Builder cascadeModelPath(final Path path) {
            this.cascadeModelPath = path != null ? path.toAbsolutePath().toString() : null;
            return this;
        }

        public Builder cascadeModelPath(final String path) {
            this.cascadeModelPath = path != null && !path.isBlank() ? path : null;
            return this;
        }

        public Builder detectionScoreThreshold(final float threshold) {
            if (threshold <= 0.0f || threshold > 1.0f) {
                throw new IllegalArgumentException("detectionScoreThreshold must be in (0, 1]");
            }
            this.detectionScoreThreshold = threshold;
            return this;
        }

        public Builder detectionNmsThreshold(final float threshold) {
            if (threshold <= 0.0f || threshold > 1.0f) {
                throw new IllegalArgumentException("detectionNmsThreshold must be in (0, 1]");
            }
            this.detectionNmsThreshold = threshold;
            return this;
        }

        public Builder minFaceSize(final int minFaceSize) {
            if (minFaceSize < 16) {
                throw new IllegalArgumentException("minFaceSize must be at least 16");
            }
            this.minFaceSize = minFaceSize;
            return this;
        }

        public Builder minSharpness(final double minSharpness) {
            if (minSharpness < 0.0d || Double.isNaN(minSharpness) || Double.isInfinite(minSharpness)) {
                throw new IllegalArgumentException("minSharpness must be non-negative");
            }
            this.minSharpness = minSharpness;
            return this;
        }

        public Builder maxImageDimension(final int maxImageDimension) {
            if (maxImageDimension < 64) {
                throw new IllegalArgumentException("maxImageDimension must be at least 64");
            }
            this.maxImageDimension = maxImageDimension;
            return this;
        }

        public Builder maxImagePixels(final long maxImagePixels) {
            if (maxImagePixels < 4096L) {
                throw new IllegalArgumentException("maxImagePixels must be at least 4096");
            }
            this.maxImagePixels = maxImagePixels;
            return this;
        }

        public VisionEngineConfig build() {
            return new VisionEngineConfig(this);
        }
    }
}
