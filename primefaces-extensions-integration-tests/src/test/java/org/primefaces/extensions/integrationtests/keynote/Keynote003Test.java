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
package org.primefaces.extensions.integrationtests.keynote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Keynote;

public class Keynote003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Keynote: renders dynamic items with multiple types")
    void dynamicItemsAndMultipleTypes(final Page page) {
        final Keynote keynote = page.dynamic;
        keynote.waitForReady();

        assertEquals(3, keynote.getTotalSlides());
        final WebElement firstSlide = keynote.getCurrentSlide();
        assertTrue(firstSlide.getText().contains("Dynamic 1"));
        assertTrue(firstSlide.getText().contains("Content 1"));
        assertFalse(firstSlide.findElements(By.cssSelector(".default-title")).isEmpty());
        assertFalse(PrimeSelenium.hasCssClass(firstSlide, "highlight-slide"));

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1);
        final WebElement secondSlide = keynote.getCurrentSlide();
        assertTrue(secondSlide.getText().contains("Dynamic 2"));
        assertTrue(secondSlide.getText().contains("Content 2"));
        assertTrue(PrimeSelenium.hasCssClass(secondSlide, "highlight-slide"));
        assertFalse(secondSlide.findElements(By.cssSelector(".highlight-title")).isEmpty());
        assertEquals("#224466", secondSlide.getAttribute("data-background-color"));

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2);
        final WebElement thirdSlide = keynote.getCurrentSlide();
        assertTrue(thirdSlide.getText().contains("Dynamic 3"));
        assertTrue(thirdSlide.getText().contains("Content 3"));
        assertFalse(thirdSlide.findElements(By.cssSelector(".default-title")).isEmpty());
        assertTrue(keynote.isLastSlide());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Keynote: loop navigation wraps around")
    void loopNavigationWrapsAround(final Page page) {
        final Keynote keynote = page.dynamic;
        keynote.waitForReady();
        assertEquals(0, keynote.getIndexH());

        keynote.navigateLeft();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2);
        assertTrue(keynote.getCurrentSlideText().contains("Dynamic 3"));

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 0);
        assertTrue(keynote.getCurrentSlideText().contains("Dynamic 1"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Keynote: autoSlide advances automatically")
    void autoSlideAdvancesAutomatically(final Page page) {
        final Keynote keynote = page.autoSlide;
        keynote.waitForReady();

        assertTrue(keynote.isAutoSliding());
        final Number autoSlideInterval = (Number) keynote.getConfigOption("autoSlide");
        assertEquals(400, autoSlideInterval.intValue());

        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() >= 1);
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:dynamic")
        Keynote dynamic;

        @FindBy(id = "form:autoSlide")
        Keynote autoSlide;

        @Override
        public String getLocation() {
            return "keynote/keynote003.xhtml";
        }
    }
}
