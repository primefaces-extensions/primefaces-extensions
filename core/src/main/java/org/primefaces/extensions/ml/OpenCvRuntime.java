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

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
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
    private static final String DEFAULT_HAAR_CASCADE = "haarcascade_frontalface_default.xml";

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile String version;
    private static volatile String bundledCascadePath;

    private OpenCvRuntime() {
    }

    public static boolean isClassAvailable() {
        return LangUtils.tryToLoadClassForName("org.opencv.core.Core") != null
                    && LangUtils.tryToLoadClassForName("org.bytedeco.opencv.opencv_java") != null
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

    public static String resolveBundledHaarCascade() {
        if (!isAvailable()) {
            return null;
        }
        if (bundledCascadePath == null) {
            synchronized (OpenCvRuntime.class) {
                if (bundledCascadePath == null) {
                    bundledCascadePath = NativeBridge.resolveBundledCascade(DEFAULT_HAAR_CASCADE);
                }
            }
        }
        return bundledCascadePath;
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

        private static boolean loadNative() throws IOException {
            try {
                org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.opencv_java.class);
            }
            catch (final UnsatisfiedLinkError e) {
                loadHeadlessOpenCvJava();
            }
            final org.opencv.core.Mat probe = new org.opencv.core.Mat(1, 1, org.opencv.core.CvType.CV_8UC1);
            try {
                return !probe.empty();
            }
            finally {
                probe.release();
            }
        }

        private static void loadHeadlessOpenCvJava() throws IOException {
            org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.global.opencv_imgcodecs.class);
            org.bytedeco.javacpp.Loader.load(org.bytedeco.opencv.global.opencv_dnn.class);

            final org.bytedeco.javacpp.ClassProperties props = org.bytedeco.javacpp.Loader.loadProperties(
                        org.bytedeco.opencv.opencv_java.class,
                        org.bytedeco.javacpp.Loader.loadProperties(),
                        true);
            final List<String> linked = props.get("platform.link");
            for (int i = 0; i < linked.size(); i++) {
                final String lib = linked.get(i);
                if (shouldSkipHeadlessLib(lib)) {
                    continue;
                }
                final URL[] urls = org.bytedeco.javacpp.Loader.findLibrary(org.bytedeco.opencv.opencv_java.class, props, lib, true);
                if (urls != null && urls.length > 0 && urls[0] != null) {
                    final File cached = org.bytedeco.javacpp.Loader.cacheResource(urls[0]);
                    if (cached != null) {
                        System.load(cached.getAbsolutePath());
                    }
                }
            }
            final URL[] javaUrls = org.bytedeco.javacpp.Loader.findLibrary(org.bytedeco.opencv.opencv_java.class, props, "opencv_java", true);
            if (javaUrls == null || javaUrls.length == 0 || javaUrls[0] == null) {
                throw new UnsatisfiedLinkError("Native library opencv_java not found on classpath");
            }
            final File javaLib = org.bytedeco.javacpp.Loader.cacheResource(javaUrls[0]);
            if (javaLib == null) {
                throw new UnsatisfiedLinkError("Failed to extract native library opencv_java");
            }
            System.load(javaLib.getAbsolutePath());
        }

        private static boolean shouldSkipHeadlessLib(final String lib) {
            return lib.contains("highgui")
                        || lib.startsWith("openblas")
                        || lib.startsWith("opencv_core")
                        || lib.startsWith("opencv_imgproc")
                        || lib.startsWith("opencv_imgcodecs")
                        || lib.startsWith("opencv_dnn@")
                        || (lib.startsWith("opencv_dnn") && !lib.contains("superres"));
        }

        private static String resolveBundledCascade(final String fileName) {
            final String platform = org.bytedeco.javacpp.Loader.getPlatform();
            final String[] candidates = {
                        "/org/bytedeco/opencv/" + platform + "/share/opencv4/haarcascades/" + fileName,
                        "/org/bytedeco/opencv/" + platform + "/etc/haarcascades/" + fileName
            };
            for (int i = 0; i < candidates.length; i++) {
                try {
                    final File cached = org.bytedeco.javacpp.Loader.cacheResource(candidates[i]);
                    if (cached != null && cached.isFile()) {
                        return cached.getAbsolutePath();
                    }
                }
                catch (final IOException e) {
                    LOGGER.log(Level.FINEST, "Bundled OpenCV cascade not found at " + candidates[i], e);
                }
            }
            return null;
        }

        private static String getVersion() {
            return org.opencv.core.Core.VERSION;
        }
    }
}
