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
import org.primefaces.selenium.component.Dialog;
import org.primefaces.selenium.component.MarkdownEditor;

public class MarkdownEditor003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("MarkdownEditor: fullscreen toolbar button toggles fullscreen on and off")
    void toggleFullscreenViaToolbar(Page page) {
        MarkdownEditor editor = page.sidebyside;
        editor.waitForEditor();

        assertFalse(editor.isFullscreenActive());

        editor.clickToolbarButton("fullscreen");
        assertTrue(editor.isFullscreenActive());

        editor.clickToolbarButton("fullscreen");
        assertFalse(editor.isFullscreenActive());

        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("MarkdownEditor: widget toggleFullScreen exits and re-enters fullscreen")
    void toggleFullscreen(Page page) {
        MarkdownEditor editor = page.sidebyside;

        editor.clickToolbarButton("fullscreen");
        assertTrue(editor.isFullscreenActive());

        editor.toggleFullScreen();
        assertFalse(editor.isFullscreenActive());

        editor.toggleFullScreen();
        assertTrue(editor.isFullscreenActive());

        editor.toggleFullScreen();
        assertFalse(editor.isFullscreenActive());

        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("MarkdownEditor: PrimeFaces dialog opened in fullscreen stacks above editor and preview resets on exit")
    void overlayStacking(Page page) {
        MarkdownEditor editor = page.sidebyside;
        editor.waitForEditor();

        WebElement preview = editor.getEditorContainer().findElement(By.className("editor-preview-side"));
        int previewZBefore = Integer.parseInt(preview.getCssValue("z-index"));
        assertTrue(previewZBefore < 1000);

        editor.clickToolbarButton("fullscreen");
        assertTrue(editor.isFullscreenActive());

        page.dialog.show();
        int toolbarZ = Integer.parseInt(editor.getToolbar().getCssValue("z-index"));
        int dialogZ = Integer.parseInt(page.dialog.getCssValue("z-index"));
        assertTrue(toolbarZ > 997);
        assertTrue(dialogZ > toolbarZ);
        page.dialog.hide();

        editor.clickToolbarButton("fullscreen");
        assertFalse(editor.isFullscreenActive());

        int previewZAfter = Integer.parseInt(preview.getCssValue("z-index"));
        assertTrue(previewZAfter < 1000);

        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:sidebyside")
        MarkdownEditor sidebyside;

        @FindBy(id = "form:dialog")
        Dialog dialog;

        @Override
        public String getLocation() {
            return "markdowneditor/markdownEditor003.xhtml";
        }
    }
}
