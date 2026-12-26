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
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CodeMirror;
import org.primefaces.selenium.component.CommandButton;

public class CodeMirror003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("CodeMirror: raw textarea is hidden before initial editor creation")
    void textareaHiddenBeforeInit(Page page) {
        CodeMirror editor = page.basic;
        editor.waitForEditor();

        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].hasEditor;"));
        assertEquals("hidden", PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].visibility;"));
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].jqVisible;"));

        assertTrue(editor.isEditorReady());
        assertTrue(editor.getEditorContainer().isDisplayed());
        assertEquals("var a = 1;", editor.getValue());
        assertEquals("none", PrimeSelenium.executeScript(
                    "return window.getComputedStyle(document.getElementById('form:basic')).display;"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("CodeMirror: raw textarea is hidden before AJAX re-initialization")
    void textareaHiddenBeforeAjaxReinit(Page page) {
        CodeMirror editor = page.basic;
        editor.waitForEditor();

        PrimeSelenium.executeScript("delete window.codeMirrorPreInit['form:basic'];");
        PrimeSelenium.guardAjax(page.updateButton).click();
        editor.waitForEditor();

        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].hasEditor;"));
        assertEquals("hidden", PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].visibility;"));
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:basic'].jqVisible;"));

        assertTrue(editor.isEditorReady());
        assertTrue(editor.getEditorContainer().isDisplayed());
        assertEquals("var a = 1;", editor.getValue());
        assertEquals("none", PrimeSelenium.executeScript(
                    "return window.getComputedStyle(document.getElementById('form:basic')).display;"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("CodeMirror: deferred rendering inside dialog works with hidden textarea")
    void deferredInsideDialog(Page page) {
        CodeMirror dialogEditor = page.dialogEditor;
        assertFalse(dialogEditor.isEditorReady());

        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:dialogEditor'].hasEditor;"));
        assertEquals("hidden", PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:dialogEditor'].visibility;"));
        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript(
                    "return window.codeMirrorPreInit['form:dialogEditor'].jqVisible;"));

        page.openDialog.click();
        dialogEditor.waitForEditor();

        assertTrue(dialogEditor.isEditorReady());
        assertTrue(dialogEditor.getEditorContainer().isDisplayed());
        assertEquals("initial", dialogEditor.getValue());
        assertEquals("none", PrimeSelenium.executeScript(
                    "return window.getComputedStyle(document.getElementById('form:dialogEditor')).display;"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        CodeMirror basic;

        @FindBy(id = "form:updateButton")
        CommandButton updateButton;

        @FindBy(id = "form:openDialogButton")
        CommandButton openDialog;

        @FindBy(id = "form:dialogEditor")
        CodeMirror dialogEditor;

        @Override
        public String getLocation() {
            return "codemirror/codeMirror003.xhtml";
        }
    }
}
