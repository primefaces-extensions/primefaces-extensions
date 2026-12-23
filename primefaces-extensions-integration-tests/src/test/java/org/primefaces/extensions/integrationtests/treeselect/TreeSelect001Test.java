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
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.TreeSelect;

class TreeSelect001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("TreeSelect: single selection, ajax select, submit, and clear")
    void singleSelectionAndClear(final Page page) {
        final TreeSelect single = page.single;
        assertEquals("Select Item", single.getLabel());
        assertFalse(single.isPanelVisible());
        assertFalse(single.isClearIconVisible());

        single.clickTrigger();
        PrimeSelenium.waitGui().until(driver -> single.isPanelVisible());

        single.toggleNode("Documents");
        assertTrue(single.isNodeExpanded("Documents"));

        single.toggleNode("Work");
        assertTrue(single.isNodeExpanded("Work"));

        single.selectNode("Resume.doc");
        PrimeSelenium.waitGui().until(driver -> !single.isPanelVisible());
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class).until(driver -> "1".equals(page.selectCountOutput.getText()));

        assertEquals("Resume.doc", single.getLabel());
        assertEquals("select:Resume.doc", page.eventOutput.getText());
        assertEquals("1", page.selectCountOutput.getText());
        assertTrue(single.isClearIconVisible());

        PrimeSelenium.guardAjax(page.submitButton).click();
        assertEquals("Resume.doc", page.submittedOutput.getText());

        single.clickClear();
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class).until(driver -> "1".equals(page.clearCountOutput.getText()));
        assertEquals("Select Item", single.getLabel());
        assertEquals("clear", page.eventOutput.getText());
        assertEquals("1", page.clearCountOutput.getText());
        assertFalse(single.isClearIconVisible());

        PrimeSelenium.guardAjax(page.submitButton).click();
        assertEquals("NONE", page.submittedOutput.getText());
    }

    @Test
    @Order(2)
    @DisplayName("TreeSelect: disabled component does not open")
    void disabledDoesNotOpen(final Page page) {
        final TreeSelect disabled = page.disabled;
        assertTrue(disabled.isDisabled());
        PrimeSelenium.executeScript("PF('disabledRef').show();");
        assertFalse(disabled.isPanelVisible());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:single")
        TreeSelect single;

        @FindBy(id = "form:disabled")
        TreeSelect disabled;

        @FindBy(id = "form:submitButton")
        CommandButton submitButton;

        @FindBy(id = "form:eventOutput")
        WebElement eventOutput;

        @FindBy(id = "form:selectCountOutput")
        WebElement selectCountOutput;

        @FindBy(id = "form:clearCountOutput")
        WebElement clearCountOutput;

        @FindBy(id = "form:submittedOutput")
        WebElement submittedOutput;

        @Override
        public String getLocation() {
            return "treeselect/treeselect001.xhtml";
        }
    }
}
