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
package org.primefaces.selenium.component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:gantt}.
 */
public abstract class Gantt extends AbstractComponent {

    public boolean isReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "var w = " + getClientComponentScript() + "; return !!(w && w.gantt && w.gantt.$svg);"));
    }

    public void waitForReady() {
        PrimeSelenium.waitGui().until(driver -> isReady()
                    && !getRoot().findElements(By.cssSelector(".gantt-container svg.gantt")).isEmpty());
    }

    public WebElement getContainer() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".gantt-container"));
    }

    public WebElement getSvg() {
        waitForReady();
        return getRoot().findElement(By.cssSelector("svg.gantt"));
    }

    public WebElement getGridHeader() {
        waitForReady();
        return getRoot().findElement(By.cssSelector("rect.grid-header"));
    }

    public List<WebElement> getGridRows() {
        waitForReady();
        return getRoot().findElements(By.cssSelector("rect.grid-row"));
    }

    public boolean hasTodayHighlight() {
        waitForReady();
        return !getRoot().findElements(By.cssSelector("rect.today-highlight")).isEmpty();
    }

    public List<WebElement> getBars() {
        waitForReady();
        return getRoot().findElements(By.cssSelector("g.bar-wrapper"));
    }

    public List<String> getBarIds() {
        final List<WebElement> bars = getBars();
        final List<String> ids = new ArrayList<>(bars.size());
        for (int i = 0; i < bars.size(); i++) {
            ids.add(bars.get(i).getAttribute("data-id"));
        }
        return ids;
    }

    public WebElement getBarWrapper(final String taskId) {
        waitForReady();
        return getRoot().findElement(By.cssSelector("g.bar-wrapper[data-id='" + taskId + "']"));
    }

    public WebElement getBarRect(final String taskId) {
        return getBarWrapper(taskId).findElement(By.cssSelector("rect.bar"));
    }

    public WebElement getBarProgressRect(final String taskId) {
        return getBarWrapper(taskId).findElement(By.cssSelector("rect.bar-progress"));
    }

    public boolean hasBarProgressRect(final String taskId) {
        return !getBarWrapper(taskId).findElements(By.cssSelector("rect.bar-progress")).isEmpty();
    }

    public String getBarLabel(final String taskId) {
        return getBarWrapper(taskId).findElement(By.cssSelector("text.bar-label")).getText();
    }

    public boolean isBarActive(final String taskId) {
        return PrimeSelenium.hasCssClass(getBarWrapper(taskId), "active");
    }

    public double getBarX(final String taskId) {
        return Double.parseDouble(getBarRect(taskId).getAttribute("x"));
    }

    public double getBarWidth(final String taskId) {
        return Double.parseDouble(getBarRect(taskId).getAttribute("width"));
    }

    public double getBarHeight(final String taskId) {
        return Double.parseDouble(getBarRect(taskId).getAttribute("height"));
    }

    public double getBarProgressWidth(final String taskId) {
        return Double.parseDouble(getBarProgressRect(taskId).getAttribute("width"));
    }

    public WebElement getResizeHandle(final String taskId, final String side) {
        return getBarWrapper(taskId).findElement(By.cssSelector("rect.handle." + side));
    }

    public boolean hasResizeHandles(final String taskId) {
        final WebElement wrapper = getBarWrapper(taskId);
        return !wrapper.findElements(By.cssSelector("rect.handle.left")).isEmpty()
                    && !wrapper.findElements(By.cssSelector("rect.handle.right")).isEmpty();
    }

    public WebElement getProgressHandle(final String taskId) {
        return getBarWrapper(taskId).findElement(By.cssSelector("polygon.handle.progress"));
    }

    public boolean hasProgressHandle(final String taskId) {
        return !getBarWrapper(taskId).findElements(By.cssSelector("polygon.handle.progress")).isEmpty();
    }

    public List<WebElement> getArrows() {
        waitForReady();
        return getRoot().findElements(By.cssSelector("g.arrow path"));
    }

    public boolean hasArrow(final String fromTaskId, final String toTaskId) {
        waitForReady();
        return !getRoot().findElements(By.cssSelector("g.arrow path[data-from='" + fromTaskId + "'][data-to='" + toTaskId + "']")).isEmpty();
    }

    public String getArrowPath(final String fromTaskId, final String toTaskId) {
        waitForReady();
        return getRoot().findElement(By.cssSelector("g.arrow path[data-from='" + fromTaskId + "'][data-to='" + toTaskId + "']")).getAttribute("d");
    }

    public List<String> getLowerDateTexts() {
        waitForReady();
        final List<WebElement> elements = getRoot().findElements(By.cssSelector("text.lower-text"));
        final List<String> texts = new ArrayList<>(elements.size());
        for (int i = 0; i < elements.size(); i++) {
            texts.add(elements.get(i).getText());
        }
        return texts;
    }

    public List<String> getUpperDateTexts() {
        waitForReady();
        final List<WebElement> elements = getRoot().findElements(By.cssSelector("text.upper-text"));
        final List<String> texts = new ArrayList<>(elements.size());
        for (int i = 0; i < elements.size(); i++) {
            texts.add(elements.get(i).getText());
        }
        return texts;
    }

    public WebElement getPopup() {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".popup-wrapper"));
    }

    public boolean isPopupVisible() {
        return "1".equals(getPopup().getCssValue("opacity"));
    }

    public String getPopupTitle() {
        return getPopup().findElement(By.cssSelector(".title")).getText();
    }

    public String getPopupSubtitle() {
        return getPopup().findElement(By.cssSelector(".subtitle")).getText();
    }

    public void scrollBarIntoView(final String taskId) {
        final WebElement root = getRoot();
        final WebElement container = getContainer();
        final double barX = getBarX(taskId);
        PrimeSelenium.executeScript(
                    "arguments[0].scrollIntoView({block:'center'});"
                                + "arguments[1].scrollLeft = Math.max(0, arguments[2] - 100);",
                    root, container, Double.valueOf(barX));
    }

    public void clickBar(final String taskId) {
        scrollBarIntoView(taskId);
        new Actions(getWebDriver()).moveToElement(getBarRect(taskId)).click().perform();
    }

    public void doubleClickBar(final String taskId) {
        scrollBarIntoView(taskId);
        new Actions(getWebDriver()).doubleClick(getBarRect(taskId)).perform();
    }

    public void clickGridHeader() {
        getGridHeader().click();
    }

    public void dragBarBy(final String taskId, final int dx) {
        scrollBarIntoView(taskId);
        new Actions(getWebDriver())
                    .moveToElement(getBarRect(taskId))
                    .clickAndHold()
                    .pause(Duration.ofMillis(100))
                    .moveByOffset(dx, 0)
                    .pause(Duration.ofMillis(100))
                    .release()
                    .perform();
    }

    public void resizeBar(final String taskId, final String side, final int dx) {
        scrollBarIntoView(taskId);
        final WebElement bar = getBarRect(taskId);
        final WebElement handle = getResizeHandle(taskId, side);
        new Actions(getWebDriver())
                    .moveToElement(bar)
                    .pause(Duration.ofMillis(100))
                    .moveToElement(handle)
                    .clickAndHold()
                    .pause(Duration.ofMillis(100))
                    .moveByOffset(dx, 0)
                    .pause(Duration.ofMillis(100))
                    .release()
                    .perform();
    }

    public void dragProgressHandle(final String taskId, final int dx) {
        scrollBarIntoView(taskId);
        final WebElement bar = getBarRect(taskId);
        final WebElement handle = getProgressHandle(taskId);
        new Actions(getWebDriver())
                    .moveToElement(bar)
                    .pause(Duration.ofMillis(100))
                    .moveToElement(handle)
                    .clickAndHold()
                    .pause(Duration.ofMillis(100))
                    .moveByOffset(dx, 0)
                    .pause(Duration.ofMillis(100))
                    .release()
                    .perform();
    }

    public void changeViewMode(final String mode) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".gantt.change_view_mode(arguments[0]);", mode);
    }

    public String getViewMode() {
        waitForReady();
        return PrimeSelenium.executeScript("return " + getClientComponentScript() + ".gantt.options.view_mode;");
    }

    public void refreshTasks(final String tasksJson) {
        waitForReady();
        PrimeSelenium.executeScript(getClientComponentScript() + ".refresh({tasks: arguments[0]});", tasksJson);
    }
}
