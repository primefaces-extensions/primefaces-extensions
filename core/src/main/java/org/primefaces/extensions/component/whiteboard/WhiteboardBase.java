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

import jakarta.faces.component.UIInput;
import jakarta.faces.component.behavior.ClientBehaviorHolder;
import jakarta.faces.event.AjaxBehaviorEvent;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.InputHolder;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.StyleAware;

/**
 * CDK base class for the {@link Whiteboard} component.
 */
@FacesComponentBase
@FacesBehaviorEvents({
            @FacesBehaviorEvent(name = "change", event = AjaxBehaviorEvent.class, description = "Fires when the whiteboard scene changes.",
                        defaultEvent = true),
            @FacesBehaviorEvent(name = "initialize", event = AjaxBehaviorEvent.class, description = "Fires when the whiteboard is initialized."),
            @FacesBehaviorEvent(name = "pointerDown", event = AjaxBehaviorEvent.class, description = "Fires when the pointer is pressed on the canvas."),
            @FacesBehaviorEvent(name = "pointerUp", event = AjaxBehaviorEvent.class, description = "Fires when the pointer is released on the canvas.")
})
public abstract class WhiteboardBase extends UIInput implements ClientBehaviorHolder, PrimeClientComponent, StyleAware, InputHolder {

    public static final String COMPONENT_TYPE = "org.primefaces.extensions.component.Whiteboard";
    public static final String COMPONENT_FAMILY = "org.primefaces.extensions.component";
    public static final String DEFAULT_RENDERER = "org.primefaces.extensions.component.WhiteboardRenderer";

    public WhiteboardBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Property(description = "Width of the whiteboard container.", defaultValue = "100%")
    public abstract String getWidth();

    @Property(description = "Height of the whiteboard container.", defaultValue = "600px")
    public abstract String getHeight();

    @Property(description = "Theme to use: 'auto', 'light', or 'dark'.", defaultValue = "auto")
    public abstract String getTheme();

    @Property(description = "Locale for the whiteboard UI. Can be a string or java.util.Locale instance.")
    public abstract Object getLocale();

    @Property(description = "Enables view-only mode so users can pan and zoom without editing.", defaultValue = "false")
    public abstract boolean isReadonly();

    @Property(description = "Disables the whiteboard and prevents form submission.", defaultValue = "false")
    public abstract boolean isDisabled();

    @Property(description = "Enables zen mode to minimize surrounding UI chrome.", defaultValue = "false")
    public abstract boolean isZenMode();

    @Property(description = "Displays the background alignment grid on the canvas.", defaultValue = "false")
    public abstract boolean isGridMode();

    @Property(description = "Document name used when exporting from the whiteboard.")
    public abstract String getName();

    @Property(description = "Delay in milliseconds before firing the ajax change event after edits.", defaultValue = "300")
    public abstract int getDebounce();

    @Property(description = "Whether to show the welcome screen when the canvas is empty.", defaultValue = "false")
    public abstract boolean isShowWelcomeScreen();

    @Property(description = "Whether to display the top-left main menu.", defaultValue = "true")
    public abstract boolean isShowMainMenu();

    @Property(description = "Whether export actions are enabled in the whiteboard menu.", defaultValue = "true")
    public abstract boolean isAllowExport();

    @Property(description = "Whether loading a scene file from disk is enabled.", defaultValue = "true")
    public abstract boolean isAllowLoadScene();

    @Property(description = "Whether the clear canvas action is enabled.", defaultValue = "true")
    public abstract boolean isAllowClearCanvas();

    @Property(description = "Whether toggling light/dark theme is enabled in the menu.", defaultValue = "true")
    public abstract boolean isAllowToggleTheme();

    @Property(description = "Whether changing the canvas background color is enabled.", defaultValue = "true")
    public abstract boolean isAllowChangeBackgroundColor();

    @Property(description = "Whether the whiteboard automatically receives focus when mounted.", defaultValue = "false")
    public abstract boolean isAutoFocus();

    @Property(description = "Whether the whiteboard detects page scroll offsets.", defaultValue = "true")
    public abstract boolean isDetectScroll();

    @Property(description = "Whether keyboard shortcuts are handled globally on the document.", defaultValue = "false")
    public abstract boolean isHandleKeyboardGlobally();

    @Property(description = "Optional base URL assigned to EXCALIDRAW_ASSET_PATH for externally hosted fonts or assets.")
    public abstract String getAssetPath();

    @Property(description = "Name of a JavaScript function to customize the widget and Excalidraw configuration.")
    public abstract String getExtender();
}
