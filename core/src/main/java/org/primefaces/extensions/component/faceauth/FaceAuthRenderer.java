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

import java.io.IOException;

import jakarta.faces.FacesException;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.extensions.config.PrimeExtensionsEnvironment;
import org.primefaces.extensions.util.Attrs;
import org.primefaces.renderkit.CoreRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

/**
 * Renderer for the {@link FaceAuth} component.
 *
 * @since 17.0.0
 */
@FacesRenderer(rendererType = FaceAuth.DEFAULT_RENDERER, componentFamily = FaceAuth.COMPONENT_FAMILY)
@FacesRendererInfo
public class FaceAuthRenderer extends CoreRenderer<FaceAuth> {

    @Override
    public void decode(final FacesContext context, final FaceAuth component) {
        ensureOpenCvAvailable(context);
        if (component.isDisabled()) {
            return;
        }
        decodeBehaviors(context, component);
    }

    @Override
    public void encodeEnd(final FacesContext context, final FaceAuth component) throws IOException {
        ensureOpenCvAvailable(context);
        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void ensureOpenCvAvailable(final FacesContext context) {
        final PrimeExtensionsEnvironment env = PrimeExtensionsEnvironment.getCurrentInstance(context);
        if (env == null || !env.isOpenCvAvailable()) {
            throw new FacesException("OpenCV is not available. Add org.bytedeco:opencv and its platform native classifier to use pe:faceAuth.");
        }
    }

    protected void encodeMarkup(final FacesContext context, final FaceAuth component) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);
        final String styleClass = getStyleClassBuilder(context)
                    .add(FaceAuth.CONTAINER_CLASS)
                    .add(component.getStyleClass())
                    .add(component.isDisabled(), "p-state-disabled")
                    .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute(HTML.REF, component.resolveRef(), null);
        writer.writeAttribute(Attrs.CLASS, styleClass, "styleClass");

        final String containerStyle = buildContainerStyle(component);
        if (LangUtils.isNotBlank(containerStyle)) {
            writer.writeAttribute(Attrs.STYLE, containerStyle, Attrs.STYLE);
        }

        encodeViewport(context, component, clientId);
        if (component.isShowControls()) {
            encodeControls(context, component);
        }
        if (component.isAllowUpload()) {
            encodeFileInput(writer, clientId, component.isDisabled());
        }

        writer.endElement("div");
    }

    protected void encodeViewport(final FacesContext context, final FaceAuth component, final String clientId) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-viewport", null);
        if (LangUtils.isNotBlank(component.getHeight())) {
            writer.writeAttribute(Attrs.STYLE, "height:" + component.getHeight() + ';', null);
        }

        writer.startElement("video", null);
        writer.writeAttribute("id", clientId + "_video", null);
        writer.writeAttribute(Attrs.CLASS, component.isMirror() ? "p-faceauth-video p-faceauth-mirror" : "p-faceauth-video", null);
        writer.writeAttribute("playsinline", "playsinline", null);
        writer.writeAttribute("autoplay", "autoplay", null);
        writer.writeAttribute("muted", "muted", null);
        writer.endElement("video");

        writer.startElement("img", null);
        writer.writeAttribute("id", clientId + "_preview", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-preview p-faceauth-hidden", null);
        writer.writeAttribute("alt", "Captured face", null);
        writer.endElement("img");

        if (component.isShowGuide()) {
            encodeGuideOverlay(writer, clientId);
        }

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-countdown p-faceauth-hidden", null);
        writer.writeAttribute("aria-live", "polite", null);
        writer.endElement("div");

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-placeholder", null);
        writer.startElement("i", null);
        writer.writeAttribute(Attrs.CLASS, "pi pi-camera p-faceauth-placeholder-icon", null);
        writer.writeAttribute("aria-hidden", "true", null);
        writer.endElement("i");
        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-placeholder-text", null);
        writer.writeText(component.getStartLabel(), null);
        writer.endElement("span");
        writer.endElement("div");

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-status p-faceauth-hidden", null);
        writer.writeAttribute("role", "status", null);
        writer.writeAttribute("aria-live", "polite", null);
        writer.endElement("div");

        writer.endElement("div");
    }

    protected void encodeGuideOverlay(final ResponseWriter writer, final String clientId) throws IOException {
        final String maskId = clientId.replace(':', '_') + "_guide_mask";

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-guide p-faceauth-hidden", null);
        writer.writeAttribute("aria-hidden", "true", null);

        writer.startElement("svg", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-guide-svg", null);
        writer.writeAttribute("viewBox", "0 0 320 240", null);
        writer.writeAttribute("preserveAspectRatio", "xMidYMid slice", null);

        writer.startElement("defs", null);
        writer.startElement("mask", null);
        writer.writeAttribute("id", maskId, null);
        writer.startElement("rect", null);
        writer.writeAttribute("width", "320", null);
        writer.writeAttribute("height", "240", null);
        writer.writeAttribute("fill", "white", null);
        writer.endElement("rect");
        writer.startElement("ellipse", null);
        writer.writeAttribute("cx", "160", null);
        writer.writeAttribute("cy", "118", null);
        writer.writeAttribute("rx", "72", null);
        writer.writeAttribute("ry", "92", null);
        writer.writeAttribute("fill", "black", null);
        writer.endElement("ellipse");
        writer.endElement("mask");
        writer.endElement("defs");

        writer.startElement("rect", null);
        writer.writeAttribute("width", "320", null);
        writer.writeAttribute("height", "240", null);
        writer.writeAttribute("fill", "rgba(0, 0, 0, 0.38)", null);
        writer.writeAttribute("mask", "url(#" + maskId + ")", null);
        writer.endElement("rect");

        writer.startElement("ellipse", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-guide-oval", null);
        writer.writeAttribute("cx", "160", null);
        writer.writeAttribute("cy", "118", null);
        writer.writeAttribute("rx", "72", null);
        writer.writeAttribute("ry", "92", null);
        writer.endElement("ellipse");

        writer.endElement("svg");
        writer.endElement("div");
    }

    protected void encodeControls(final FacesContext context, final FaceAuth component) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final boolean disabled = component.isDisabled();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-controls", null);

        encodeButton(writer, "p-faceauth-btn p-faceauth-btn-primary p-faceauth-btn-start",
                    "pi pi-video", component.getStartLabel(), disabled);
        encodeButton(writer, "p-faceauth-btn p-faceauth-btn-primary p-faceauth-btn-capture p-faceauth-hidden",
                    "pi pi-camera", component.resolveCaptureLabel(), disabled);
        encodeButton(writer, "p-faceauth-btn p-faceauth-btn-secondary p-faceauth-btn-retake p-faceauth-hidden",
                    "pi pi-refresh", component.getRetakeLabel(), disabled);
        encodeButton(writer, "p-faceauth-btn p-faceauth-btn-secondary p-faceauth-btn-switch p-faceauth-hidden",
                    "pi pi-sync", "Switch Camera", disabled);
        encodeButton(writer, "p-faceauth-btn p-faceauth-btn-secondary p-faceauth-btn-stop p-faceauth-hidden",
                    "pi pi-stop-circle", component.getStopLabel(), disabled);

        if (component.isAllowUpload()) {
            encodeButton(writer, "p-faceauth-btn p-faceauth-btn-secondary p-faceauth-btn-upload",
                        "pi pi-upload", component.getUploadLabel(), disabled);
        }

        writer.endElement("div");
    }

    private static void encodeButton(final ResponseWriter writer, final String styleClass, final String iconClass,
                final String label, final boolean disabled) throws IOException {
        writer.startElement("button", null);
        writer.writeAttribute("type", "button", null);
        writer.writeAttribute(Attrs.CLASS, styleClass, null);
        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
        }

        writer.startElement("i", null);
        writer.writeAttribute(Attrs.CLASS, iconClass, null);
        writer.writeAttribute("aria-hidden", "true", null);
        writer.endElement("i");

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-btn-label", null);
        writer.writeText(label, null);
        writer.endElement("span");

        writer.endElement("button");
    }

    private static void encodeFileInput(final ResponseWriter writer, final String clientId, final boolean disabled)
                throws IOException {
        writer.startElement("input", null);
        writer.writeAttribute("id", clientId + "_upload", null);
        writer.writeAttribute("type", "file", null);
        writer.writeAttribute("accept", "image/jpeg,image/png,image/webp", null);
        writer.writeAttribute(Attrs.CLASS, "p-faceauth-file-input", null);
        writer.writeAttribute("tabindex", "-1", null);
        writer.writeAttribute("aria-hidden", "true", null);
        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
        }
        writer.endElement("input");
    }

    protected void encodeScript(final FacesContext context, final FaceAuth component) throws IOException {
        final ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        final double quality = Math.max(0.1d, Math.min(1.0d, component.getImageQuality()));

        wb.init("ExtFaceAuth", component)
                    .attr("mode", component.resolveMode().name(), "verify")
                    .attr("captureWidth", Math.max(64, component.getCaptureWidth()), 480)
                    .attr("captureHeight", Math.max(64, component.getCaptureHeight()), 360)
                    .attr("imageMime", component.resolveImageMimeType(), "image/jpeg")
                    .attr("imageQuality", quality, 0.85d)
                    .attr("autoStart", component.isAutoStart(), false)
                    .attr("facingMode", component.getFacingMode(), "user")
                    .attr("deviceId", component.getDeviceId())
                    .attr("mirror", component.isMirror(), true)
                    .attr("showGuide", component.isShowGuide(), true)
                    .attr("allowUpload", component.isAllowUpload(), false)
                    .attr("countdown", Math.max(0, component.getCountdown()), 0)
                    .attr("disabled", component.isDisabled(), false)
                    .attr("captureLabel", component.getCaptureLabel())
                    .nativeAttr("extender", component.getExtender());

        if (LangUtils.isNotBlank(component.getOnready())) {
            wb.callback("onready", "function()", component.getOnready());
        }
        if (LangUtils.isNotBlank(component.getOncapture())) {
            wb.callback("oncapture", "function(capture)", component.getOncapture());
        }
        if (LangUtils.isNotBlank(component.getOnerror())) {
            wb.callback("onerror", "function(error)", component.getOnerror());
        }

        encodeClientBehaviors(context, component);
        wb.finish();
    }

    protected String buildContainerStyle(final FaceAuth component) {
        final StringBuilder sb = new StringBuilder();
        if (LangUtils.isNotBlank(component.getWidth())) {
            sb.append("width:").append(component.getWidth()).append(';');
        }
        if (LangUtils.isNotBlank(component.getStyle())) {
            sb.append(component.getStyle());
        }
        return sb.toString();
    }
}
