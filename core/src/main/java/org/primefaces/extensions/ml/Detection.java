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
import java.util.Objects;

/**
 * Labeled region detected within an image.
 *
 * @since 17.0.0
 */
public final class Detection implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String LABEL_FACE = "face";

    private final String label;
    private final BoundingBox bounds;
    private final double confidence;

    public Detection(final String label, final BoundingBox bounds, final double confidence) {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Detection label must not be blank");
        }
        if (bounds == null) {
            throw new IllegalArgumentException("Detection bounds must not be null");
        }
        this.label = label;
        this.bounds = bounds;
        this.confidence = Math.max(0.0d, Math.min(1.0d, confidence));
    }

    public String getLabel() {
        return label;
    }

    public BoundingBox getBounds() {
        return bounds;
    }

    public double getConfidence() {
        return confidence;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Detection that)) {
            return false;
        }
        return Double.compare(confidence, that.confidence) == 0
                    && label.equals(that.label)
                    && bounds.equals(that.bounds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, bounds, Double.valueOf(confidence));
    }

    @Override
    public String toString() {
        return "Detection[label=" + label + ", bounds=" + bounds + ", confidence=" + confidence + "]";
    }
}
