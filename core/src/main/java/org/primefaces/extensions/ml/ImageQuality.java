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

/**
 * Visual quality assessment metrics for an input image.
 *
 * @since 17.0.0
 */
public final class ImageQuality implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATUS_OK = "OK";
    public static final String STATUS_TOO_DARK = "TOO_DARK";
    public static final String STATUS_TOO_BRIGHT = "TOO_BRIGHT";
    public static final String STATUS_LOW_CONTRAST = "LOW_CONTRAST";
    public static final String STATUS_BLURRY = "BLURRY";

    private final double sharpness;
    private final double brightness;
    private final double contrast;
    private final boolean acceptable;
    private final String status;

    public ImageQuality(final double sharpness, final double brightness, final double contrast,
                final boolean acceptable, final String status) {
        this.sharpness = sharpness;
        this.brightness = brightness;
        this.contrast = contrast;
        this.acceptable = acceptable;
        this.status = status != null ? status : STATUS_OK;
    }

    public double getSharpness() {
        return sharpness;
    }

    public double getBrightness() {
        return brightness;
    }

    public double getContrast() {
        return contrast;
    }

    public boolean isAcceptable() {
        return acceptable;
    }

    public String getStatus() {
        return status;
    }
}
