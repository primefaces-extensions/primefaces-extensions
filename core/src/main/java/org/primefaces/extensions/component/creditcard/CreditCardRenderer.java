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
package org.primefaces.extensions.component.creditcard;

import java.io.IOException;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.InputHolder;
import org.primefaces.expression.SearchExpressionUtils;
import org.primefaces.extensions.util.Attrs;
import org.primefaces.renderkit.CoreRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.EscapeUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

/**
 * Renderer for the {@link CreditCard} component.
 *
 * @author Melloware mellowaredev@gmail.com
 * @since 8.0.1
 */
@FacesRenderer(rendererType = CreditCard.DEFAULT_RENDERER, componentFamily = CreditCard.COMPONENT_FAMILY)
@FacesRendererInfo
public class CreditCardRenderer extends CoreRenderer<CreditCard> {

    @Override
    public void encodeEnd(final FacesContext context, final CreditCard component) throws IOException {
        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void encodeMarkup(final FacesContext context, final CreditCard component) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);
        final String ref = component.resolveRef();
        final String styleClass = CreditCard.STYLE_CLASS;

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute(HTML.REF, ref, null);
        writer.writeAttribute(Attrs.CLASS, styleClass, "styleClass");
        writer.endElement("div");
    }

    protected void encodeScript(final FacesContext context, final CreditCard component) throws IOException {
        final ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init("ExtCreditCard", component);
        wb.attr("width", component.getWidth() != null ? component.getWidth() : 350, 350);
        wb.attr("formatting", component.isFormatting(), true);

        wb.nativeAttr("messages", "{validDate:'" + toJsString(component.getLabelValidDate()) + "',"
                    + "monthYear:'" + toJsString(component.getLabelMonthYear()) + "'}");

        final StringBuilder placeholder = new StringBuilder(1024);
        placeholder.append("{name:'").append(toJsString(component.getPlaceholderName())).append("'");
        if (!LangUtils.isBlank(component.getPlaceholderNumber())) {
            placeholder.append(",number:'").append(toJsString(component.getPlaceholderNumber())).append("'");
        }
        if (!LangUtils.isBlank(component.getPlaceholderExpiry())) {
            placeholder.append(",expiry:'").append(toJsString(component.getPlaceholderExpiry())).append("'");
        }
        if (!LangUtils.isBlank(component.getPlaceholderCvc())) {
            placeholder.append(",cvc:'").append(toJsString(component.getPlaceholderCvc())).append("'");
        }
        placeholder.append("}");
        wb.nativeAttr("placeholders", placeholder.toString());

        wb.attr("forNumber", resolveInputClientId(component, component.getForNumber()), null);
        wb.attr("forName", resolveInputClientId(component, component.getForName()), null);
        wb.attr("forExpiry", resolveInputClientId(component, component.getForExpiry()), null);
        wb.attr("forCvc", resolveInputClientId(component, component.getForCvc()), null);

        wb.finish();
    }

    /**
     * Escapes a label or placeholder for a single-quoted JS string. Card.js inserts these values into its template as HTML (element content and attributes), so
     * they are HTML-escaped first. A literal backslash-n (as typed in XHTML, e.g. "valid\nthru") stays a line break.
     *
     * @param value the label or placeholder, may be null
     * @return the escaped value, empty when null
     */
    protected static String toJsString(final String value) {
        if (value == null) {
            return "";
        }
        return EscapeUtils.forJavaScript(EscapeUtils.forHtml(value.replace("\\n", "\n")));
    }

    /**
     * Resolves a search expression to the client id of the HTML input Card.js must bind to. Components that render their input with a suffixed id (for example
     * p:datePicker or p:inputNumber) expose it through {@link InputHolder}.
     *
     * @param component the credit card component used as the search source
     * @param expression the search expression, may be blank
     * @return the input client id, or null when the expression is blank
     */
    protected String resolveInputClientId(final CreditCard component, final String expression) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }
        final UIComponent target = SearchExpressionUtils.resolveComponent(expression, component);
        if (target instanceof InputHolder) {
            return ((InputHolder) target).getInputClientId();
        }
        return target.getClientId();
    }
}
