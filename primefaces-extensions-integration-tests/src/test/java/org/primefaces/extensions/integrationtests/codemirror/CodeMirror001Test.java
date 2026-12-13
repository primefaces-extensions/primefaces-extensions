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
package org.primefaces.extensions.integrationtests.codemirror;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CodeMirror;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.model.Severity;

public class CodeMirror001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("CodeMirror: renders editor with initial value")
    void render(Page page) {
        CodeMirror editor = page.basic;
        editor.waitForEditor();

        assertTrue(editor.getEditorContainer().isDisplayed());
        assertEquals("var a = 1;", editor.getValue());
        assertEquals("javascript", editor.getOption("mode"));
        assertFalse(editor.hasLineNumbers());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("CodeMirror: configuration attributes are applied to the editor")
    void options(Page page) {
        CodeMirror editor = page.options;
        editor.waitForEditor();

        assertTrue(editor.hasLineNumbers());
        assertEquals("5", editor.getFirstLineNumber());
        assertEquals(2L, editor.getOption("tabSize"));
        assertEquals(Boolean.FALSE, editor.getOption("indentWithTabs"));
        assertEquals(Boolean.TRUE, editor.getOption("lineWrapping"));
    }

    @Test
    @Order(3)
    @DisplayName("CodeMirror: typing is synced to the textarea")
    void typing(Page page) {
        CodeMirror editor = page.basic;
        editor.setValue("let b = 2;");

        assertEquals("let b = 2;", editor.getValue());
        assertEquals("let b = 2;", editor.getInputValue());
    }

    @Test
    @Order(4)
    @DisplayName("CodeMirror: submit sends typed content to the server")
    void submit(Page page) {
        page.basic.setValue("saved();");

        PrimeSelenium.guardAjax(page.submit).click();

        assertEquals("saved();", page.output.getText());
        Messages messages = page.messages;
        assertEquals(1, messages.getMessagesBySeverity(Severity.INFO).size());
        assertTrue(messages.getMessage(0).getSummary().contains("Submitted"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("CodeMirror: ajax change behavior is fired and updates the model")
    void ajaxChange(Page page) {
        assertEquals("0", page.changeCount.getText());

        page.ajax.setValue("changed");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class).until(driver -> "changed".equals(page.ajaxOutput.getText()));
        assertNotEquals("0", page.changeCount.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("CodeMirror: readonly editor rejects input")
    void readonly(Page page) {
        CodeMirror editor = page.readonly;
        editor.waitForEditor();

        assertTrue(editor.isReadOnly());
        assertFalse(page.basic.isReadOnly());

        editor.type("more");
        assertEquals("locked", editor.getValue());
    }

    @Test
    @Order(7)
    @DisplayName("CodeMirror: mode is re-applied after an ajax update")
    void modeAfterAjaxUpdate(Page page) {
        CodeMirror editor = page.modeEditor;
        assertEquals("javascript", editor.getOption("mode"));

        PrimeSelenium.guardAjax(page.changeMode).click();

        editor.waitForEditor();
        assertEquals("xml", editor.getOption("mode"));
        assertEquals(1, PrimeSelenium.getWebDriver().findElements(By.cssSelector("#form\\:modeEditor + .CodeMirror")).size());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        CodeMirror basic;

        @FindBy(id = "form:options")
        CodeMirror options;

        @FindBy(id = "form:readonly")
        CodeMirror readonly;

        @FindBy(id = "form:ajax")
        CodeMirror ajax;

        @FindBy(id = "form:modeEditor")
        CodeMirror modeEditor;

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

        @FindBy(id = "form:modeButton")
        CommandButton changeMode;

        @Override
        public String getLocation() {
            return "codemirror/codeMirror001.xhtml";
        }
    }
}
