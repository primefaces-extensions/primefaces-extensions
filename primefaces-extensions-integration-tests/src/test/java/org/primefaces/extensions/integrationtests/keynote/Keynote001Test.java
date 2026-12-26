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
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Keynote;

public class Keynote001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Keynote: renders static slides, attributes, and hides hidden slide")
    void renderAndAttributes(final Page page) {
        final Keynote keynote = page.basic;
        keynote.waitForReady();

        final WebElement root = keynote.getRoot();
        assertTrue(PrimeSelenium.hasCssClass(root, "ui-keynote"));
        assertTrue(PrimeSelenium.hasCssClass(root, "reveal"));
        assertTrue(PrimeSelenium.hasCssClass(root, "custom-keynote"));
        final String style = root.getAttribute("style");
        assertTrue(style.contains("600px"));
        assertTrue(style.contains("400px"));

        assertEquals(4, keynote.getTotalSlides());
        assertEquals(0, keynote.getIndexH());
        assertEquals(0, keynote.getIndexV());
        assertTrue(keynote.isFirstSlide());
        assertFalse(keynote.isLastSlide());
        assertEquals("1/4", keynote.getSlideNumberText());

        final String currentText = keynote.getCurrentSlideText();
        assertTrue(currentText.contains("Slide 1"));
        assertTrue(currentText.contains("First slide content"));
        assertTrue(keynote.getControlsElement().isDisplayed());
        assertTrue(keynote.getProgressElement().isDisplayed());

        final WebElement currentSlide = keynote.getCurrentSlide();
        assertTrue(PrimeSelenium.hasCssClass(currentSlide, "ui-keynote-item"));
        assertTrue(PrimeSelenium.hasCssClass(currentSlide, "intro-slide"));
        assertEquals("#112233", currentSlide.getAttribute("data-background-color"));
        assertEquals("0.8", currentSlide.getAttribute("data-background-opacity"));
        assertTrue(keynote.getCurrentSlideBackground().getCssValue("background-color").contains("17, 34, 51"));

        final List<WebElement> slides = keynote.getSlides();
        for (int i = 0; i < slides.size(); i++) {
            assertFalse(slides.get(i).getText().contains("Slide 4 Hidden"));
        }
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Keynote: navigates horizontal, vertical, uncounted, and skips hidden slides")
    void navigateHorizontalVerticalAndVisibility(final Page page) {
        final Keynote keynote = page.basic;
        keynote.waitForReady();

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 0);
        assertTrue(keynote.getCurrentSlideText().contains("Vertical 1"));
        assertEquals("2/4", keynote.getSlideNumberText());
        assertTrue(PrimeSelenium.hasCssClass(keynote.getNavigateDownButton(), "enabled"));

        keynote.navigateDown();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 1);
        assertTrue(keynote.getCurrentSlideText().contains("Vertical 2"));
        assertEquals("3/4", keynote.getSlideNumberText());
        assertTrue(PrimeSelenium.hasCssClass(keynote.getNavigateUpButton(), "enabled"));

        keynote.navigateUp();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 0);
        assertTrue(keynote.getCurrentSlideText().contains("Vertical 1"));
        assertEquals("2/4", keynote.getSlideNumberText());

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2 && keynote.getIndexV() == 0);
        assertTrue(keynote.getCurrentSlideText().contains("Slide 3 Uncounted"));
        assertEquals("3/4", keynote.getSlideNumberText());

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 3 && keynote.getIndexV() == 0);
        assertTrue(keynote.getCurrentSlideText().contains("Slide 5"));
        assertEquals("4/4", keynote.getSlideNumberText());
        assertTrue(keynote.isLastSlide());

        keynote.navigateLeft();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 2 && keynote.getIndexV() == 0);
        assertFalse(keynote.isLastSlide());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Keynote: displays and updates speaker notes")
    void speakerNotesDisplayAndUpdate(final Page page) {
        final Keynote keynote = page.basic;
        keynote.waitForReady();

        assertTrue(PrimeSelenium.hasCssClass(keynote.getRoot(), "show-notes"));
        assertTrue(keynote.getSpeakerNotesElement().isDisplayed());
        assertEquals("Speaker note for slide 1", keynote.getSpeakerNotesElement().getText());

        keynote.navigateRight();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 0);
        assertEquals("Vertical note 1", keynote.getSpeakerNotesElement().getText());

        keynote.navigateDown();
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 1 && keynote.getIndexV() == 1);
        assertEquals("No notes on this slide.", keynote.getSpeakerNotesElement().getText());

        keynote.slide(3, 0);
        PrimeSelenium.waitGui().until(driver -> keynote.getIndexH() == 3 && keynote.getIndexV() == 0);
        assertEquals("Final slide note", keynote.getSpeakerNotesElement().getText());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        Keynote basic;

        @Override
        public String getLocation() {
            return "keynote/keynote001.xhtml";
        }
    }
}
