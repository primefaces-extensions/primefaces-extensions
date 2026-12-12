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

import org.primefaces.extensions.ml.BoundingBox;
import org.primefaces.extensions.ml.ImageQuality;

/**
 * Outcome of a facial verification or identification operation.
 *
 * @since 17.0.0
 */
public final class FaceAuthResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final boolean matched;
    private final boolean faceDetected;
    private final double score;
    private final double threshold;
    private final String subjectId;
    private final BoundingBox bounds;
    private final ImageQuality quality;
    private final String provider;
    private final String message;

    public FaceAuthResult(final boolean matched, final boolean faceDetected, final double score, final double threshold,
                final String subjectId, final BoundingBox bounds, final ImageQuality quality,
                final String provider, final String message) {
        this.matched = matched;
        this.faceDetected = faceDetected;
        this.score = score;
        this.threshold = threshold;
        this.subjectId = subjectId;
        this.bounds = bounds;
        this.quality = quality;
        this.provider = provider;
        this.message = message;
    }

    public static FaceAuthResult matched(final String subjectId, final double score, final double threshold,
                final BoundingBox bounds, final ImageQuality quality, final String provider) {
        return new FaceAuthResult(true, true, score, threshold, subjectId, bounds, quality, provider, "Face matched");
    }

    public static FaceAuthResult rejected(final String subjectId, final double score, final double threshold,
                final BoundingBox bounds, final ImageQuality quality, final String provider, final String message) {
        return new FaceAuthResult(false, true, score, threshold, subjectId, bounds, quality, provider, message);
    }

    public static FaceAuthResult noFace(final double threshold, final ImageQuality quality, final String provider) {
        return new FaceAuthResult(false, false, 0.0d, threshold, null, null, quality, provider, "No face detected");
    }

    public boolean isMatched() {
        return matched;
    }

    public boolean isFaceDetected() {
        return faceDetected;
    }

    public double getScore() {
        return score;
    }

    public int getScorePercent() {
        return (int) Math.round(Math.max(0.0d, Math.min(1.0d, score)) * 100.0d);
    }

    public double getThreshold() {
        return threshold;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public BoundingBox getBounds() {
        return bounds;
    }

    public ImageQuality getQuality() {
        return quality;
    }

    public String getProvider() {
        return provider;
    }

    public String getMessage() {
        return message;
    }
}
