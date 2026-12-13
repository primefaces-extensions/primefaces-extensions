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
package org.primefaces.extensions.integrationtests.faceauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.FaceAuth;

public class FaceAuth001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("FaceAuth: renders viewport, controls, and executes extender")
    void renderAndExtender(final Page page) {
        final FaceAuth faceAuth = page.faceAuth;
        assertTrue(faceAuth.getViewport().isDisplayed());
        assertTrue(faceAuth.getStartButton().isDisplayed());
        assertEquals("enroll", faceAuth.getMode());
        assertFalse(faceAuth.isDisabled());
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.faceAuthExtenderCalled === true;"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("FaceAuth: enrolls, verifies match, rejects impostor, and rejects blank frame via AJAX")
    void enrollAndVerifyEndToEnd(final Page page) {
        final FaceAuth faceAuth = page.faceAuth;
        final String alice = page.sampleAlice.getAttribute("value");
        final String aliceBright = page.sampleAliceBright.getAttribute("value");
        final String bob = page.sampleBob.getAttribute("value");
        final String blank = page.sampleBlank.getAttribute("value");

        faceAuth.captureFromDataUrl(alice);
        waitForText("form:captureCount", "1");
        assertEquals("1", page.enrolledCount.getText());
        assertEquals("ENROLLED", page.lastStatus.getText());
        assertEquals("alice", page.lastSubject.getText());
        assertNotNull(faceAuth.getLastCaptureDataUri());
        assertTrue(faceAuth.getPreviewImage().isDisplayed());

        page.verifyModeButton.click();
        assertEquals("verify", faceAuth.getMode());

        faceAuth.captureFromDataUrl(aliceBright);
        waitForText("form:captureCount", "2");
        assertEquals("MATCHED", page.lastStatus.getText());
        assertEquals("alice", page.lastSubject.getText());

        // client-side mode tampering must be ignored by the server
        faceAuth.setMode("enroll");
        faceAuth.captureFromDataUrl(bob);
        waitForText("form:captureCount", "3");
        assertEquals("REJECTED", page.lastStatus.getText());
        assertEquals("", page.lastSubject.getText());
        assertEquals("1", page.enrolledCount.getText());

        faceAuth.captureFromDataUrl(blank);
        waitForText("form:captureCount", "4");
        assertEquals("NO_FACE", page.lastStatus.getText());

        faceAuth.retake();
        assertFalse(faceAuth.getPreviewImage().isDisplayed());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("FaceAuth: invalid image fires ajax error behavior and disable/enable toggle state")
    void errorBehaviorAndDisableEnable(final Page page) {
        final FaceAuth faceAuth = page.faceAuth;
        faceAuth.captureFromDataUrl("not-a-valid-uri");
        waitForText("form:lastErrorCode", "INVALID_IMAGE");
        assertTrue(faceAuth.getStatusBanner().isDisplayed());

        page.disableButton.click();
        assertTrue(faceAuth.isDisabled());

        page.enableButton.click();
        assertFalse(faceAuth.isDisabled());
        assertNoJavascriptErrors();
    }

    private void waitForText(final String elementId, final String expected) {
        PrimeSelenium.waitGui()
                    .ignoring(StaleElementReferenceException.class)
                    .until(driver -> expected.equals(driver.findElement(By.id(elementId)).getText()));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:faceAuth")
        FaceAuth faceAuth;

        @FindBy(id = "form:enrolledCount")
        WebElement enrolledCount;

        @FindBy(id = "form:lastStatus")
        WebElement lastStatus;

        @FindBy(id = "form:lastSubject")
        WebElement lastSubject;

        @FindBy(id = "form:lastErrorCode")
        WebElement lastErrorCode;

        @FindBy(id = "form:captureCount")
        WebElement captureCount;

        @FindBy(id = "form:sampleAlice")
        WebElement sampleAlice;

        @FindBy(id = "form:sampleAliceBright")
        WebElement sampleAliceBright;

        @FindBy(id = "form:sampleBob")
        WebElement sampleBob;

        @FindBy(id = "form:sampleBlank")
        WebElement sampleBlank;

        @FindBy(id = "form:verifyModeButton")
        CommandButton verifyModeButton;

        @FindBy(id = "form:disableButton")
        CommandButton disableButton;

        @FindBy(id = "form:enableButton")
        CommandButton enableButton;

        @Override
        public String getLocation() {
            return "faceauth/faceauth001.xhtml";
        }
    }
}
