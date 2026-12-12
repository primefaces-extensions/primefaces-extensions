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

import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.behavior.ClientBehavior;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.extensions.event.FaceAuthErrorEvent;
import org.primefaces.extensions.event.FaceAuthEvent;
import org.primefaces.extensions.ml.MlException;
import org.primefaces.extensions.ml.VisionImage;
import org.primefaces.extensions.util.Constants;
import org.primefaces.util.LangUtils;

/**
 * <code>FaceAuth</code> component for capturing facial images from the device camera or photo upload for server-side facial authentication.
 *
 * @since 17.0.0
 */
@FacesComponent(value = FaceAuth.COMPONENT_TYPE, namespace = FaceAuth.COMPONENT_FAMILY)
@FacesComponentInfo(name = "faceAuth",
            description = "FaceAuth captures facial images from the device camera or photo upload for server-side facial authentication.")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = Constants.LIBRARY, name = "primefaces-extensions.js")
@ResourceDependency(library = Constants.LIBRARY, name = "ml/ml.js")
@ResourceDependency(library = Constants.LIBRARY, name = "faceauth/faceauth.css")
@ResourceDependency(library = Constants.LIBRARY, name = "faceauth/faceauth.js")
public class FaceAuth extends FaceAuthBaseImpl {

    public static final String CONTAINER_CLASS = "p-faceauth p-component";
    public static final String EVENT_CAPTURE = "capture";
    public static final String EVENT_ERROR = "error";
    public static final String EVENT_READY = "ready";

    public Mode resolveMode() {
        final String mode = getMode();
        if (LangUtils.isBlank(mode)) {
            return Mode.verify;
        }
        try {
            return Mode.valueOf(mode.trim().toLowerCase(Locale.ROOT));
        }
        catch (final IllegalArgumentException e) {
            return Mode.verify;
        }
    }

    public String resolveCaptureLabel() {
        if (LangUtils.isNotBlank(getCaptureLabel())) {
            return getCaptureLabel();
        }
        return switch (resolveMode()) {
            case enroll -> "Enroll";
            case capture -> "Capture";
            default -> "Verify";
        };
    }

    public String resolveImageMimeType() {
        final String format = getImageFormat();
        if (format == null) {
            return VisionImage.MIME_JPEG;
        }
        return switch (format.trim().toLowerCase(Locale.ROOT)) {
            case "png", VisionImage.MIME_PNG -> VisionImage.MIME_PNG;
            default -> VisionImage.MIME_JPEG;
        };
    }

    @Override
    public void queueEvent(final FacesEvent event) {
        if (isAjaxBehaviorEventSource(event)) {
            final FacesContext context = event.getFacesContext();
            final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            final AjaxBehaviorEvent ajaxEvent = (AjaxBehaviorEvent) event;
            final String clientId = getClientId(context);

            if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.capture)) {
                final String dataUri = params.get(clientId + "_image");
                final int width = parseNonNegativeInt(params.get(clientId + "_width"));
                final int height = parseNonNegativeInt(params.get(clientId + "_height"));
                final String mode = sanitizeMode(params.get(clientId + "_mode"));
                final String source = sanitizeSource(params.get(clientId + "_source"));

                try {
                    final VisionImage image = VisionImage.parseDataUri(dataUri, getMaxImageBytes(), width, height, source);
                    final FaceAuthEvent captureEvent = new FaceAuthEvent(this, ajaxEvent.getBehavior(), image, mode);
                    captureEvent.setPhaseId(ajaxEvent.getPhaseId());
                    super.queueEvent(captureEvent);
                }
                catch (final MlException e) {
                    handleCaptureValidationError(context, ajaxEvent, e);
                }
                return;
            }

            if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.error)) {
                final String code = params.getOrDefault(clientId + "_errorCode", "CAPTURE_ERROR");
                final String message = params.getOrDefault(clientId + "_errorMessage", "Facial capture failed");
                final FaceAuthErrorEvent errorEvent = new FaceAuthErrorEvent(this, ajaxEvent.getBehavior(), code, message);
                errorEvent.setPhaseId(ajaxEvent.getPhaseId());
                super.queueEvent(errorEvent);
                return;
            }
        }
        super.queueEvent(event);
    }

    private void handleCaptureValidationError(final FacesContext context, final AjaxBehaviorEvent ajaxEvent, final MlException e) {
        final List<ClientBehavior> errorBehaviors = getClientBehaviors().get(EVENT_ERROR);
        final String code = e.getErrorCode() != null ? e.getErrorCode().name() : MlException.ErrorCode.INVALID_IMAGE.name();
        final String message = LangUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "Invalid captured image";

        if (errorBehaviors != null && !errorBehaviors.isEmpty()) {
            for (int i = 0; i < errorBehaviors.size(); i++) {
                final FaceAuthErrorEvent errorEvent = new FaceAuthErrorEvent(this, errorBehaviors.get(i), code, message);
                errorEvent.setPhaseId(ajaxEvent.getPhaseId());
                super.queueEvent(errorEvent);
            }
        }
        else {
            context.addMessage(getClientId(context), new FacesMessage(FacesMessage.SEVERITY_ERROR, "Capture Error", message));
        }
    }

    private String sanitizeMode(final String submittedMode) {
        if (LangUtils.isBlank(submittedMode)) {
            return resolveMode().name();
        }
        try {
            return Mode.valueOf(submittedMode.trim().toLowerCase(Locale.ROOT)).name();
        }
        catch (final IllegalArgumentException e) {
            return resolveMode().name();
        }
    }

    private static String sanitizeSource(final String submittedSource) {
        if (VisionImage.SOURCE_UPLOAD.equalsIgnoreCase(submittedSource)) {
            return VisionImage.SOURCE_UPLOAD;
        }
        return VisionImage.SOURCE_CAMERA;
    }

    private static int parseNonNegativeInt(final String value) {
        if (LangUtils.isBlank(value)) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        }
        catch (final NumberFormatException e) {
            return 0;
        }
    }
}
