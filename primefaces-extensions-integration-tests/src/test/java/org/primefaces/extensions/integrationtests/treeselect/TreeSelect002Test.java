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

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.TreeSelect;

class TreeSelect002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("TreeSelect: multiple selection with chip display and chip removal")
    void multipleSelectionChips(final Page page) {
        final TreeSelect multiple = page.multiple;
        multiple.show();
        multiple.selectNode("Documents");
        multiple.selectNode("Events");
        assertTrue(multiple.isPanelVisible());
        assertEquals(List.of("Documents", "Events"), multiple.getChips());

        multiple.hide();
        multiple.removeChip("Documents");
        assertEquals(List.of("Events"), multiple.getChips());

        PrimeSelenium.guardAjax(page.submitMultiple).click();
        assertEquals("Events", page.submittedMultipleOutput.getText());
    }

    @Test
    @Order(2)
    @DisplayName("TreeSelect: checkbox propagation and indeterminate state")
    void checkboxPropagationAndIndeterminate(final Page page) {
        final TreeSelect checkbox = page.checkbox;
        checkbox.show();
        checkbox.toggleNode("Documents");
        checkbox.selectNode("Documents");

        assertTrue(checkbox.isNodeSelected("Documents"));
        assertTrue(checkbox.isNodeSelected("Expenses.doc"));
        assertTrue(checkbox.isNodeSelected("Resume.doc"));
        assertEquals(List.of("Documents", "Expenses.doc", "Resume.doc"), checkbox.getChips());

        checkbox.selectNode("Expenses.doc");
        assertFalse(checkbox.isNodeSelected("Expenses.doc"));
        assertTrue(checkbox.isNodeSelected("Resume.doc"));
        assertTrue(checkbox.isNodeIndeterminate("Documents"));
        assertEquals(List.of("Resume.doc"), checkbox.getChips());

        checkbox.hide();
        PrimeSelenium.guardAjax(page.submitCheckbox).click();
        assertEquals("Resume.doc", page.submittedCheckboxOutput.getText());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:multiple")
        TreeSelect multiple;

        @FindBy(id = "form:checkbox")
        TreeSelect checkbox;

        @FindBy(id = "form:submitMultiple")
        CommandButton submitMultiple;

        @FindBy(id = "form:submitCheckbox")
        CommandButton submitCheckbox;

        @FindBy(id = "form:submittedMultipleOutput")
        WebElement submittedMultipleOutput;

        @FindBy(id = "form:submittedCheckboxOutput")
        WebElement submittedCheckboxOutput;

        @Override
        public String getLocation() {
            return "treeselect/treeselect002.xhtml";
        }
    }
}
