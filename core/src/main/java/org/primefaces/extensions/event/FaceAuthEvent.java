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
package org.primefaces.extensions.event;

import java.io.Serial;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.behavior.Behavior;

import org.primefaces.event.AbstractAjaxBehaviorEvent;
import org.primefaces.extensions.ml.VisionImage;

/**
 * Event fired by {@link org.primefaces.extensions.component.faceauth.FaceAuth} when a facial image is captured.
 *
 * @since 17.0.0
 */
public class FaceAuthEvent extends AbstractAjaxBehaviorEvent {

    public static final String NAME = "capture";
    @Serial
    private static final long serialVersionUID = 1L;

    private final VisionImage visionImage;
    private final String mode;

    public FaceAuthEvent(final UIComponent component, final Behavior behavior, final VisionImage visionImage, final String mode) {
        super(component, behavior);
        this.visionImage = visionImage;
        this.mode = mode;
    }

    public VisionImage getVisionImage() {
        return visionImage;
    }

    public byte[] getImage() {
        return visionImage.getBytes();
    }

    public String getContentType() {
        return visionImage.getContentType();
    }

    public int getWidth() {
        return visionImage.getWidth();
    }

    public int getHeight() {
        return visionImage.getHeight();
    }

    public String getMode() {
        return mode;
    }

    public String getCaptureSource() {
        return visionImage.getSource();
    }

    public String getDataUri() {
        return visionImage.toDataUri();
    }
}
