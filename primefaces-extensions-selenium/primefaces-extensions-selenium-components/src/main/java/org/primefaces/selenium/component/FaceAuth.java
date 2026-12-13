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
 * Component wrapper for the PrimeFaces Extensions {@code pe:faceAuth}.
 */
public abstract class FaceAuth extends AbstractComponent {

    public WebElement getViewport() {
        return getRoot().findElement(By.className("p-faceauth-viewport"));
    }

    public WebElement getPreviewImage() {
        return getRoot().findElement(By.className("p-faceauth-preview"));
    }

    public WebElement getStartButton() {
        return getRoot().findElement(By.className("p-faceauth-btn-start"));
    }

    public WebElement getCaptureButton() {
        return getRoot().findElement(By.className("p-faceauth-btn-capture"));
    }

    public WebElement getRetakeButton() {
        return getRoot().findElement(By.className("p-faceauth-btn-retake"));
    }

    public WebElement getStatusBanner() {
        return getRoot().findElement(By.className("p-faceauth-status"));
    }

    public String getMode() {
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".mode;");
    }

    public void setMode(final String mode) {
        PrimeSelenium.executeScript(getClientComponentScript() + ".setMode(arguments[0]);", mode);
    }

    public boolean isDisabled() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".isDisabled() === true;"));
    }

    public void disable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".disable();");
    }

    public void enable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".enable();");
    }

    public void retake() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".retake();");
    }

    public String getLastCaptureDataUri() {
        return PrimeSelenium.executeScript(
                    "var c = " + getClientComponentScript() + ".getLastCapture(); return c ? c.dataUri : null;");
    }

    public void captureFromDataUrl(final String dataUrl) {
        final JavascriptExecutor js = (JavascriptExecutor) getWebDriver();
        js.executeAsyncScript(
                    "var done = arguments[arguments.length - 1];"
                                + getClientComponentScript() + ".captureFromDataUrl(arguments[0], 'upload')"
                                + ".then(function(res) { done(!!res); })"
                                + ".catch(function() { done(false); });",
                    dataUrl);
    }
}
