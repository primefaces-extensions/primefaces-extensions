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
package org.primefaces.extensions.integrationtests.kanban;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Kanban;

public class Kanban004Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Kanban: link in item title navigates natively and does not fire itemClick")
    void itemTitleLinkNavigates(final Page page) {
        final Kanban kanban = page.linkKanban;
        kanban.waitForReady();

        final WebElement link = kanban.getItem("link1").findElement(By.cssSelector("a.item-link"));
        assertTrue(link.getAttribute("href").endsWith("/kanban/kanban001.xhtml"), link.getAttribute("href"));
        assertEquals("_blank", link.getAttribute("target"));

        final String originalWindow = getWebDriver().getWindowHandle();
        link.click();

        PrimeSelenium.waitGui().until(driver -> driver.getWindowHandles().size() == 2);
        final String popupHandle = getWebDriver().getWindowHandles().stream()
                    .filter(handle -> !handle.equals(originalWindow))
                    .findFirst()
                    .orElseThrow();
        try {
            getWebDriver().switchTo().window(popupHandle);
            PrimeSelenium.waitGui().until(driver -> driver.getCurrentUrl().endsWith("/kanban/kanban001.xhtml"));
        }
        finally {
            getWebDriver().close();
            getWebDriver().switchTo().window(originalWindow);
        }

        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript("return !!window.itemClickStarted;"));
        assertEquals("0", page.clickCount.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Kanban: button in item title fires its own handler and does not fire itemClick")
    void itemTitleButtonWorks(final Page page) {
        final Kanban kanban = page.linkKanban;
        kanban.waitForReady();

        kanban.getItem("link2").findElement(By.cssSelector("button.item-action")).click();

        assertTrue(Boolean.TRUE.equals(PrimeSelenium.executeScript("return (window.itemActionClicks || 0) === 1;")));
        assertEquals(Boolean.FALSE, PrimeSelenium.executeScript("return !!window.itemClickStarted;"));
        assertEquals("0", page.clickCount.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Kanban: clicking non-interactive card area still fires itemClick")
    void itemClickStillWorks(final Page page) {
        final Kanban kanban = page.linkKanban;
        kanban.waitForReady();

        kanban.getItem("link3").click();

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.clickCount.getText()));
        assertEquals("link3@lk-todo", page.clickOutput.getText());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:linkKanban")
        Kanban linkKanban;

        @FindBy(id = "form:clickOutput")
        WebElement clickOutput;

        @FindBy(id = "form:clickCount")
        WebElement clickCount;

        @Override
        public String getLocation() {
            return "kanban/kanban004.xhtml";
        }
    }
}
