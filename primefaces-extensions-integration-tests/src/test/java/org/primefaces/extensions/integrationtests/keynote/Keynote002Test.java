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
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Keynote;
import org.primefaces.selenium.internal.OnloadScripts;

public class Keynote002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Keynote: fires slideChanged and slideTransitionEnd ajax events")
    void slideChangedAndTransitionEndAjaxEvents(final Page page) {
        final Keynote keynote = page.events;
        keynote.waitForReady();
        OnloadScripts.execute();
        PrimeSelenium.enableAnimations();
        PrimeSelenium.executeScript(
                    "document.head.querySelectorAll('style').forEach(function(s) {"
                                + " if (s.textContent && s.textContent.indexOf('transition: none !important') !== -1) { s.remove(); }"
                                + " });");

        assertEquals("0", page.changedCount.getText());
        assertEquals("0", page.transitionCount.getText());
        assertFalse(page.btnSubmit.isEnabled());

        keynote.navigateRight();
        waitForCounts(page, "1", "1");
        assertEquals("true", page.changedCompleted.getText());
        assertEquals("false", page.changedLastSlide.getText());
        assertEquals("true", page.transitionCompleted.getText());
        assertEquals("false", page.transitionLastSlide.getText());
        assertFalse(page.btnSubmit.isEnabled());

        keynote.navigateDown();
        waitForCounts(page, "2", "2");
        assertEquals("false", page.changedLastSlide.getText());
        assertEquals("false", page.transitionLastSlide.getText());
        assertFalse(page.btnSubmit.isEnabled());

        keynote.navigateRight();
        waitForCounts(page, "3", "3");
        assertEquals("true", page.changedCompleted.getText());
        assertEquals("true", page.changedLastSlide.getText());
        assertEquals("true", page.transitionCompleted.getText());
        assertEquals("true", page.transitionLastSlide.getText());
        assertTrue(page.btnSubmit.isEnabled());

        keynote.navigateLeft();
        waitForCounts(page, "4", "4");
        assertEquals("false", page.changedLastSlide.getText());
        assertEquals("false", page.transitionLastSlide.getText());
        assertFalse(page.btnSubmit.isEnabled());
        assertNoJavascriptErrors();
    }

    private void waitForCounts(final Page page, final String expectedChanged, final String expectedTransition) {
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .withMessage(() -> "Expected changed=" + expectedChanged + ", transition=" + expectedTransition
                                + " but was changed=" + page.changedCount.getText()
                                + ", transition=" + page.transitionCount.getText())
                    .until(driver -> expectedChanged.equals(page.changedCount.getText())
                                && expectedTransition.equals(page.transitionCount.getText()));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:events")
        Keynote events;

        @FindBy(id = "form:changedCount")
        WebElement changedCount;

        @FindBy(id = "form:changedCompleted")
        WebElement changedCompleted;

        @FindBy(id = "form:changedLastSlide")
        WebElement changedLastSlide;

        @FindBy(id = "form:transitionCount")
        WebElement transitionCount;

        @FindBy(id = "form:transitionCompleted")
        WebElement transitionCompleted;

        @FindBy(id = "form:transitionLastSlide")
        WebElement transitionLastSlide;

        @FindBy(id = "form:btnSubmit")
        WebElement btnSubmit;

        @Override
        public String getLocation() {
            return "keynote/keynote002.xhtml";
        }
    }
}
