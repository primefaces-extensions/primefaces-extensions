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

import java.util.Locale;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.context.FacesContext;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.extensions.util.Constants;
import org.primefaces.util.LocaleUtils;

/**
 * <code>Whiteboard</code> interactive drawing component powered by Excalidraw.
 */
@FacesComponent(value = Whiteboard.COMPONENT_TYPE, namespace = Whiteboard.COMPONENT_FAMILY)
@FacesComponentInfo(name = "whiteboard",
            description = "Whiteboard is an interactive hand-drawn style diagramming and sketching component based on Excalidraw.")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = Constants.LIBRARY, name = "primefaces-extensions.js")
@ResourceDependency(library = Constants.LIBRARY, name = "whiteboard/whiteboard.css")
@ResourceDependency(library = Constants.LIBRARY, name = "whiteboard/whiteboard.js")
public class Whiteboard extends WhiteboardBaseImpl {

    public static final String CONTAINER_CLASS = "p-whiteboard";
    public static final String CANVAS_CLASS = "p-whiteboard-canvas";
    public static final String INPUT_SUFFIX = "_input";
    public static final String CANVAS_SUFFIX = "_canvas";

    private Locale appropriateLocale;

    @Override
    public String getInputClientId() {
        return getClientId(getFacesContext()) + INPUT_SUFFIX;
    }

    @Override
    public String getValidatableInputClientId() {
        return getInputClientId();
    }

    public Locale calculateLocale(final FacesContext context) {
        if (appropriateLocale == null) {
            appropriateLocale = LocaleUtils.resolveLocale(context, getLocale(), getClientId(context));
        }
        return appropriateLocale;
    }

    @Override
    public Object saveState(final FacesContext context) {
        appropriateLocale = null;
        return super.saveState(context);
    }
}
