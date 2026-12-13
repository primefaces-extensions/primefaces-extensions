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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.faces.FacesException;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIPanel;
import jakarta.faces.component.behavior.AjaxBehavior;
import jakarta.faces.component.behavior.Behavior;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.ExternalContextWrapper;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.FacesContextWrapper;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.PhaseId;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.primefaces.extensions.config.PrimeExtensionsEnvironment;
import org.primefaces.extensions.event.FaceAuthErrorEvent;
import org.primefaces.extensions.event.FaceAuthEvent;
import org.primefaces.extensions.ml.VisionEngines;
import org.primefaces.extensions.ml.VisionImage;

class FaceAuthTest {

    @Test
    void defaultsMatchComponentSpec() {
        final FaceAuth faceAuth = new FaceAuth();

        assertEquals(FaceAuth.COMPONENT_FAMILY, faceAuth.getFamily());
        assertEquals(FaceAuth.DEFAULT_RENDERER, faceAuth.getRendererType());
        assertEquals("verify", faceAuth.getMode());
        assertEquals("100%", faceAuth.getWidth());
        assertEquals("360px", faceAuth.getHeight());
        assertEquals(480, faceAuth.getCaptureWidth());
        assertEquals(360, faceAuth.getCaptureHeight());
        assertEquals("jpeg", faceAuth.getImageFormat());
        assertEquals(0.85d, faceAuth.getImageQuality(), 0.0001d);
        assertEquals(1048576, faceAuth.getMaxImageBytes());
        assertFalse(faceAuth.isAutoStart());
        assertEquals("user", faceAuth.getFacingMode());
        assertNull(faceAuth.getDeviceId());
        assertTrue(faceAuth.isMirror());
        assertTrue(faceAuth.isShowGuide());
        assertTrue(faceAuth.isShowControls());
        assertFalse(faceAuth.isAllowUpload());
        assertEquals(0, faceAuth.getCountdown());
        assertFalse(faceAuth.isDisabled());
        assertNull(faceAuth.getCaptureLabel());
        assertEquals("Start Camera", faceAuth.getStartLabel());
        assertEquals("Stop", faceAuth.getStopLabel());
        assertEquals("Retake", faceAuth.getRetakeLabel());
        assertEquals("Upload Photo", faceAuth.getUploadLabel());
        assertNull(faceAuth.getOnready());
        assertNull(faceAuth.getOncapture());
        assertNull(faceAuth.getOnerror());
        assertNull(faceAuth.getExtender());
    }

    @Test
    void modeAndLabelResolution() {
        final FaceAuth faceAuth = new FaceAuth();
        assertEquals(FaceAuthBase.Mode.verify, faceAuth.resolveMode());
        assertEquals("Verify", faceAuth.resolveCaptureLabel());

        faceAuth.setMode("enroll");
        assertEquals(FaceAuthBase.Mode.enroll, faceAuth.resolveMode());
        assertEquals("Enroll", faceAuth.resolveCaptureLabel());

        faceAuth.setMode("capture");
        assertEquals(FaceAuthBase.Mode.capture, faceAuth.resolveMode());
        assertEquals("Capture", faceAuth.resolveCaptureLabel());

        faceAuth.setMode("unknown");
        assertEquals(FaceAuthBase.Mode.verify, faceAuth.resolveMode());

        faceAuth.setCaptureLabel("Authenticate");
        assertEquals("Authenticate", faceAuth.resolveCaptureLabel());
    }

    @Test
    void mimeTypeResolution() {
        final FaceAuth faceAuth = new FaceAuth();
        assertEquals(VisionImage.MIME_JPEG, faceAuth.resolveImageMimeType());

        faceAuth.setImageFormat("png");
        assertEquals(VisionImage.MIME_PNG, faceAuth.resolveImageMimeType());

        faceAuth.setImageFormat("webp");
        assertEquals(VisionImage.MIME_JPEG, faceAuth.resolveImageMimeType());

        faceAuth.setImageFormat("bmp");
        assertEquals(VisionImage.MIME_JPEG, faceAuth.resolveImageMimeType());
    }

    @Test
    void behaviorEventsMatchSpec() {
        final FaceAuth faceAuth = new FaceAuth();
        assertEquals(FaceAuth.EVENT_CAPTURE, faceAuth.getDefaultEventName());
        assertTrue(faceAuth.getEventNames().contains(FaceAuth.EVENT_CAPTURE));
        assertTrue(faceAuth.getEventNames().contains(FaceAuth.EVENT_ERROR));
        assertTrue(faceAuth.getEventNames().contains(FaceAuth.EVENT_READY));
    }

    @Test
    void buildContainerStyleCombinesWidthAndCustomStyle() {
        final FaceAuth faceAuth = new FaceAuth();
        faceAuth.setWidth("420px");
        faceAuth.setStyle("margin:0 auto;");

        final FaceAuthRenderer renderer = new FaceAuthRenderer();
        assertEquals("width:420px;margin:0 auto;", renderer.buildContainerStyle(faceAuth));
    }

    @Test
    void environmentOpenCvAvailabilityMatchesVisionEngines() {
        final PrimeExtensionsEnvironment env = new PrimeExtensionsEnvironment();
        assertEquals(VisionEngines.isOpenCvAvailable(), env.isOpenCvAvailable());
    }

    @Test
    void invalidCapturePayloadQueuesErrorBehaviorInsteadOfThrowing() {
        final List<FacesEvent> queued = new ArrayList<>();
        final List<FacesMessage> messages = new ArrayList<>();
        final UIPanel parent = new UIPanel() {
            @Override
            public void queueEvent(final FacesEvent event) {
                queued.add(event);
            }
        };
        final FaceAuth faceAuth = new FaceAuth() {
            @Override
            public String getClientId(final FacesContext context) {
                return "form:faceAuth";
            }
        };
        parent.getChildren().add(faceAuth);

        final Behavior captureBehavior = new AjaxBehavior();
        final AjaxBehavior errorBehavior = new AjaxBehavior();
        faceAuth.addClientBehavior(FaceAuth.EVENT_ERROR, errorBehavior);

        final Map<String, String> params = Map.of(
                    "jakarta.faces.behavior.event", FaceAuth.EVENT_CAPTURE,
                    "jakarta.faces.source", "form:faceAuth",
                    "form:faceAuth_image", "data:image/jpeg;base64,bm90LWEtanBlZw==");
        final FacesContext mockContext = new StubFacesContext(params, messages);

        final AjaxBehaviorEvent incoming = new AjaxBehaviorEvent(faceAuth, captureBehavior) {
            @Override
            public FacesContext getFacesContext() {
                return mockContext;
            }
        };
        incoming.setPhaseId(PhaseId.APPLY_REQUEST_VALUES);

        faceAuth.queueEvent(incoming);

        assertEquals(1, queued.size());
        final FaceAuthErrorEvent errorEvent = assertInstanceOf(FaceAuthErrorEvent.class, queued.get(0));
        assertSame(errorBehavior, errorEvent.getBehavior());
        assertEquals(PhaseId.APPLY_REQUEST_VALUES, errorEvent.getPhaseId());
        assertEquals("INVALID_IMAGE", errorEvent.getCode());
        assertTrue(messages.isEmpty());
    }

    @Test
    void invalidCapturePayloadAddsFacesMessageWhenNoErrorBehaviorAttached() {
        final List<FacesMessage> messages = new ArrayList<>();
        final FaceAuth faceAuth = new FaceAuth() {
            @Override
            public String getClientId(final FacesContext context) {
                return "form:faceAuth";
            }
        };

        final Map<String, String> params = Map.of(
                    "jakarta.faces.behavior.event", FaceAuth.EVENT_CAPTURE,
                    "jakarta.faces.source", "form:faceAuth",
                    "form:faceAuth_image", "not-a-data-uri");
        final FacesContext mockContext = new StubFacesContext(params, messages);

        final AjaxBehaviorEvent incoming = new AjaxBehaviorEvent(faceAuth, new AjaxBehavior()) {
            @Override
            public FacesContext getFacesContext() {
                return mockContext;
            }
        };

        faceAuth.queueEvent(incoming);

        assertEquals(1, messages.size());
        assertEquals(FacesMessage.SEVERITY_ERROR, messages.get(0).getSeverity());
    }

    @Test
    void captureEventUsesServerModeIgnoringClientParameter() throws IOException {
        final List<FacesEvent> queued = new ArrayList<>();
        final List<FacesMessage> messages = new ArrayList<>();
        final UIPanel parent = new UIPanel() {
            @Override
            public void queueEvent(final FacesEvent event) {
                queued.add(event);
            }
        };
        final FaceAuth faceAuth = new FaceAuth() {
            @Override
            public String getClientId(final FacesContext context) {
                return "form:faceAuth";
            }
        };
        faceAuth.setMode("verify");
        parent.getChildren().add(faceAuth);

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", out);
        final String dataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        final Map<String, String> params = Map.of(
                    "jakarta.faces.behavior.event", FaceAuth.EVENT_CAPTURE,
                    "jakarta.faces.source", "form:faceAuth",
                    "form:faceAuth_image", dataUri,
                    "form:faceAuth_mode", "enroll",
                    "form:faceAuth_source", VisionImage.SOURCE_UPLOAD);
        final FacesContext mockContext = new StubFacesContext(params, messages);

        final AjaxBehaviorEvent incoming = new AjaxBehaviorEvent(faceAuth, new AjaxBehavior()) {
            @Override
            public FacesContext getFacesContext() {
                return mockContext;
            }
        };
        faceAuth.queueEvent(incoming);

        assertEquals(1, queued.size());
        final FaceAuthEvent captureEvent = assertInstanceOf(FaceAuthEvent.class, queued.get(0));
        assertEquals("verify", captureEvent.getMode());
        assertEquals(VisionImage.SOURCE_UPLOAD, captureEvent.getCaptureSource());
    }

    @Test
    void rendererFailsWhenOpenCvUnavailable() {
        final Map<String, Object> appMap = new HashMap<>();
        appMap.put(PrimeExtensionsEnvironment.INSTANCE_KEY, new PrimeExtensionsEnvironment() {
            @Override
            public boolean isOpenCvAvailable() {
                return false;
            }
        });
        final FacesContext mockContext = new StubFacesContext(Map.of(), new ArrayList<>(), appMap);
        final FaceAuthRenderer renderer = new FaceAuthRenderer();
        final FaceAuth component = new FaceAuth();

        assertThrows(FacesException.class, () -> renderer.encodeEnd(mockContext, component));
        assertThrows(FacesException.class, () -> renderer.decode(mockContext, component));
    }

    private static final class StubFacesContext extends FacesContextWrapper {
        private final ExternalContext externalContext;
        private final List<FacesMessage> messages;

        private StubFacesContext(final Map<String, String> params, final List<FacesMessage> messages) {
            this(params, messages, new HashMap<>());
        }

        private StubFacesContext(final Map<String, String> params, final List<FacesMessage> messages,
                    final Map<String, Object> applicationMap) {
            super(null);
            this.messages = messages;
            this.externalContext = new ExternalContextWrapper(null) {
                @Override
                public Map<String, String> getRequestParameterMap() {
                    return params;
                }

                @Override
                public Map<String, Object> getApplicationMap() {
                    return applicationMap;
                }
            };
        }

        @Override
        public ExternalContext getExternalContext() {
            return externalContext;
        }

        @Override
        public void addMessage(final String clientId, final FacesMessage message) {
            messages.add(message);
        }
    }
}
