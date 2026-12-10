/*
 * Copyright (c) 2011-2024 PrimeFaces Extensions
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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Dialog;

public class Session001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Session: onexpire shows the warning dialog")
    void onexpireShowsWarningDialog(Page page) {
        assertFalse(page.warningDialog.isVisible());
        assertFalse(page.expiredDialog.isVisible());

        PrimeSelenium.executeScript("PF('sessionWidget').timeoutCallback();");

        PrimeSelenium.waitGui().until(driver -> page.warningDialog.isVisible());
        assertTrue(page.warningDialog.isVisible());
        assertFalse(page.expiredDialog.isVisible());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Session: onexpired shows the expired dialog and hides the warning")
    void onexpiredShowsExpiredDialog(Page page) {
        PrimeSelenium.executeScript("PF('sessionWidget').timeoutCallback();");
        PrimeSelenium.waitGui().until(driver -> page.warningDialog.isVisible());

        PrimeSelenium.executeScript("PF('sessionWidget').expiredTimeoutCallback();");

        PrimeSelenium.waitGui().until(driver -> page.expiredDialog.isVisible());
        PrimeSelenium.waitGui().until(driver -> !page.warningDialog.isVisible());
        assertTrue(page.expiredDialog.isVisible());
        assertFalse(page.warningDialog.isVisible());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "sessionWarningDialog")
        Dialog warningDialog;

        @FindBy(id = "sessionExpiredDialog")
        Dialog expiredDialog;

        @Override
        public String getLocation() {
            return "session/session001.xhtml";
        }
    }
}
