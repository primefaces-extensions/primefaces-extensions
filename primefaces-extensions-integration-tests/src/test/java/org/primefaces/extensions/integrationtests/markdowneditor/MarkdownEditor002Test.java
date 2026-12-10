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
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.MarkdownEditor;

public class MarkdownEditor002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("MarkdownEditor: custom toolbar only renders the configured buttons")
    void customToolbar(Page page) {
        MarkdownEditor editor = page.toolbar;

        assertTrue(editor.hasToolbarButton("bold"));
        assertTrue(editor.hasToolbarButton("italic"));
        assertFalse(editor.hasToolbarButton("heading-1"));
        assertFalse(editor.hasToolbarButton("preview"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("MarkdownEditor: toolbar=false hides the toolbar")
    void noToolbar(Page page) {
        MarkdownEditor editor = page.noToolbar;
        editor.waitForEditor();

        assertFalse(editor.isToolbarVisible());
        assertTrue(page.basic.isToolbarVisible());
    }

    @Test
    @Order(3)
    @DisplayName("MarkdownEditor: preview mode renders the markdown as HTML")
    void previewMode(Page page) {
        MarkdownEditor editor = page.preview;
        editor.waitForEditor();

        assertTrue(editor.isPreviewActive());
        assertFalse(editor.isSideBySideActive());
        WebElement preview = editor.getEditorContainer().findElement(By.className("editor-preview-active"));
        PrimeSelenium.waitGui().until(driver -> preview.getAttribute("innerHTML").contains("<h1"));
        assertEquals("Hello", preview.findElement(By.tagName("h1")).getText());
        assertEquals("bold", preview.findElement(By.tagName("strong")).getText());
    }

    @Test
    @Order(4)
    @DisplayName("MarkdownEditor: side by side mode shows editor and preview")
    void sideBySideMode(Page page) {
        MarkdownEditor editor = page.sidebyside;
        editor.waitForEditor();

        assertTrue(editor.isSideBySideActive());
    }

    @Test
    @Order(5)
    @DisplayName("MarkdownEditor: preview toolbar button toggles preview")
    void togglePreview(Page page) {
        MarkdownEditor editor = page.basic;
        assertFalse(editor.isPreviewActive());

        editor.clickToolbarButton("preview");
        assertTrue(editor.isPreviewActive());

        editor.clickToolbarButton("preview");
        assertFalse(editor.isPreviewActive());
    }

    @Test
    @Order(6)
    @DisplayName("MarkdownEditor: unsafe HTML is sanitized on the server")
    void sanitizesUnsafeContent(Page page) {
        MarkdownEditor editor = page.unsafe;
        editor.setText("Safe<script>window.markdownXss = true;</script>");

        PrimeSelenium.guardAjax(page.unsafeButton).click();

        assertEquals("Safe", page.unsafeOutput.getText());
        assertNull(PrimeSelenium.executeScript("return window.markdownXss;"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        MarkdownEditor basic;

        @FindBy(id = "form:toolbar")
        MarkdownEditor toolbar;

        @FindBy(id = "form:noToolbar")
        MarkdownEditor noToolbar;

        @FindBy(id = "form:preview")
        MarkdownEditor preview;

        @FindBy(id = "form:sidebyside")
        MarkdownEditor sidebyside;

        @FindBy(id = "form:unsafe")
        MarkdownEditor unsafe;

        @FindBy(id = "form:unsafeOutput")
        WebElement unsafeOutput;

        @FindBy(id = "form:unsafeButton")
        CommandButton unsafeButton;

        @Override
        public String getLocation() {
            return "markdowneditor/markdownEditor002.xhtml";
        }
    }
}
