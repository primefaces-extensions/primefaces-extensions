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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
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

public class Gantt001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Gantt: renders bars, labels, progress, handles, invalid task, and dependency arrows")
    void render(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();

        assertTrue(PrimeSelenium.hasCssClass(gantt.getRoot(), "ui-gantt"));
        assertTrue(PrimeSelenium.hasCssClass(gantt.getRoot(), "custom-gantt"));
        assertTrue(gantt.getRoot().getAttribute("style").contains("height: 360px"));

        assertEquals(List.of("t1", "t2", "t3", "t4", "t5"), gantt.getBarIds());
        assertEquals("Design", gantt.getBarLabel("t1"));
        assertEquals("Development", gantt.getBarLabel("t2"));
        assertEquals("Testing", gantt.getBarLabel("t3"));
        assertEquals("Release", gantt.getBarLabel("t4"));
        assertEquals("Unscheduled", gantt.getBarLabel("t5"));

        assertTrue(PrimeSelenium.hasCssClass(gantt.getBarWrapper("t1"), "task-design"));
        assertTrue(PrimeSelenium.hasCssClass(gantt.getBarWrapper("t2"), "task-dev"));
        assertEquals(5, gantt.getGridRows().size());
        assertEquals("Day", gantt.getViewMode());
        assertTrue(gantt.hasTodayHighlight());

        assertEquals(gantt.getBarWidth("t1"), gantt.getBarProgressWidth("t1"), 0.5);
        assertEquals(gantt.getBarWidth("t2") * 0.5, gantt.getBarProgressWidth("t2"), 0.5);
        assertEquals(0.0, gantt.getBarProgressWidth("t3"), 0.5);

        assertTrue(gantt.hasProgressHandle("t2"));
        assertTrue(gantt.hasProgressHandle("t4"));
        assertFalse(gantt.hasProgressHandle("t1"));
        assertFalse(gantt.hasProgressHandle("t3"));
        assertFalse(gantt.hasProgressHandle("t5"));

        assertTrue(PrimeSelenium.hasCssClass(gantt.getBarRect("t5"), "bar-invalid"));
        assertFalse(gantt.hasBarProgressRect("t5"));
        assertFalse(gantt.hasResizeHandles("t5"));

        assertEquals(4, gantt.getArrows().size());
        assertTrue(gantt.hasArrow("t1", "t2"));
        assertTrue(gantt.hasArrow("t2", "t3"));
        assertTrue(gantt.hasArrow("t2", "t4"));
        assertTrue(gantt.hasArrow("t3", "t4"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Gantt: single click activates bar and shows popup, header click dismisses")
    void popupSelectionAndDismiss(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();

        gantt.clickBar("t1");
        assertTrue(gantt.isBarActive("t1"));
        assertTrue(gantt.isPopupVisible());
        assertEquals("Design", gantt.getPopupTitle());
        assertFalse(gantt.getPopupSubtitle().isEmpty());

        gantt.clickBar("t2");
        assertTrue(gantt.isBarActive("t2"));
        assertFalse(gantt.isBarActive("t1"));
        assertEquals("Development", gantt.getPopupTitle());

        gantt.clickGridHeader();
        assertFalse(gantt.isPopupVisible());
        assertFalse(gantt.isBarActive("t2"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Gantt: double click fires click ajax behavior")
    void doubleClickFiresClickAjax(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();
        assertEquals("0", page.clickCount.getText());

        gantt.doubleClickBar("t2");
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.clickCount.getText()));
        assertEquals("t2", page.clickOutput.getText());

        gantt.doubleClickBar("t1");
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "2".equals(page.clickCount.getText()));
        assertEquals("t1", page.clickOutput.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Gantt: dragging a bar fires dateChange ajax and shifts dependent tasks")
    void dragBarFiresDateChangeAndMovesDependents(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();

        final double initialT3X = gantt.getBarX("t3");
        final double initialT4X = gantt.getBarX("t4");
        final String initialArrowPath = gantt.getArrowPath("t3", "t4");

        gantt.dragBarBy("t3", 76);

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "2".equals(page.dateChangeCount.getText()));
        assertTrue(gantt.getBarX("t3") > initialT3X);
        assertTrue(gantt.getBarX("t4") > initialT4X);
        assertNotEquals(initialArrowPath, gantt.getArrowPath("t3", "t4"));

        final List<String> changedIds = Arrays.asList(page.dateChangedTasks.getText().split(","));
        assertTrue(changedIds.contains("t3"));
        assertTrue(changedIds.contains("t4"));
        assertFalse(page.dateChangeStart.getText().isEmpty());
        assertFalse(page.dateChangeEnd.getText().isEmpty());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("Gantt: resizing right and left handles fires dateChange ajax")
    void resizeBarHandlesFireDateChange(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();

        final double initialX = gantt.getBarX("t4");
        final double initialWidth = gantt.getBarWidth("t4");

        gantt.resizeBar("t4", "right", 76);
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dateChangeCount.getText()));
        assertTrue(gantt.getBarWidth("t4") > initialWidth);
        assertEquals("t4", page.dateChangeTask.getText());
        assertEquals("2026-06-17", page.dateChangeStart.getText());
        assertTrue(page.dateChangeEnd.getText().compareTo("2026-06-19") > 0, page.dateChangeEnd.getText());

        gantt.resizeBar("t4", "left", 38);
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "2".equals(page.dateChangeCount.getText()));
        assertTrue(gantt.getBarX("t4") > initialX);
        assertEquals("t4", page.dateChangeTask.getText());
        assertEquals("2026-06-18", page.dateChangeStart.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("Gantt: dragging progress handle fires progressChange ajax")
    void dragProgressHandleFiresProgressChange(final Page page) {
        final Gantt gantt = page.basic;
        gantt.waitForReady();

        final double initialProgressWidth = gantt.getBarProgressWidth("t2");

        gantt.dragProgressHandle("t2", 50);
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.progressCount.getText()));
        assertEquals("t2", page.progressTask.getText());
        final int progress = Integer.parseInt(page.progressValue.getText());
        assertTrue(progress > 50 && progress <= 100, page.progressValue.getText());
        assertTrue(gantt.getBarProgressWidth("t2") > initialProgressWidth);
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        Gantt basic;

        @FindBy(id = "form:clickOutput")
        WebElement clickOutput;

        @FindBy(id = "form:clickCount")
        WebElement clickCount;

        @FindBy(id = "form:dateChangeTask")
        WebElement dateChangeTask;

        @FindBy(id = "form:dateChangeStart")
        WebElement dateChangeStart;

        @FindBy(id = "form:dateChangeEnd")
        WebElement dateChangeEnd;

        @FindBy(id = "form:dateChangeCount")
        WebElement dateChangeCount;

        @FindBy(id = "form:dateChangedTasks")
        WebElement dateChangedTasks;

        @FindBy(id = "form:progressTask")
        WebElement progressTask;

        @FindBy(id = "form:progressValue")
        WebElement progressValue;

        @FindBy(id = "form:progressCount")
        WebElement progressCount;

        @Override
        public String getLocation() {
            return "gantt/gantt001.xhtml";
        }
    }
}
