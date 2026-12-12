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

import java.lang.reflect.InvocationTargetException;

/**
 * Factory for selecting and creating built-in {@link VisionEngine} instances. {@link #createDefault()} and {@link #create(VisionEngineConfig)} use the optional
 * OpenCV engine when native libraries are available, falling back to {@link DefaultVisionEngine}. {@link #createOpenCv()} and
 * {@link #createOpenCv(VisionEngineConfig)} require OpenCV and fail closed if native libraries are unavailable.
 *
 * @since 17.0.0
 */
public final class VisionEngines {

    private static final String OPENCV_ENGINE_CLASS = "org.primefaces.extensions.ml.OpenCvVisionEngine";

    private VisionEngines() {
    }

    public static VisionEngine createDefault() {
        return create(VisionEngineConfig.defaults());
    }

    public static VisionEngine createOpenCv() {
        return createOpenCv(VisionEngineConfig.defaults());
    }

    public static VisionEngine createOpenCv(final VisionEngineConfig config) {
        final VisionEngineConfig effective = config != null ? config : VisionEngineConfig.defaults();
        if (!OpenCvRuntime.isAvailable()) {
            throw new MlException(MlException.ErrorCode.ENGINE_UNAVAILABLE,
                        "OpenCV native libraries are not available on the classpath");
        }
        return createOpenCvEngine(effective);
    }

    public static VisionEngine create(final VisionEngineConfig config) {
        final VisionEngineConfig effective = config != null ? config : VisionEngineConfig.defaults();
        if (OpenCvRuntime.isAvailable()) {
            return createOpenCvEngine(effective);
        }
        if (effective.hasExternalModels()) {
            throw new MlException(MlException.ErrorCode.ENGINE_UNAVAILABLE,
                        "OpenCV model paths were configured, but OpenCV native libraries are not available");
        }
        return new DefaultVisionEngine(effective);
    }

    public static boolean isOpenCvAvailable() {
        return OpenCvRuntime.isAvailable();
    }

    public static String getOpenCvVersion() {
        return OpenCvRuntime.getVersion();
    }

    private static VisionEngine createOpenCvEngine(final VisionEngineConfig config) {
        try {
            final Class<?> clazz = Class.forName(OPENCV_ENGINE_CLASS);
            return (VisionEngine) clazz.getConstructor(VisionEngineConfig.class).newInstance(config);
        }
        catch (final InvocationTargetException e) {
            final Throwable target = e.getTargetException();
            if (target instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new MlException(MlException.ErrorCode.ENGINE_UNAVAILABLE,
                        "Failed to instantiate OpenCV VisionEngine", target);
        }
        catch (final ReflectiveOperationException e) {
            throw new MlException(MlException.ErrorCode.ENGINE_UNAVAILABLE,
                        "Failed to load OpenCV VisionEngine", e);
        }
    }
}
