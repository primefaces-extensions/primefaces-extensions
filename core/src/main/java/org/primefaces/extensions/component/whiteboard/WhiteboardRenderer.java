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
package org.primefaces.extensions.component.whiteboard;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.convert.Converter;
import jakarta.faces.render.FacesRenderer;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.extensions.util.Attrs;
import org.primefaces.renderkit.CoreRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

/**
 * Renderer for the {@link Whiteboard} component.
 */
@FacesRenderer(rendererType = Whiteboard.DEFAULT_RENDERER, componentFamily = Whiteboard.COMPONENT_FAMILY)
@FacesRendererInfo
public class WhiteboardRenderer extends CoreRenderer<Whiteboard> {

    @Override
    public void decode(final FacesContext context, final Whiteboard component) {
        if (component.isDisabled() || component.isReadonly()) {
            return;
        }

        final String inputId = component.getClientId(context) + Whiteboard.INPUT_SUFFIX;
        final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        if (params.containsKey(inputId)) {
            component.setSubmittedValue(params.get(inputId));
        }

        decodeBehaviors(context, component);
    }

    @Override
    public void encodeEnd(final FacesContext context, final Whiteboard component) throws IOException {
        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void encodeMarkup(final FacesContext context, final Whiteboard component) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);
        final String styleClass = getStyleClassBuilder(context)
                    .add(Whiteboard.CONTAINER_CLASS)
                    .add(component.getStyleClass())
                    .add(component.isDisabled(), "p-state-disabled")
                    .add(!component.isValid(), "p-state-error")
                    .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute(HTML.REF, component.resolveRef(), null);
        writer.writeAttribute(Attrs.CLASS, styleClass, "styleClass");

        final String inlineStyle = buildContainerStyle(component);
        if (LangUtils.isNotBlank(inlineStyle)) {
            writer.writeAttribute(Attrs.STYLE, inlineStyle, Attrs.STYLE);
        }

        encodeHiddenInput(context, component, clientId);

        writer.startElement("div", null);
        writer.writeAttribute("id", clientId + Whiteboard.CANVAS_SUFFIX, null);
        writer.writeAttribute(Attrs.CLASS, Whiteboard.CANVAS_CLASS, null);
        writer.endElement("div");

        writer.endElement("div");
    }

    protected void encodeHiddenInput(final FacesContext context, final Whiteboard component, final String clientId) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String inputId = clientId + Whiteboard.INPUT_SUFFIX;

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-hidden-accessible", null);

        writer.startElement("textarea", null);
        writer.writeAttribute("id", inputId, null);
        writer.writeAttribute("name", inputId, null);
        writer.writeAttribute("autocomplete", "off", null);
        if (component.isReadonly()) {
            writer.writeAttribute("readonly", "readonly", null);
        }
        if (component.isDisabled()) {
            writer.writeAttribute("disabled", "disabled", null);
        }

        final String valueToRender = ComponentUtils.getValueToRender(context, component);
        if (valueToRender != null) {
            writer.writeText(valueToRender, "value");
        }

        writer.endElement("textarea");
        writer.endElement("div");
    }

    protected void encodeScript(final FacesContext context, final Whiteboard component) throws IOException {
        final ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        final Locale locale = component.calculateLocale(context);

        wb.init("ExtWhiteboard", component)
                    .attr("theme", component.getTheme(), "auto")
                    .attr("locale", locale != null ? locale.toString() : null)
                    .attr("readOnly", component.isReadonly(), false)
                    .attr("disabled", component.isDisabled(), false)
                    .attr("zenMode", component.isZenMode(), false)
                    .attr("gridMode", component.isGridMode(), false)
                    .attr("name", component.getName())
                    .attr("debounce", component.getDebounce(), 300)
                    .attr("showWelcomeScreen", component.isShowWelcomeScreen(), false)
                    .attr("showMainMenu", component.isShowMainMenu(), true)
                    .attr("allowExport", component.isAllowExport(), true)
                    .attr("allowLoadScene", component.isAllowLoadScene(), true)
                    .attr("allowClearCanvas", component.isAllowClearCanvas(), true)
                    .attr("allowToggleTheme", component.isAllowToggleTheme(), true)
                    .attr("allowChangeBackgroundColor", component.isAllowChangeBackgroundColor(), true)
                    .attr("autoFocus", component.isAutoFocus(), false)
                    .attr("detectScroll", component.isDetectScroll(), true)
                    .attr("handleKeyboardGlobally", component.isHandleKeyboardGlobally(), false)
                    .attr("assetPath", component.getAssetPath())
                    .nativeAttr("extender", component.getExtender());

        encodeClientBehaviors(context, component);
        wb.finish();
    }

    protected String buildContainerStyle(final Whiteboard component) {
        final StringBuilder sb = new StringBuilder();
        if (LangUtils.isNotBlank(component.getWidth())) {
            sb.append("width:").append(component.getWidth()).append(';');
        }
        if (LangUtils.isNotBlank(component.getHeight())) {
            sb.append("height:").append(component.getHeight()).append(';');
        }
        if (LangUtils.isNotBlank(component.getStyle())) {
            sb.append(component.getStyle());
        }
        return sb.toString();
    }

    @Override
    public Object getConvertedValue(final FacesContext context, final UIComponent component, final Object submittedValue) {
        final Whiteboard whiteboard = (Whiteboard) component;
        final String value = (String) submittedValue;
        final Converter<?> converter = ComponentUtils.getConverter(context, whiteboard);

        if (converter != null) {
            return converter.getAsObject(context, whiteboard, value);
        }

        return value;
    }
}
