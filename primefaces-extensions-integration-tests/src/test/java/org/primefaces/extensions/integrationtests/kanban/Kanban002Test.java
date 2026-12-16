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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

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
import org.primefaces.selenium.component.Kanban;

public class Kanban002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Kanban: draggable=false prevents dragging items")
    void nonDraggableItems(final Page page) {
        final Kanban kanban = page.nonDraggable;
        kanban.waitForReady();

        kanban.dragItemToBoard("nd1", "nd-done");

        assertTrue(kanban.getItemIds("nd-todo").contains("nd1"));
        assertFalse(kanban.getItemIds("nd-done").contains("nd1"));
        assertEquals("0", page.dropCount.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Kanban: column dragTo enforces drop restrictions")
    void dropRestrictions(final Page page) {
        final Kanban kanban = page.restricted;
        kanban.waitForReady();

        kanban.dragItemToBoard("r1", "done");

        assertTrue(kanban.getItemIds("backlog").contains("r1"));
        assertFalse(kanban.getItemIds("done").contains("r1"));
        assertEquals("0", page.dropCount.getText());

        kanban.dragItemToBoard("r1", "inprogress");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dropCount.getText()));
        assertFalse(kanban.getItemIds("backlog").contains("r1"));
        assertTrue(kanban.getItemIds("inprogress").contains("r1"));
        assertTrue(page.dropOutput.getText().startsWith("r1:backlog->inprogress@"), page.dropOutput.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Kanban: dragging board headers reorders columns and fires dragBoard and dragendBoard")
    void boardDraggingAndEvents(final Page page) {
        final Kanban kanban = page.boardDrag;
        kanban.waitForReady();
        assertEquals(List.of("b1", "b2", "b3"), kanban.getBoardIds());

        kanban.dragBoardToBoard("b1", "b3", 40);

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dragendBoardCount.getText()));
        final List<String> reordered = kanban.getBoardIds();
        assertNotEquals("b1", reordered.get(0));
        assertEquals("b1", page.dragBoardOutput.getText());
        final String dragend = page.dragendBoardOutput.getText();
        assertTrue(dragend.startsWith("b1@"), dragend);
        assertTrue(Integer.parseInt(dragend.substring(dragend.indexOf('@') + 1)) > 0, dragend);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Kanban: dragBoards=false prevents reordering columns")
    void boardDraggingDisabled(final Page page) {
        final Kanban kanban = page.lockedBoards;
        kanban.waitForReady();
        assertEquals(List.of("lb1", "lb2"), kanban.getBoardIds());

        kanban.dragBoardToBoard("lb1", "lb2", 40);

        assertEquals(List.of("lb1", "lb2"), kanban.getBoardIds());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("Kanban: dragHandle=true restricts dragging to the handle element")
    void dragHandle(final Page page) {
        final Kanban kanban = page.handleKanban;
        kanban.waitForReady();

        final WebElement item = kanban.getItem("h1");
        final WebElement handle = item.findElement(By.cssSelector(".item_handle.drag_handler"));
        assertTrue(handle.isDisplayed());
        assertEquals("default", PrimeSelenium.getComputedStyle(item, "cursor"));

        final WebElement title = item.findElement(By.cssSelector(".kanban-item-title"));
        kanban.dragElementTo(title, kanban.getBoardDragArea("h-done"), 0, 0);

        assertTrue(kanban.getItemIds("h-todo").contains("h1"));
        assertEquals("0", page.dropCount.getText());

        kanban.dragItemHandleToBoard("h1", "h-done");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dropCount.getText()));
        assertTrue(kanban.getItemIds("h-done").contains("h1"));
        assertFalse(kanban.getItemIds("h-todo").contains("h1"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("Kanban: touchDraggable applies touch styling and cleans up on ajax update")
    void touchDraggable(final Page page) {
        final Kanban kanban = page.touchKanban;
        kanban.waitForReady();

        assertTrue(PrimeSelenium.hasCssClass(kanban.getRoot(), "p-kanban-touch"));
        assertEquals("none", PrimeSelenium.getComputedStyle(kanban.getItem("t1"), "touch-action"));

        PrimeSelenium.guardAjax(page.toggleTouch).click();
        kanban.waitForReady();

        assertFalse(PrimeSelenium.hasCssClass(kanban.getRoot(), "p-kanban-touch"));
        assertEquals(1, kanban.getRoot().findElements(By.className("kanban-container")).size());
        assertEquals(2, kanban.getBoards().size());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:nonDraggable")
        Kanban nonDraggable;

        @FindBy(id = "form:restricted")
        Kanban restricted;

        @FindBy(id = "form:boardDrag")
        Kanban boardDrag;

        @FindBy(id = "form:lockedBoards")
        Kanban lockedBoards;

        @FindBy(id = "form:handleKanban")
        Kanban handleKanban;

        @FindBy(id = "form:touchKanban")
        Kanban touchKanban;

        @FindBy(id = "form:toggleTouch")
        CommandButton toggleTouch;

        @FindBy(id = "form:dropOutput")
        WebElement dropOutput;

        @FindBy(id = "form:dropCount")
        WebElement dropCount;

        @FindBy(id = "form:dragBoardOutput")
        WebElement dragBoardOutput;

        @FindBy(id = "form:dragBoardCount")
        WebElement dragBoardCount;

        @FindBy(id = "form:dragendBoardOutput")
        WebElement dragendBoardOutput;

        @FindBy(id = "form:dragendBoardCount")
        WebElement dragendBoardCount;

        @Override
        public String getLocation() {
            return "kanban/kanban002.xhtml";
        }
    }
}
