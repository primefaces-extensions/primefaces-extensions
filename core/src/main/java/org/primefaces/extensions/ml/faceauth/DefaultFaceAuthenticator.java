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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.primefaces.extensions.ml.BoundingBox;
import org.primefaces.extensions.ml.Embedding;
import org.primefaces.extensions.ml.FaceAnalysis;
import org.primefaces.extensions.ml.MlException;
import org.primefaces.extensions.ml.VisionEngine;
import org.primefaces.extensions.ml.VisionEngines;

/**
 * Default {@link FaceAuthenticator} delegating image analysis to a {@link VisionEngine}.
 *
 * @since 17.0.0
 */
public class DefaultFaceAuthenticator implements FaceAuthenticator {

    private final VisionEngine engine;

    public DefaultFaceAuthenticator() {
        this(VisionEngines.createDefault());
    }

    public DefaultFaceAuthenticator(final VisionEngine engine) {
        if (engine == null) {
            throw new IllegalArgumentException("VisionEngine must not be null");
        }
        this.engine = engine;
    }

    public VisionEngine getEngine() {
        return engine;
    }

    @Override
    public String getProviderName() {
        return engine.getName();
    }

    @Override
    public double getRecommendedThreshold() {
        return engine.getRecommendedFaceThreshold();
    }

    @Override
    public FaceTemplate enroll(final String subjectId, final byte[] imageBytes) {
        if (subjectId == null || subjectId.isBlank()) {
            throw new IllegalArgumentException("subjectId must not be blank");
        }
        final FaceAnalysis analysis = engine.analyzeFace(imageBytes);
        if (!analysis.hasFace()) {
            throw new MlException(MlException.ErrorCode.NO_DETECTION, "No face detected in image");
        }
        return new FaceTemplate(subjectId.trim(), analysis.getEmbedding(),
                    analysis.getPrimaryFace().getBounds(), System.currentTimeMillis());
    }

    @Override
    public FaceAuthResult verify(final byte[] imageBytes, final FaceTemplate enrolledTemplate, final double threshold) {
        if (enrolledTemplate == null) {
            throw new IllegalArgumentException("enrolledTemplate must not be null");
        }
        final double clampedThreshold = clampThreshold(threshold);
        final FaceAnalysis analysis = engine.analyzeFace(imageBytes);
        if (!analysis.hasFace()) {
            return FaceAuthResult.noFace(clampedThreshold, analysis.getQuality(), engine.getName());
        }

        final Embedding probe = analysis.getEmbedding();
        final BoundingBox bounds = analysis.getPrimaryFace().getBounds();
        if (!probe.isCompatibleWith(enrolledTemplate.getEmbedding())) {
            return FaceAuthResult.rejected(enrolledTemplate.getSubjectId(), 0.0d, clampedThreshold,
                        bounds, analysis.getQuality(), engine.getName(),
                        "Incompatible template model: " + enrolledTemplate.getModelId());
        }

        final double score = probe.cosineSimilarity(enrolledTemplate.getEmbedding());
        if (score >= clampedThreshold) {
            return FaceAuthResult.matched(enrolledTemplate.getSubjectId(), score, clampedThreshold,
                        bounds, analysis.getQuality(), engine.getName());
        }
        return FaceAuthResult.rejected(enrolledTemplate.getSubjectId(), score, clampedThreshold,
                    bounds, analysis.getQuality(), engine.getName(), "Similarity score below threshold");
    }

    @Override
    public FaceAuthResult identify(final byte[] imageBytes, final Collection<FaceTemplate> enrolledTemplates, final double threshold) {
        final double clampedThreshold = clampThreshold(threshold);
        if (enrolledTemplates == null || enrolledTemplates.isEmpty()) {
            return FaceAuthResult.rejected(null, 0.0d, clampedThreshold, null, null,
                        engine.getName(), "No enrolled templates");
        }

        final FaceAnalysis analysis = engine.analyzeFace(imageBytes);
        if (!analysis.hasFace()) {
            return FaceAuthResult.noFace(clampedThreshold, analysis.getQuality(), engine.getName());
        }

        final Embedding probe = analysis.getEmbedding();
        final BoundingBox bounds = analysis.getPrimaryFace().getBounds();
        final List<FaceTemplate> candidates = enrolledTemplates instanceof List<FaceTemplate> list
                    ? list
                    : new ArrayList<>(enrolledTemplates);

        FaceTemplate bestTemplate = null;
        double bestScore = -1.0d;
        for (int i = 0; i < candidates.size(); i++) {
            final FaceTemplate candidate = candidates.get(i);
            if (candidate == null || !probe.isCompatibleWith(candidate.getEmbedding())) {
                continue;
            }
            final double score = probe.cosineSimilarity(candidate.getEmbedding());
            if (score > bestScore) {
                bestScore = score;
                bestTemplate = candidate;
            }
        }

        if (bestTemplate == null) {
            return FaceAuthResult.rejected(null, 0.0d, clampedThreshold, bounds, analysis.getQuality(),
                        engine.getName(), "No compatible templates available");
        }
        if (bestScore >= clampedThreshold) {
            return FaceAuthResult.matched(bestTemplate.getSubjectId(), bestScore, clampedThreshold,
                        bounds, analysis.getQuality(), engine.getName());
        }
        return FaceAuthResult.rejected(bestTemplate.getSubjectId(), bestScore, clampedThreshold,
                    bounds, analysis.getQuality(), engine.getName(), "No matching face above threshold");
    }

    private static double clampThreshold(final double threshold) {
        if (Double.isNaN(threshold) || Double.isInfinite(threshold)) {
            throw new IllegalArgumentException("Threshold must be a finite number");
        }
        return Math.max(0.0d, Math.min(1.0d, threshold));
    }
}
