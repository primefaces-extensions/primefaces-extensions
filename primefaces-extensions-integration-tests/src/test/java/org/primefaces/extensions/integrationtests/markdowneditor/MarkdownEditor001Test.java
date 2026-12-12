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
package org.primefaces.extensions.integrationtests.markdowneditor;

import static org.junit.jupiter.api.Assertions.*;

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
import org.primefaces.selenium.component.MarkdownEditor;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.model.Severity;

public class MarkdownEditor001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("MarkdownEditor: renders editor with initial value")
    void render(Page page) {
        MarkdownEditor editor = page.basic;
        editor.waitForEditor();

        assertTrue(editor.getEditorContainer().isDisplayed());
        assertTrue(editor.getToolbar().isDisplayed());
        assertEquals("# Hello\n\nSome **bold** text", editor.getValue());
        assertEquals(editor.getValue(), editor.getInputValue());
        assertFalse(editor.isDisabled());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("MarkdownEditor: typing updates the editor and the underlying textarea")
    void typeText(Page page) {
        MarkdownEditor editor = page.basic;

        editor.setText("Typed by Selenium");

        assertEquals("Typed by Selenium", editor.getValue());
        assertEquals("Typed by Selenium", editor.getInputValue());
    }

    @Test
    @Order(3)
    @DisplayName("MarkdownEditor: toolbar button formats the content")
    void toolbarFormatting(Page page) {
        MarkdownEditor editor = page.basic;
        assertTrue(editor.hasToolbarButton("bold"));

        editor.clear();
        editor.clickToolbarButton("bold");

        PrimeSelenium.waitGui().until(driver -> editor.getValue().contains("****"));
        assertEquals("****", editor.getValue());
    }

    @Test
    @Order(4)
    @DisplayName("MarkdownEditor: clear widget method empties editor and textarea")
    void clear(Page page) {
        MarkdownEditor editor = page.basic;
        assertFalse(editor.getValue().isEmpty());

        page.clear.click();

        assertEquals("", editor.getValue());
        assertEquals("", editor.getInputValue());
        assertEquals("Write markdown", editor.getPlaceholder());
    }

    @Test
    @Order(5)
    @DisplayName("MarkdownEditor: submit sends typed content to the server")
    void submit(Page page) {
        MarkdownEditor editor = page.basic;
        editor.setText("Saved on server");

        PrimeSelenium.guardAjax(page.submit).click();

        assertEquals("Saved on server", page.output.getText());
        Messages messages = page.messages;
        assertEquals(1, messages.getMessagesBySeverity(Severity.INFO).size());
        assertTrue(messages.getMessage(0).getSummary().contains("Submitted"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("MarkdownEditor: ajax change behavior is fired and updates the model")
    void ajaxChange(Page page) {
        MarkdownEditor editor = page.ajax;
        assertEquals("0", page.changeCount.getText());

        editor.setText("Changed via ajax");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "Changed via ajax".equals(page.ajaxOutput.getText()));
        assertNotEquals("0", page.changeCount.getText());
    }

    @Test
    @Order(7)
    @DisplayName("MarkdownEditor: disable and enable widget methods")
    void disableEnable(Page page) {
        MarkdownEditor editor = page.basic;
        assertFalse(editor.isDisabled());

        page.disable.click();
        assertTrue(editor.isDisabled());

        page.enable.click();
        assertFalse(editor.isDisabled());
        editor.setText("Enabled again");
        assertEquals("Enabled again", editor.getValue());
    }

    @Test
    @Order(8)
    @DisplayName("MarkdownEditor: check-list toolbar button toggles checklist and switches list types")
    void checkListToolbarButton(Page page) {
        MarkdownEditor editor = page.basic;
        assertTrue(editor.hasToolbarButton("check-list"));

        editor.setText("Item");
        editor.clickToolbarButton("check-list");
        PrimeSelenium.waitGui().until(driver -> "- [ ] Item".equals(editor.getValue()));

        editor.clickToolbarButton("ordered-list");
        PrimeSelenium.waitGui().until(driver -> "1. Item".equals(editor.getValue()));

        editor.clickToolbarButton("unordered-list");
        PrimeSelenium.waitGui().until(driver -> "* Item".equals(editor.getValue()));

        editor.clickToolbarButton("check-list");
        PrimeSelenium.waitGui().until(driver -> "- [ ] Item".equals(editor.getValue()));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        MarkdownEditor basic;

        @FindBy(id = "form:ajax")
        MarkdownEditor ajax;

        @FindBy(id = "form:output")
        WebElement output;

        @FindBy(id = "form:ajaxOutput")
        WebElement ajaxOutput;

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
            return "markdowneditor/markdownEditor001.xhtml";
        }
    }
}
