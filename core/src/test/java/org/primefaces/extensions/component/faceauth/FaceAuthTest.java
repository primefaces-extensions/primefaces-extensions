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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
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
        assertEquals(VisionImage.MIME_WEBP, faceAuth.resolveImageMimeType());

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
}
