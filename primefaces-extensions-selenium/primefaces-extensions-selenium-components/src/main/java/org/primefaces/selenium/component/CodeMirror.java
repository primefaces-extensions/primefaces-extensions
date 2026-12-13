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
package org.primefaces.selenium.component;

import java.util.Collections;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:codeMirror}.
 */
public abstract class CodeMirror extends AbstractComponent {

    private String editorScript() {
        return getClientComponentScript() + ".getCodeMirrorInstance()";
    }

    public boolean isEditorReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return !!(" + getClientComponentScript() + " && " + getClientComponentScript() + ".instance);"));
    }

    public void waitForEditor() {
        PrimeSelenium.waitGui().until(driver -> isEditorReady());
    }

    public WebElement getEditorContainer() {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + editorScript() + ".getWrapperElement();");
    }

    public WebElement getInputField() {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + editorScript() + ".getInputField();");
    }

    public boolean hasLineNumbers() {
        return !getEditorContainer().findElements(By.className("CodeMirror-linenumber")).isEmpty();
    }

    public String getFirstLineNumber() {
        return getEditorContainer().findElement(By.cssSelector(".CodeMirror-code .CodeMirror-linenumber")).getAttribute("textContent");
    }

    /**
     * The value held by the CodeMirror document.
     */
    public String getValue() {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + editorScript() + ".getValue();");
    }

    /**
     * The value of the underlying textarea, i.e. what is submitted to the server.
     */
    public String getInputValue() {
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".jq.val();");
    }

    public Object getOption(String name) {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + editorScript() + ".getOption('" + name + "');");
    }

    public boolean isReadOnly() {
        return Boolean.TRUE.equals(getOption("readOnly"));
    }

    /**
     * Types like a user (select all, then type) and waits until the text is synced to the textarea.
     */
    public void setValue(String text) {
        focusEditor();
        getInputField().sendKeys(Keys.chord(Keys.CONTROL, "a"), text);
        PrimeSelenium.waitGui().until(driver -> text.equals(getInputValue()));
    }

    public void type(String text) {
        focusEditor();
        getInputField().sendKeys(text);
    }

    public void focusEditor() {
        waitForEditor();
        PrimeSelenium.executeScript(editorScript() + ".focus();");
    }

    public void setCursorToEnd() {
        waitForEditor();
        PrimeSelenium.executeScript("var cm = " + editorScript() + "; cm.setCursor({line: cm.lastLine(), ch: 1000000}); cm.focus();");
    }

    public void complete() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".complete();");
    }

    public WebElement getHintPopup() {
        waitForEditor();
        return PrimeSelenium.executeScript(
                    "var c = " + editorScript() + ".state.completionActive; return (c && c.widget && c.widget.hints) || null;");
    }

    public boolean isHintVisible() {
        WebElement popup = getHintPopup();
        return popup != null && popup.isDisplayed();
    }

    public List<WebElement> getHints() {
        WebElement popup = getHintPopup();
        return popup != null ? popup.findElements(By.tagName("li")) : Collections.emptyList();
    }
}
