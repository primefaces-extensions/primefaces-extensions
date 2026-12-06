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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.Whiteboard;
import org.primefaces.selenium.component.model.Severity;

public class Whiteboard001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Whiteboard: renders Excalidraw canvas with initial scene and fires initialize")
    void render(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();

        assertTrue(wb.isReady());
        assertTrue(wb.getExcalidrawContainer().isDisplayed());
        assertEquals(1, wb.getElementsCount());
        assertEquals("light", wb.getTheme());
        assertFalse(wb.isDisabled());
        assertFalse(wb.isViewMode());
        PrimeSelenium.waitGui().until(driver -> !"0".equals(page.initCount.getText()));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Whiteboard: adding an element updates hidden input and submits to server")
    void addElementAndSubmit(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();

        wb.addRectangle("rect-added", 260, 80, 120, 70);

        PrimeSelenium.waitGui().until(driver -> wb.getElementsCount() == 2);
        PrimeSelenium.waitGui().until(driver -> wb.getInputValue().contains("rect-added"));

        PrimeSelenium.guardAjax(page.submit).click();

        assertEquals("2", page.elementCount.getText());
        final Messages messages = page.messages;
        assertEquals(1, messages.getMessagesBySeverity(Severity.INFO).size());
        assertTrue(messages.getMessage(0).getSummary().contains("Submitted"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Whiteboard: ajax change behavior fires and updates server model")
    void ajaxChange(final Page page) {
        final Whiteboard wb = page.ajax;
        wb.waitForReady();
        assertEquals("0", page.changeCount.getText());

        wb.addRectangle("rect-ajax", 240, 60, 110, 60);

        PrimeSelenium.waitGui().until(driver -> "2".equals(page.ajaxElementCount.getText()));
        assertNotEquals("0", page.changeCount.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Whiteboard: setTheme switches between dark and light dynamically")
    void switchTheme(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();

        wb.setTheme("dark");
        PrimeSelenium.waitGui().until(driver -> "dark".equals(wb.getTheme()));

        wb.setTheme("light");
        PrimeSelenium.waitGui().until(driver -> "light".equals(wb.getTheme()));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("Whiteboard: exportToSvg and exportToDataUrl produce valid outputs")
    void exportOutputs(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();

        final String svg = wb.exportToSvgMarkup();
        assertNotNull(svg);
        assertTrue(svg.startsWith("<svg"), svg);

        final String png = wb.exportToPngDataUrl();
        assertNotNull(png);
        assertTrue(png.startsWith("data:image/png;base64,"), png);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("Whiteboard: clear empties the canvas and syncs hidden input")
    void clear(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();
        assertTrue(wb.getElementsCount() > 0);

        page.clear.click();

        PrimeSelenium.waitGui().until(driver -> wb.getElementsCount() == 0);
        assertFalse(wb.getInputValue().contains("rect-initial"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(7)
    @DisplayName("Whiteboard: disable and enable widget methods toggle state")
    void disableEnable(final Page page) {
        final Whiteboard wb = page.basic;
        wb.waitForReady();
        assertFalse(wb.isDisabled());

        page.disable.click();
        assertTrue(wb.isDisabled());
        PrimeSelenium.waitGui().until(driver -> wb.isViewMode());

        page.enable.click();
        assertFalse(wb.isDisabled());
        PrimeSelenium.waitGui().until(driver -> !wb.isViewMode());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        Whiteboard basic;

        @FindBy(id = "form:ajax")
        Whiteboard ajax;

        @FindBy(id = "form:elementCount")
        WebElement elementCount;

        @FindBy(id = "form:initCount")
        WebElement initCount;

        @FindBy(id = "form:ajaxElementCount")
        WebElement ajaxElementCount;

        @FindBy(id = "form:changeCount")
        WebElement changeCount;

        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:submitButton")
        CommandButton submit;

        @FindBy(id = "form:clearButton")
        CommandButton clear;

        @FindBy(id = "form:disableButton")
        CommandButton disable;

        @FindBy(id = "form:enableButton")
        CommandButton enable;

        @Override
        public String getLocation() {
            return "whiteboard/whiteboard001.xhtml";
        }
    }
}
