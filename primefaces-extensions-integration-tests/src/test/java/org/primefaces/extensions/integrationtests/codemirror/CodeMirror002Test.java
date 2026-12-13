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
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CodeMirror;
import org.primefaces.selenium.component.CommandButton;

public class CodeMirror002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("CodeMirror: server-side completion shows the suggestions for the token at the cursor")
    void completion(Page page) {
        CodeMirror editor = page.editor;
        editor.setCursorToEnd();

        editor.complete();

        PrimeSelenium.waitGui().until(driver -> editor.isHintVisible());
        assertEquals(2, editor.getHints().size());
        assertEquals("abAlpha", editor.getHints().get(0).getText());
        assertEquals("abBeta", editor.getHints().get(1).getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("CodeMirror: completion request passes the token to the server")
    void completionToken(Page page) {
        page.editor.setCursorToEnd();
        page.editor.complete();
        PrimeSelenium.waitGui().until(driver -> page.editor.isHintVisible());

        PrimeSelenium.guardAjax(page.refresh).click();

        assertEquals("ab", page.token.getText());
    }

    @Test
    @Order(3)
    @DisplayName("CodeMirror: picking a suggestion replaces the token")
    void pickSuggestion(Page page) {
        CodeMirror editor = page.editor;
        editor.setCursorToEnd();
        editor.complete();
        PrimeSelenium.waitGui().until(driver -> editor.isHintVisible());

        editor.getHints().get(1).click();

        PrimeSelenium.waitGui().until(driver -> "abBeta".equals(editor.getValue()));
        assertEquals("abBeta", editor.getInputValue());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:editor")
        CodeMirror editor;

        @FindBy(id = "form:token")
        WebElement token;

        @FindBy(id = "form:refresh")
        CommandButton refresh;

        @Override
        public String getLocation() {
            return "codemirror/codeMirror002.xhtml";
        }
    }
}
