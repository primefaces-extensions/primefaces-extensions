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
package org.primefaces.extensions.integrationtests.whiteboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Whiteboard;

public class Whiteboard002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Whiteboard: readonly enables Excalidraw view mode")
    void readonly(final Page page) {
        final Whiteboard wb = page.readonly;
        wb.waitForReady();

        assertEquals(1, wb.getElementsCount());
        assertTrue(wb.isViewMode());
        assertFalse(wb.isDisabled());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Whiteboard: disabled prevents interaction and enables view mode")
    void disabled(final Page page) {
        final Whiteboard wb = page.disabled;
        wb.waitForReady();

        assertTrue(wb.isDisabled());
        assertTrue(wb.isViewMode());
        assertTrue(wb.getRoot().getAttribute("class").contains("p-state-disabled"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Whiteboard: dark theme, zenMode, gridMode, and extender are applied")
    void configuredOptionsAndExtender(final Page page) {
        final Whiteboard wb = page.configured;
        wb.waitForReady();

        assertEquals("dark", wb.getTheme());
        assertTrue(wb.isZenMode());
        assertTrue(wb.isGridMode());
        assertTrue(Boolean.TRUE.equals(PrimeSelenium.executeScript("return window.whiteboardExtenderCalled === true;")));
        assertEquals("extender-diagram", PrimeSelenium.executeScript(
                    "return PF('configuredWidget').getAPI().getName();"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Whiteboard: deferred rendering mounts cleanly when dialog opens")
    void deferredInsideDialog(final Page page) {
        final Whiteboard wb = page.dialogWb;
        assertFalse(wb.isReady());

        page.openDialog.click();
        wb.waitForReady();

        assertTrue(wb.isReady());
        assertTrue(wb.getExcalidrawContainer().isDisplayed());
        assertEquals(1, wb.getElementsCount());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:readonly")
        Whiteboard readonly;

        @FindBy(id = "form:disabled")
        Whiteboard disabled;

        @FindBy(id = "form:configured")
        Whiteboard configured;

        @FindBy(id = "form:openDialogButton")
        CommandButton openDialog;

        @FindBy(id = "form:dialogWb")
        Whiteboard dialogWb;

        @Override
        public String getLocation() {
            return "whiteboard/whiteboard002.xhtml";
        }
    }
}
