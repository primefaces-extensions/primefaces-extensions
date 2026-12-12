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
package org.primefaces.extensions.ml.faceauth;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

import org.primefaces.extensions.ml.BoundingBox;
import org.primefaces.extensions.ml.Embedding;

/**
 * Serializable facial identity template produced during enrollment.
 *
 * @since 17.0.0
 */
public final class FaceTemplate implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String subjectId;
    private final Embedding embedding;
    private final BoundingBox bounds;
    private final long createdAt;

    public FaceTemplate(final String subjectId, final Embedding embedding, final BoundingBox bounds, final long createdAt) {
        if (subjectId == null || subjectId.isBlank()) {
            throw new IllegalArgumentException("subjectId must not be blank");
        }
        if (embedding == null) {
            throw new IllegalArgumentException("embedding must not be null");
        }
        this.subjectId = subjectId;
        this.embedding = embedding;
        this.bounds = bounds;
        this.createdAt = createdAt;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public Embedding getEmbedding() {
        return embedding;
    }

    public String getModelId() {
        return embedding.getModelId();
    }

    public int getDimensions() {
        return embedding.getDimensions();
    }

    public BoundingBox getBounds() {
        return bounds;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FaceTemplate that)) {
            return false;
        }
        return createdAt == that.createdAt
                    && subjectId.equals(that.subjectId)
                    && embedding.equals(that.embedding)
                    && Objects.equals(bounds, that.bounds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subjectId, embedding, bounds, Long.valueOf(createdAt));
    }
}
