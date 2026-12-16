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
 * Component wrapper for the PrimeFaces Extensions {@code pe:kanban}.
 */
public abstract class Kanban extends AbstractComponent {

    public boolean isReady() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript(
                    "var w = " + getClientComponentScript() + "; return !!(w && w.instance);"));
    }

    public void waitForReady() {
        PrimeSelenium.waitGui().until(driver -> isReady());
    }

    public WebElement getContainer() {
        waitForReady();
        return getRoot().findElement(By.className("kanban-container"));
    }

    public List<WebElement> getBoards() {
        waitForReady();
        return getRoot().findElements(By.cssSelector(".kanban-board"));
    }

    public WebElement getBoard(final String boardId) {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".kanban-board[data-id='" + boardId + "']"));
    }

    public boolean hasBoard(final String boardId) {
        waitForReady();
        return !getRoot().findElements(By.cssSelector(".kanban-board[data-id='" + boardId + "']")).isEmpty();
    }

    public List<String> getBoardIds() {
        final List<WebElement> boards = getBoards();
        final List<String> ids = new ArrayList<>(boards.size());
        for (int i = 0; i < boards.size(); i++) {
            ids.add(boards.get(i).getAttribute("data-id"));
        }
        return ids;
    }

    public WebElement getBoardHeader(final String boardId) {
        return getBoard(boardId).findElement(By.cssSelector("header.kanban-board-header"));
    }

    public String getBoardTitle(final String boardId) {
        return getBoard(boardId).findElement(By.cssSelector(".kanban-title-board")).getText();
    }

    public WebElement getBoardDragArea(final String boardId) {
        return getBoard(boardId).findElement(By.cssSelector(".kanban-drag"));
    }

    public WebElement getAddItemButton(final String boardId) {
        return getBoard(boardId).findElement(By.cssSelector(".kanban-title-button"));
    }

    public boolean hasAddItemButton(final String boardId) {
        return !getBoard(boardId).findElements(By.cssSelector(".kanban-title-button")).isEmpty();
    }

    public List<WebElement> getItems(final String boardId) {
        return getBoard(boardId).findElements(By.cssSelector(".kanban-item"));
    }

    public List<String> getItemIds(final String boardId) {
        final List<WebElement> items = getItems(boardId);
        final List<String> ids = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            ids.add(items.get(i).getAttribute("data-eid"));
        }
        return ids;
    }

    public WebElement getItem(final String itemId) {
        waitForReady();
        return getRoot().findElement(By.cssSelector(".kanban-item[data-eid='" + itemId + "']"));
    }

    public boolean hasItem(final String itemId) {
        waitForReady();
        return !getRoot().findElements(By.cssSelector(".kanban-item[data-eid='" + itemId + "']")).isEmpty();
    }

    public String getItemTitle(final String itemId) {
        return getItem(itemId).findElement(By.cssSelector(".kanban-item-title")).getText();
    }

    public String getItemDescription(final String itemId) {
        final List<WebElement> descriptions = getItem(itemId).findElements(By.cssSelector(".kanban-item-description"));
        return descriptions.isEmpty() ? null : descriptions.get(0).getText();
    }

    public WebElement getItemDragHandle(final String itemId) {
        return getItem(itemId).findElement(By.cssSelector(".item_handle"));
    }

    public void dragElementTo(final WebElement source, final WebElement target, final int xOffset, final int yOffset) {
        PrimeSelenium.executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", source);
        PrimeSelenium.executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", target);
        final Actions actions = new Actions(getWebDriver());
        actions.moveToElement(source)
                    .clickAndHold()
                    .moveByOffset(5, 5)
                    .pause(Duration.ofMillis(100))
                    .moveToElement(target, xOffset, yOffset)
                    .pause(Duration.ofMillis(100))
                    .release()
                    .perform();
    }

    public void dragItemToBoard(final String itemId, final String targetBoardId) {
        dragElementTo(getItem(itemId), getBoardDragArea(targetBoardId), 0, 0);
    }

    public void dragItemHandleToBoard(final String itemId, final String targetBoardId) {
        dragElementTo(getItemDragHandle(itemId), getBoardDragArea(targetBoardId), 0, 0);
    }

    public void dragItemToItem(final String sourceItemId, final String targetItemId, final int yOffset) {
        dragElementTo(getItem(sourceItemId), getItem(targetItemId), 0, yOffset);
    }

    public void dragBoardToBoard(final String sourceBoardId, final String targetBoardId, final int xOffset) {
        dragElementTo(getBoardHeader(sourceBoardId), getBoardHeader(targetBoardId), xOffset, 0);
    }

    public void rightClickItem(final String itemId) {
        new Actions(getWebDriver()).contextClick(getItem(itemId)).perform();
    }

    public void addElement(final String boardId, final String itemId, final String title) {
        waitForReady();
        PrimeSelenium.executeScript(
                    getClientComponentScript() + ".addElement(arguments[0], {id: arguments[1], title: arguments[2]});",
                    boardId, itemId, title);
    }

    public void addForm(final String boardId, final String html) {
        waitForReady();
        PrimeSelenium.executeScript(
                    getClientComponentScript() + ".addForm(arguments[0], arguments[1]);",
                    boardId, html);
    }

    public WebElement findElement(final String itemId) {
        waitForReady();
        return PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".findElement(arguments[0]);",
                    itemId);
    }

    public WebElement findBoard(final String boardId) {
        waitForReady();
        return PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".findBoard(arguments[0]);",
                    boardId);
    }

    public String getParentBoardID(final String itemId) {
        waitForReady();
        return PrimeSelenium.executeScript(
                    "return " + getClientComponentScript() + ".getParentBoardID(arguments[0]);",
                    itemId);
    }

    public int getBoardElementsCount(final String boardId) {
        waitForReady();
        final Number count = PrimeSelenium.executeScript(
                    "var els = " + getClientComponentScript() + ".getBoardElements(arguments[0]); return els ? els.length : 0;",
                    boardId);
        return count != null ? count.intValue() : 0;
    }

    public void replaceElement(final String itemId, final String title) {
        waitForReady();
        PrimeSelenium.executeScript(
                    getClientComponentScript() + ".replaceElement(arguments[0], {title: arguments[1]});",
                    itemId, title);
    }

    public void removeBoard(final String boardId) {
        waitForReady();
        PrimeSelenium.executeScript(
                    getClientComponentScript() + ".removeBoard(arguments[0]);",
                    boardId);
    }
}
