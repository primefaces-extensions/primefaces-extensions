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

import java.util.Collection;

/**
 * High-level service provider interface for facial enrollment, 1:1 verification, and 1:N identification. Implement directly to integrate external biometric
 * services, or use {@link DefaultFaceAuthenticator} backed by a {@link org.primefaces.extensions.ml.VisionEngine}.
 *
 * @since 17.0.0
 */
public interface FaceAuthenticator {

    String getProviderName();

    double getRecommendedThreshold();

    FaceTemplate enroll(String subjectId, byte[] imageBytes);

    FaceAuthResult verify(byte[] imageBytes, FaceTemplate enrolledTemplate, double threshold);

    default FaceAuthResult verify(final byte[] imageBytes, final FaceTemplate enrolledTemplate) {
        return verify(imageBytes, enrolledTemplate, getRecommendedThreshold());
    }

    FaceAuthResult identify(byte[] imageBytes, Collection<FaceTemplate> enrolledTemplates, double threshold);

    default FaceAuthResult identify(final byte[] imageBytes, final Collection<FaceTemplate> enrolledTemplates) {
        return identify(imageBytes, enrolledTemplates, getRecommendedThreshold());
    }
}
