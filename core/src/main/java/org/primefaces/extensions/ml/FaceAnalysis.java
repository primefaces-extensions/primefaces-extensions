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
import java.util.Collections;
import java.util.List;

/**
 * Combined result of quality evaluation, face detection, and primary face embedding extraction.
 *
 * @since 17.0.0
 */
public final class FaceAnalysis implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ImageQuality quality;
    private final List<Detection> faces;
    private final Detection primaryFace;
    private final Embedding embedding;

    public FaceAnalysis(final ImageQuality quality, final List<Detection> faces,
                final Detection primaryFace, final Embedding embedding) {
        this.quality = quality;
        this.faces = faces != null ? Collections.unmodifiableList(faces) : Collections.emptyList();
        this.primaryFace = primaryFace;
        this.embedding = embedding;
    }

    public ImageQuality getQuality() {
        return quality;
    }

    public List<Detection> getFaces() {
        return faces;
    }

    public Detection getPrimaryFace() {
        return primaryFace;
    }

    public Embedding getEmbedding() {
        return embedding;
    }

    public boolean hasFace() {
        return primaryFace != null && embedding != null;
    }
}
