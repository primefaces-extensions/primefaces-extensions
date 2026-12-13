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
import java.util.Arrays;
import java.util.Objects;

/**
 * Dense numeric feature vector tagged with the model identifier that produced it.
 *
 * @since 17.0.0
 */
public final class Embedding implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final float[] values;
    private final String modelId;

    public Embedding(final float[] values, final String modelId) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("Embedding values must not be empty");
        }
        if (modelId == null || modelId.isBlank()) {
            throw new IllegalArgumentException("Embedding modelId must not be blank");
        }
        this.values = Arrays.copyOf(values, values.length);
        this.modelId = modelId;
    }

    public float[] getValues() {
        return Arrays.copyOf(values, values.length);
    }

    public int getDimensions() {
        return values.length;
    }

    public String getModelId() {
        return modelId;
    }

    public boolean isCompatibleWith(final Embedding other) {
        return other != null && modelId.equals(other.modelId) && values.length == other.values.length;
    }

    public double cosineSimilarity(final Embedding other) {
        if (!isCompatibleWith(other)) {
            throw new MlException(MlException.ErrorCode.INCOMPATIBLE_MODEL,
                        "Cannot compare embeddings from incompatible models or dimensions");
        }
        double dot = 0.0d;
        double normA = 0.0d;
        double normB = 0.0d;
        for (int i = 0; i < values.length; i++) {
            final double a = values[i];
            final double b = other.values[i];
            dot += a * b;
            normA += a * a;
            normB += b * b;
        }
        if (normA <= 0.0d || normB <= 0.0d) {
            return 0.0d;
        }
        final double sim = dot / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(-1.0d, Math.min(1.0d, sim));
    }

    public double l2Distance(final Embedding other) {
        if (!isCompatibleWith(other)) {
            throw new MlException(MlException.ErrorCode.INCOMPATIBLE_MODEL,
                        "Cannot compare embeddings from incompatible models or dimensions");
        }
        double sumSq = 0.0d;
        for (int i = 0; i < values.length; i++) {
            final double diff = values[i] - other.values[i];
            sumSq += diff * diff;
        }
        return Math.sqrt(sumSq);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Embedding that)) {
            return false;
        }
        return modelId.equals(that.modelId) && Arrays.equals(values, that.values);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(modelId);
        result = 31 * result + Arrays.hashCode(values);
        return result;
    }
}
