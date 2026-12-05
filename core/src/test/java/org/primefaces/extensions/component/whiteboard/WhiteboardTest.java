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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WhiteboardTest {

    @Test
    void defaultsMatchComponentSpec() {
        final Whiteboard whiteboard = new Whiteboard();

        assertEquals(Whiteboard.COMPONENT_FAMILY, whiteboard.getFamily());
        assertEquals(Whiteboard.DEFAULT_RENDERER, whiteboard.getRendererType());
        assertEquals("100%", whiteboard.getWidth());
        assertEquals("600px", whiteboard.getHeight());
        assertEquals("auto", whiteboard.getTheme());
        assertEquals(300, whiteboard.getDebounce());
        assertFalse(whiteboard.isReadonly());
        assertFalse(whiteboard.isDisabled());
        assertFalse(whiteboard.isZenMode());
        assertFalse(whiteboard.isGridMode());
        assertFalse(whiteboard.isShowWelcomeScreen());
        assertTrue(whiteboard.isShowMainMenu());
        assertTrue(whiteboard.isAllowExport());
        assertTrue(whiteboard.isAllowLoadScene());
        assertTrue(whiteboard.isAllowClearCanvas());
        assertTrue(whiteboard.isAllowToggleTheme());
        assertTrue(whiteboard.isAllowChangeBackgroundColor());
        assertFalse(whiteboard.isAutoFocus());
        assertTrue(whiteboard.isDetectScroll());
        assertFalse(whiteboard.isHandleKeyboardGlobally());
        assertNull(whiteboard.getAssetPath());
        assertNull(whiteboard.getExtender());
    }

    @Test
    void buildContainerStyleCombinesDimensionsAndCustomStyle() {
        final Whiteboard whiteboard = new Whiteboard();
        whiteboard.setWidth("800px");
        whiteboard.setHeight("500px");
        whiteboard.setStyle("border:none;");

        final WhiteboardRenderer renderer = new WhiteboardRenderer();
        assertEquals("width:800px;height:500px;border:none;", renderer.buildContainerStyle(whiteboard));
    }

    @Test
    void defaultBehaviorEventIsChange() {
        final Whiteboard whiteboard = new Whiteboard();

        assertEquals("change", whiteboard.getDefaultEventName());
        assertTrue(whiteboard.getEventNames().contains("change"));
        assertTrue(whiteboard.getEventNames().contains("initialize"));
        assertTrue(whiteboard.getEventNames().contains("pointerDown"));
        assertTrue(whiteboard.getEventNames().contains("pointerUp"));
    }
}
