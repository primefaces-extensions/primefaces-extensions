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

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:keynote}.
 */
public abstract class Keynote extends AbstractComponent {

    public boolean isReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "var w = " + getClientComponentScript() + "; return !!(w && w.keynote && w.keynote.isReady());"));
    }

    public void waitForReady() {
        PrimeSelenium.waitGui().until(driver -> isReady()
                    && PrimeSelenium.hasCssClass(getRoot(), "ready")
                    && !getRoot().findElements(By.cssSelector(".slides section.present")).isEmpty());
    }

    public int getIndexH() {
        waitForReady();
        final Number index = PrimeSelenium.executeScript("return " + getClientComponentScript() + ".keynote.getIndices().h;");
        return index != null ? index.intValue() : 0;
    }

    public int getIndexV() {
        waitForReady();
        final Number index = PrimeSelenium.executeScript("return " + getClientComponentScript() + ".keynote.getIndices().v;");
        return index != null ? index.intValue() : 0;
    }

    public int getTotalSlides() {
        waitForReady();
        final Number total = PrimeSelenium.executeScript("return " + getClientComponentScript() + ".keynote.getTotalSlides();");
        return total != null ? total.intValue() : 0;
    }

    public boolean isFirstSlide() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".keynote.isFirstSlide();"));
    }

    public boolean isLastSlide() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".keynote.isLastSlide();"));
    }

    public boolean isAutoSliding() {
        waitForReady();
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".keynote.isAutoSliding();"));
    }

    public WebElement getCurrentSlide() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".slides section.present:not(.stack)"));
    }

    public String getCurrentSlideText() {
        return getCurrentSlide().getText();
    }

    public List<WebElement> getSlides() {
        waitForReady();
        return getRoot().findElements(By.cssSelector(".slides section:not(.stack)"));
    }

    public WebElement getSlideNumberElement() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".slide-number"));
    }

    public String getSlideNumberText() {
        return getSlideNumberElement().getText().replaceAll("\\s+", "");
    }

    public WebElement getControlsElement() {
        waitForReady();
        return getRoot().findElement(By.cssSelector("aside.controls"));
    }

    public WebElement getProgressElement() {
        waitForReady();
        return getRoot().findElement(By.cssSelector("div.progress"));
    }

    public WebElement getSpeakerNotesElement() {
        waitForReady();
        return getRoot().findElement(By.cssSelector("div.speaker-notes"));
    }

    public WebElement getCurrentSlideBackground() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".backgrounds .slide-background.present:not(.stack)"));
    }

    public WebElement getNavigateRightButton() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".controls button.navigate-right"));
    }

    public WebElement getNavigateLeftButton() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".controls button.navigate-left"));
    }

    public WebElement getNavigateDownButton() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".controls button.navigate-down"));
    }

    public WebElement getNavigateUpButton() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".controls button.navigate-up"));
    }

    public void navigateRight() {
        getNavigateRightButton().click();
    }

    public void navigateLeft() {
        getNavigateLeftButton().click();
    }

    public void navigateDown() {
        getNavigateDownButton().click();
    }

    public void navigateUp() {
        getNavigateUpButton().click();
    }

    public void next() {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".keynote.next();");
    }

    public void prev() {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".keynote.prev();");
    }

    public void slide(final int h, final int v) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".keynote.slide(arguments[0], arguments[1]);",
                    Integer.valueOf(h), Integer.valueOf(v));
    }

    public Object getConfigOption(final String option) {
        waitForReady();
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".keynote.getConfig()[arguments[0]];", option);
    }
}
