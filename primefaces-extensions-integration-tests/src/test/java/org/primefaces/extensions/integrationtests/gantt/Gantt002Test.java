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
package org.primefaces.extensions.integrationtests.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Gantt;

public class Gantt002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Gantt: applies viewMode, barHeight, and localized month labels")
    void configurationOptionsAndLocalization(final Page page) {
        final Gantt gantt = page.configGantt;
        gantt.waitForReady();
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "Month".equals(page.viewModeOutput.getText()));

        assertEquals("Month", gantt.getViewMode());
        assertFalse(gantt.hasTodayHighlight());
        assertEquals(44.0, gantt.getBarHeight("c1"), 0.5);

        final List<String> lowerDates = gantt.getLowerDateTexts();
        assertTrue(lowerDates.contains("Enero"), lowerDates.toString());
        assertTrue(lowerDates.contains("Marzo"), lowerDates.toString());
        assertTrue(lowerDates.contains("Abril"), lowerDates.toString());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Gantt: changing viewMode fires viewChange ajax behavior")
    void viewChangeAjaxEvent(final Page page) {
        final Gantt gantt = page.configGantt;
        gantt.waitForReady();
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "Month".equals(page.viewModeOutput.getText()));

        gantt.changeViewMode("Week");
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "Week".equals(page.viewModeOutput.getText()));
        assertEquals("Week", gantt.getViewMode());

        gantt.changeViewMode("Day");
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "Day".equals(page.viewModeOutput.getText()));
        assertTrue(gantt.hasTodayHighlight());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Gantt: extender customizes widget configuration before init")
    void extenderCustomizesConfiguration(final Page page) {
        final Gantt gantt = page.extenderGantt;
        gantt.waitForReady();

        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.ganttExtenderCalled;"));
        assertEquals("Week", gantt.getViewMode());
        assertEquals(42.0, gantt.getBarHeight("c1"), 0.5);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Gantt: client-side view modes and refresh API update the chart")
    void clientSideViewModesAndRefreshApi(final Page page) {
        final Gantt gantt = page.apiGantt;
        gantt.waitForReady();

        final String[] modes = {"Quarter Day", "Half Day", "Week", "Month", "Year", "Day"};
        for (int i = 0; i < modes.length; i++) {
            final String mode = modes[i];
            gantt.changeViewMode(mode);
            assertEquals(mode, gantt.getViewMode());
            assertEquals(2, gantt.getBars().size());
        }

        final String tasksJson = "[{\"id\":\"r1\",\"name\":\"Refreshed 1\",\"start\":\"2026-04-01\",\"end\":\"2026-04-04\",\"progress\":40},"
                    + "{\"id\":\"r2\",\"name\":\"Refreshed 2\",\"start\":\"2026-04-05\",\"end\":\"2026-04-08\",\"progress\":10,\"dependencies\":\"r1\"}]";
        gantt.refreshTasks(tasksJson);

        assertEquals(List.of("r1", "r2"), gantt.getBarIds());
        assertEquals("Refreshed 1", gantt.getBarLabel("r1"));
        assertEquals("Refreshed 2", gantt.getBarLabel("r2"));
        assertTrue(gantt.hasArrow("r1", "r2"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:configGantt")
        Gantt configGantt;

        @FindBy(id = "form:extenderGantt")
        Gantt extenderGantt;

        @FindBy(id = "form:apiGantt")
        Gantt apiGantt;

        @FindBy(id = "form:viewModeOutput")
        WebElement viewModeOutput;

        @FindBy(id = "form:viewChangeCount")
        WebElement viewChangeCount;

        @Override
        public String getLocation() {
            return "gantt/gantt002.xhtml";
        }
    }
}
