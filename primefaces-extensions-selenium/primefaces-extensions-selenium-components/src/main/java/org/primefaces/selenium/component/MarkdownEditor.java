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

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:markdownEditor}.
 */
public abstract class MarkdownEditor extends AbstractComponent {

    public boolean isEditorReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return !!(" + getClientComponentScript() + " && " + getClientComponentScript() + ".editor);"));
    }

    public void waitForEditor() {
        PrimeSelenium.waitGui().until(driver -> isEditorReady());
    }

    /**
     * Resolved via the widget instead of a global CSS lookup so several editors per page do not clash.
     */
    public WebElement getCodeMirror() {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".editor.codemirror.getWrapperElement();");
    }

    public WebElement getEditorContainer() {
        return getCodeMirror().findElement(By.xpath("ancestor::div[contains(@class,'EasyMDEContainer')][1]"));
    }

    public WebElement getToolbar() {
        return getEditorContainer().findElement(By.className("editor-toolbar"));
    }

    public WebElement getToolbarButton(String name) {
        return getToolbar().findElement(By.cssSelector("button." + name));
    }

    public boolean hasToolbarButton(String name) {
        return !getToolbar().findElements(By.cssSelector("button." + name)).isEmpty();
    }

    public void clickToolbarButton(String name) {
        getToolbarButton(name).click();
    }

    public boolean isToolbarVisible() {
        return !getEditorContainer().findElements(By.className("editor-toolbar")).isEmpty();
    }

    public boolean isPreviewActive() {
        return !getEditorContainer().findElements(By.cssSelector(".editor-preview-active, .editor-preview-active-side")).isEmpty();
    }

    public boolean isSideBySideActive() {
        return !getEditorContainer().findElements(By.className("editor-preview-active-side")).isEmpty();
    }

    public boolean isFullscreenActive() {
        waitForEditor();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".editor.isFullscreenActive();"));
    }

    public void toggleFullScreen() {
        waitForEditor();
        PrimeSelenium.executeScript(getClientComponentScript() + ".toggleFullScreen();");
    }

    /**
     * The markdown source held by the editor.
     */
    public String getValue() {
        waitForEditor();
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".getValue();");
    }

    /**
     * The value of the underlying textarea, i.e. what is submitted to the server.
     */
    public String getInputValue() {
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".jq.val();");
    }

    public String getPlaceholder() {
        return getCodeMirror().findElement(By.className("CodeMirror-placeholder")).getText();
    }

    public void focus() {
        new Actions(PrimeSelenium.getWebDriver()).click(getCodeMirror().findElement(By.className("CodeMirror-lines"))).perform();
    }

    /**
     * Types like a user and waits until the text is synced to the textarea.
     */
    public void type(String text) {
        focus();
        new Actions(PrimeSelenium.getWebDriver()).sendKeys(text).perform();
        PrimeSelenium.waitGui().until(driver -> getInputValue().contains(text));
    }

    public void setText(String text) {
        clear();
        type(text);
    }

    public void clear() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".clear();");
    }

    public void disable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".disable();");
    }

    public void enable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".enable();");
    }

    public boolean isDisabled() {
        return getRoot().getAttribute("disabled") != null;
    }
}
