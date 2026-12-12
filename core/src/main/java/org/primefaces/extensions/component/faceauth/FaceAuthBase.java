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
package org.primefaces.extensions.component.faceauth;

import jakarta.faces.component.UIComponentBase;
import jakarta.faces.event.AjaxBehaviorEvent;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.StyleAware;
import org.primefaces.extensions.event.FaceAuthErrorEvent;
import org.primefaces.extensions.event.FaceAuthEvent;

/**
 * CDK base class for the {@link FaceAuth} component.
 *
 * @since 17.0.0
 */
@FacesComponentBase
@FacesBehaviorEvents({
            @FacesBehaviorEvent(name = "capture", event = FaceAuthEvent.class,
                        description = "Fires when a facial image is captured from the camera or photo upload.", defaultEvent = true),
            @FacesBehaviorEvent(name = "error", event = FaceAuthErrorEvent.class,
                        description = "Fires when camera access or image capture fails."),
            @FacesBehaviorEvent(name = "ready", event = AjaxBehaviorEvent.class,
                        description = "Fires when the camera video stream is active and ready.")
})
public abstract class FaceAuthBase extends UIComponentBase implements PrimeClientComponent, StyleAware {

    public static final String COMPONENT_TYPE = "org.primefaces.extensions.component.FaceAuth";
    public static final String COMPONENT_FAMILY = "org.primefaces.extensions.component";
    public static final String DEFAULT_RENDERER = "org.primefaces.extensions.component.FaceAuthRenderer";

    public FaceAuthBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Property(description = "Operating mode: 'verify', 'enroll', or 'capture'.", defaultValue = "verify")
    public abstract String getMode();

    @Property(description = "CSS width of the component container.", defaultValue = "100%")
    public abstract String getWidth();

    @Property(description = "CSS height of the camera viewport.", defaultValue = "360px")
    public abstract String getHeight();

    @Property(description = "Target width in pixels of the captured image sent to the server.", defaultValue = "480")
    public abstract int getCaptureWidth();

    @Property(description = "Target height in pixels of the captured image sent to the server.", defaultValue = "360")
    public abstract int getCaptureHeight();

    @Property(description = "Image encoding format: 'jpeg', 'png', or 'webp'.", defaultValue = "jpeg")
    public abstract String getImageFormat();

    @Property(description = "Lossy image encoding quality between 0.1 and 1.0.", defaultValue = "0.85")
    public abstract double getImageQuality();

    @Property(description = "Maximum allowed decoded image payload size in bytes.", defaultValue = "1048576")
    public abstract int getMaxImageBytes();

    @Property(description = "Whether to request camera access automatically on initialization.", defaultValue = "false")
    public abstract boolean isAutoStart();

    @Property(description = "Preferred camera facing mode: 'user' or 'environment'.", defaultValue = "user")
    public abstract String getFacingMode();

    @Property(description = "Specific camera device ID to open when multiple cameras are available.")
    public abstract String getDeviceId();

    @Property(description = "Mirrors the live video preview horizontally.", defaultValue = "true")
    public abstract boolean isMirror();

    @Property(description = "Displays an oval face-alignment guide overlay over the viewport.", defaultValue = "true")
    public abstract boolean isShowGuide();

    @Property(description = "Renders the built-in action toolbar below the viewport.", defaultValue = "true")
    public abstract boolean isShowControls();

    @Property(description = "Allows uploading a photo file as an alternative to live webcam capture.", defaultValue = "false")
    public abstract boolean isAllowUpload();

    @Property(description = "Optional countdown in seconds before capturing a camera frame.", defaultValue = "0")
    public abstract int getCountdown();

    @Property(description = "Disables user interaction and camera activation.", defaultValue = "false")
    public abstract boolean isDisabled();

    @Property(description = "Custom label for the capture action button. Defaults according to mode.")
    public abstract String getCaptureLabel();

    @Property(description = "Label for the start camera button.", defaultValue = "Start Camera")
    public abstract String getStartLabel();

    @Property(description = "Label for the stop camera button.", defaultValue = "Stop")
    public abstract String getStopLabel();

    @Property(description = "Label for the retake button.", defaultValue = "Retake")
    public abstract String getRetakeLabel();

    @Property(description = "Label for the upload photo button when allowUpload is enabled.", defaultValue = "Upload Photo")
    public abstract String getUploadLabel();

    @Property(description = "Client-side callback invoked when the camera stream becomes ready.")
    public abstract String getOnready();

    @Property(description = "Client-side callback invoked when an image is captured.")
    public abstract String getOncapture();

    @Property(description = "Client-side callback invoked when a camera or capture error occurs.")
    public abstract String getOnerror();

    @Property(description = "Name of a JavaScript function to customize the widget configuration.")
    public abstract String getExtender();

    @SuppressWarnings("java:S115")
    public enum Mode {
        verify, enroll, capture
    }
}
