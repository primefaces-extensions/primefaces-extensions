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

import java.util.List;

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

public class Keynote004Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Keynote: parses markdown slides with custom separators and linear navigation")
    void markdownParsingAndLinearNavigation(final Page page) {
        final Keynote keynote = page.markdown;
        keynote.waitForReady();

        assertEquals(6, keynote.getTotalSlides());
        final WebElement slide0 = keynote.getCurrentSlide();
        assertHeading(slide0, "Markdown 1");
        assertEquals("PrimeFaces", slide0.findElement(By.cssSelector("a[href='https://primefaces.org']")).getText());

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 0);
        final WebElement slide1 = keynote.getCurrentSlide();
        assertHeading(slide1, "Markdown 2");
        final List<WebElement> listItems = slide1.findElements(By.tagName("li"));
        assertEquals(2, listItems.size());
        assertEquals("alpha", listItems.get(0).getText());
        assertEquals("beta", listItems.get(1).getText());

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2 && keynote.getIndexV() == 0);
        assertHeading(keynote.getCurrentSlide(), "Custom H1");

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2 && keynote.getIndexV() == 1);
        assertHeading(keynote.getCurrentSlide(), "Custom V1");

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 3 && keynote.getIndexV() == 0);
        assertHeading(keynote.getCurrentSlide(), "Custom H2");

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 4 && keynote.getIndexV() == 0);
        assertHeading(keynote.getCurrentSlide(), "HTML Slide");
        assertTrue(keynote.isLastSlide());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Keynote: loads theme stylesheet and applies configuration options")
    void themeStylesheetAndConfigurationOptions(final Page page) {
        final Keynote keynote = page.markdown;
        keynote.waitForReady();

        final List<WebElement> themeLinks = getWebDriver().findElements(
                    By.cssSelector("link[rel='stylesheet'][href*='keynote/theme/simple.css']"));
        assertFalse(themeLinks.isEmpty());

        assertEquals(640, ((Number) keynote.getConfigOption("width")).intValue());
        assertEquals(400, ((Number) keynote.getConfigOption("height")).intValue());
        assertEquals(Boolean.FALSE, keynote.getConfigOption("center"));
        assertEquals("fade", keynote.getConfigOption("transition"));
        assertEquals("convex", keynote.getConfigOption("backgroundTransition"));
        assertEquals("linear", keynote.getConfigOption("navigationMode"));

        final Keynote minimal = page.minimal;
        minimal.waitForReady();
        assertFalse(minimal.getControlsElement().isDisplayed());
        assertFalse(minimal.getProgressElement().isDisplayed());
        assertFalse(minimal.getSlideNumberElement().isDisplayed());
        assertNoJavascriptErrors();
    }

    private static void assertHeading(final WebElement slide, final String expected) {
        final WebElement heading = slide.findElement(By.tagName("h2"));
        assertTrue(heading.isDisplayed());
        assertEquals(expected, heading.getDomProperty("textContent").trim());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:markdown")
        Keynote markdown;

        @FindBy(id = "form:minimal")
        Keynote minimal;

        @Override
        public String getLocation() {
            return "keynote/keynote004.xhtml";
        }
    }
}
