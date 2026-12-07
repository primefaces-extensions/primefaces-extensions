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
package org.primefaces.extensions.integrationtests.session;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Dialog;

public class Session003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Session: extending session via PrimeFaces AJAX in one window reactivates other windows")
    void multiWindowExtendViaPrimeFacesAjax(Page page) {
        verifyMultiWindowExtend(page, () -> page.keepAlive.click());
    }

    @Test
    @Order(2)
    @DisplayName("Session: extending session via Faces AJAX in one window reactivates other windows")
    void multiWindowExtendViaFacesAjax(Page page) {
        verifyMultiWindowExtend(page, () -> page.keepAliveFaces.click());
    }

    @Test
    @Order(3)
    @DisplayName("Session: extending session with an AJAX update of the session component reactivates all windows")
    void multiWindowExtendWithSessionUpdate(Page page) {
        verifyMultiWindowExtend(page, () -> page.keepAliveRefresh.click());
    }

    private void verifyMultiWindowExtend(Page page, Runnable extendAction) {
        String window1 = getWebDriver().getWindowHandle();
        String url = getWebDriver().getCurrentUrl();
        String window2 = null;
        try {
            getWebDriver().switchTo().newWindow(WindowType.TAB);
            window2 = getWebDriver().getWindowHandle();
            getWebDriver().get(url);

            PrimeSelenium.waitGui().withTimeout(Duration.ofSeconds(6)).until(driver -> page.warningDialog.isVisible());
            assertFalse(page.expiredDialog.isVisible());

            getWebDriver().switchTo().window(window1);
            PrimeSelenium.waitGui().withTimeout(Duration.ofSeconds(6)).until(driver -> page.warningDialog.isVisible());
            assertFalse(page.expiredDialog.isVisible());

            extendAction.run();
            PrimeSelenium.waitGui().until(driver -> !page.warningDialog.isVisible());
            assertFalse(page.expiredDialog.isVisible());

            getWebDriver().switchTo().window(window2);
            PrimeSelenium.waitGui().until(driver -> !page.warningDialog.isVisible());
            assertFalse(page.expiredDialog.isVisible());

            PrimeSelenium.waitGui().withTimeout(Duration.ofSeconds(6)).until(driver -> page.warningDialog.isVisible());
            assertFalse(page.expiredDialog.isVisible());
            assertNoJavascriptErrors();
        }
        finally {
            if (window2 != null) {
                getWebDriver().switchTo().window(window2);
                getWebDriver().close();
            }
            getWebDriver().switchTo().window(window1);
        }
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "sessionWarningDialog")
        Dialog warningDialog;

        @FindBy(id = "sessionExpiredDialog")
        Dialog expiredDialog;

        @FindBy(id = "form:keepAlive")
        CommandButton keepAlive;

        @FindBy(id = "form:keepAliveRefresh")
        CommandButton keepAliveRefresh;

        @FindBy(id = "form:keepAliveFaces")
        WebElement keepAliveFaces;

        @Override
        public String getLocation() {
            return "session/session003.xhtml";
        }
    }
}
