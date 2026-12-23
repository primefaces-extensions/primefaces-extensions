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
package org.primefaces.extensions.integrationtests.treeselect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.TreeSelect;

class TreeSelect003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("TreeSelect: lenient filter, empty message, Escape close, and resetFilterOnHide")
    void lenientFilterAndResetOnHide(final Page page) {
        final TreeSelect lenient = page.filterLenient;
        lenient.show();
        lenient.filter("Documents");
        assertTrue(lenient.isNodeVisible("Documents"));
        assertTrue(lenient.isNodeVisible("Work"));
        assertFalse(lenient.isNodeVisible("Movies"));
        assertFalse(lenient.isEmptyMessageVisible());

        lenient.filter("no-such-node");
        assertTrue(lenient.isEmptyMessageVisible());

        lenient.getFilterInput().sendKeys(Keys.ESCAPE);
        PrimeSelenium.waitGui().until(driver -> !lenient.isPanelVisible());

        lenient.show();
        assertEquals("", lenient.getFilterInput().getAttribute("value"));
        assertFalse(lenient.isEmptyMessageVisible());
        lenient.hide();
    }

    @Test
    @Order(2)
    @DisplayName("TreeSelect: strict filter hides non-matching children of matching parent")
    void strictFilter(final Page page) {
        final TreeSelect strict = page.filterStrict;
        strict.show();
        strict.filter("Documents");
        assertTrue(strict.isNodeVisible("Documents"));
        assertFalse(strict.isNodeExpanded("Documents"));
        assertFalse(strict.isNodeVisible("Work"));
        strict.hide();
    }

    @Test
    @Order(3)
    @DisplayName("TreeSelect: required validation and client API")
    void requiredValidationAndClientApi(final Page page) {
        final TreeSelect required = page.requiredSelect;

        PrimeSelenium.guardAjax(page.submitRequired).click();
        assertTrue(required.isInvalid());
        assertTrue(page.requiredMessage.getText().contains("Required field"));

        required.show();
        required.expandAll();
        assertTrue(required.isNodeExpanded("Documents"));
        assertTrue(required.isNodeExpanded("Work"));

        required.collapseAll();
        assertFalse(required.isNodeExpanded("Documents"));

        required.expandAll();
        required.selectNode("Meeting");
        PrimeSelenium.waitGui().until(driver -> !required.isPanelVisible());

        PrimeSelenium.guardAjax(page.submitRequired).click();
        assertFalse(required.isInvalid());
        assertEquals("Meeting", page.submittedRequiredOutput.getText());

        required.disable();
        assertTrue(required.isDisabled());
        PrimeSelenium.executeScript("PF('requiredRef').show();");
        assertFalse(required.isPanelVisible());

        required.enable();
        assertFalse(required.isDisabled());
        required.clear();
        assertEquals("Required Select", required.getLabel());
        assertTrue(required.getSelectedKeys().isEmpty());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:filterLenient")
        TreeSelect filterLenient;

        @FindBy(id = "form:filterStrict")
        TreeSelect filterStrict;

        @FindBy(id = "form:requiredSelect")
        TreeSelect requiredSelect;

        @FindBy(id = "form:requiredMessage")
        WebElement requiredMessage;

        @FindBy(id = "form:submitRequired")
        CommandButton submitRequired;

        @FindBy(id = "form:submittedRequiredOutput")
        WebElement submittedRequiredOutput;

        @Override
        public String getLocation() {
            return "treeselect/treeselect003.xhtml";
        }
    }
}
