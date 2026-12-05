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
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:whiteboard}.
 */
public abstract class Whiteboard extends AbstractComponent {

    public boolean isReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "var w = " + getClientComponentScript() + "; return !!(w && w.isReady && w.isReady());"));
    }

    public void waitForReady() {
        PrimeSelenium.waitGui().until(driver -> isReady());
    }

    public WebElement getCanvasContainer() {
        return getRoot().findElement(By.className("p-whiteboard-canvas"));
    }

    public WebElement getExcalidrawContainer() {
        waitForReady();
        return getCanvasContainer().findElement(By.cssSelector(".excalidraw"));
    }

    public String getInputValue() {
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".input.val();");
    }

    public String getSceneJSON() {
        waitForReady();
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".getSceneJSON();");
    }

    public int getElementsCount() {
        waitForReady();
        final Number count = PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".getElements().length;");
        return count != null ? count.intValue() : 0;
    }

    public String getTheme() {
        waitForReady();
        return PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".getAPI().getAppState().theme;");
    }

    public boolean isViewMode() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".getAPI().getAppState().viewModeEnabled === true;"));
    }

    public boolean isZenMode() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".getAPI().getAppState().zenModeEnabled === true;"));
    }

    public boolean isGridMode() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "var s = " + getClientComponentScript() + ".getAPI().getAppState();"
                                + "return s.gridModeEnabled === true || s.gridSize != null;"));
    }

    public boolean isDisabled() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".disabled === true;"));
    }

    public void addRectangle(final String id, final int x, final int y, final int width, final int height) {
        waitForReady();
        PrimeSelenium.executeScript(
                    "var w = " + getClientComponentScript() + ";"
                                + "var api = w.getAPI();"
                                + "var lib = window.PrimeFacesExcalidraw;"
                                + "var existing = api.getSceneElements().slice();"
                                + "var created = lib.convertToExcalidrawElements([{type:'rectangle',id:arguments[0],x:arguments[1],y:arguments[2],width:arguments[3],height:arguments[4]}]);"
                                + "if (arguments[0] && created.length > 0) { created[0].id = arguments[0]; }"
                                + "api.updateScene({elements: existing.concat(created)});",
                    id, x, y, width, height);
    }

    public void loadScene(final String sceneJson) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".loadScene(arguments[0]);", sceneJson);
    }

    public void clear() {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".clear();");
    }

    public void setTheme(final String theme) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".setTheme(arguments[0]);", theme);
    }

    public void setReadOnly(final boolean readOnly) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".setReadOnly(arguments[0]);", readOnly);
    }

    public void disable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".disable();");
    }

    public void enable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".enable();");
    }

    public String exportToSvgMarkup() {
        waitForReady();
        final JavascriptExecutor js = (JavascriptExecutor) getWebDriver();
        return (String) js.executeAsyncScript(
                    "var done = arguments[arguments.length - 1];"
                                + getClientComponentScript() + ".exportToSvg().then(function(svg) {"
                                + "  done(svg ? svg.outerHTML : null);"
                                + "}).catch(function(err) { done('ERROR:' + err.message); });");
    }

    public String exportToPngDataUrl() {
        waitForReady();
        final JavascriptExecutor js = (JavascriptExecutor) getWebDriver();
        return (String) js.executeAsyncScript(
                    "var done = arguments[arguments.length - 1];"
                                + getClientComponentScript() + ".exportToDataUrl('image/png').then(function(url) {"
                                + "  done(url);"
                                + "}).catch(function(err) { done('ERROR:' + err.message); });");
    }
}
