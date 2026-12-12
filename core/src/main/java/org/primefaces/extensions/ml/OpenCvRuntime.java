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

import java.util.logging.Level;
import java.util.logging.Logger;

import org.primefaces.util.LangUtils;

/**
 * Isolated runtime loader for the optional Bytedeco OpenCV dependency.
 *
 * @since 17.0.0
 */
public final class OpenCvRuntime {

    private static final Logger LOGGER = Logger.getLogger(OpenCvRuntime.class.getName());

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile String version;

    private OpenCvRuntime() {
    }

    public static boolean isClassAvailable() {
        return LangUtils.tryToLoadClassForName("org.bytedeco.opencv.global.opencv_core") != null
                    && LangUtils.tryToLoadClassForName("org.bytedeco.javacpp.Loader") != null;
    }

    public static boolean isAvailable() {
        if (!initialized) {
            initialize();
        }
        return available;
    }

    public static String getVersion() {
        if (!initialized) {
            initialize();
        }
        return version;
    }

    private static synchronized void initialize() {
        if (initialized) {
            return;
        }
        try {
            if (!isClassAvailable()) {
                available = false;
                version = null;
                return;
            }
            available = NativeBridge.loadNative();
            version = available ? NativeBridge.getVersion() : null;
        }
        catch (final Throwable t) {
            LOGGER.log(Level.FINE, "Optional OpenCV native libraries could not be loaded", t);
            available = false;
            version = null;
        }
        finally {
            initialized = true;
        }
    }

    private static final class NativeBridge {

        private static boolean loadNative() {
            org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.global.opencv_core.class);
            org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.global.opencv_imgproc.class);
            org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.global.opencv_imgcodecs.class);
            try (org.bytedeco.javacpp.PointerScope scope = new org.bytedeco.javacpp.PointerScope()) {
                final org.bytedeco.opencv.opencv_core.Mat probe = new org.bytedeco.opencv.opencv_core.Mat(1, 1,
                            org.bytedeco.opencv.global.opencv_core.CV_8UC1);
                return !probe.empty();
            }
        }

        private static String getVersion() {
            return org.bytedeco.opencv.global.opencv_core.CV_VERSION;
        }
    }
}
