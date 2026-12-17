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
import static org.junit.jupiter.api.Assertions.assertNull;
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
import org.primefaces.selenium.component.Kanban;

public class Kanban001Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Kanban: renders boards, items, css classes, custom data attributes, and escapes HTML")
    void render(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();

        assertTrue(PrimeSelenium.hasCssClass(kanban.getRoot(), "ui-kanban"));
        assertTrue(PrimeSelenium.hasCssClass(kanban.getRoot(), "custom-kanban"));
        assertTrue(kanban.getRoot().getAttribute("style").contains("min-height"));

        assertEquals(List.of("todo", "inprogress", "done"), kanban.getBoardIds());
        assertEquals("To Do", kanban.getBoardTitle("todo"));
        assertEquals("In Progress", kanban.getBoardTitle("inprogress"));
        assertEquals("Done", kanban.getBoardTitle("done"));

        final WebElement todoHeader = kanban.getBoardHeader("todo");
        assertTrue(PrimeSelenium.hasCssClass(todoHeader, "col-todo"));
        assertTrue(PrimeSelenium.hasCssClass(todoHeader, "primary-col"));

        final WebElement item1 = kanban.getItem("item1");
        assertTrue(PrimeSelenium.hasCssClass(item1, "card-urgent"));
        assertTrue(PrimeSelenium.hasCssClass(item1, "card-highlight"));
        assertEquals("high", item1.getAttribute("data-priority"));
        assertEquals("5", item1.getAttribute("data-points"));
        assertEquals("Task 1", kanban.getItemTitle("item1"));
        assertEquals("First description", kanban.getItemDescription("item1"));

        assertEquals("Task 3", kanban.getItemTitle("item3"));
        assertNull(kanban.getItemDescription("item3"));

        assertEquals("<b>Escaped & \"Quoted\"</b>", kanban.getItemTitle("item2"));
        assertEquals("<script>window.xssTriggered=true;</script>", kanban.getItemDescription("item2"));
        assertNotEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.xssTriggered;"));

        assertTrue(kanban.hasAddItemButton("todo"));
        assertTrue(kanban.hasAddItemButton("inprogress"));
        assertTrue(kanban.hasAddItemButton("done"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Kanban: clicking an item fires itemClick ajax behavior")
    void itemClick(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();
        assertEquals("0", page.clickCount.getText());

        kanban.getItem("item1").click();

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.clickCount.getText()));
        assertEquals("item1@todo", page.clickOutput.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Kanban: clicking add item button fires itemAdd ajax behavior and updates board")
    void itemAdd(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();
        assertEquals("0", page.addCount.getText());

        PrimeSelenium.guardAjax(kanban.getAddItemButton("todo")).click();
        kanban.waitForReady();

        assertEquals("1", page.addCount.getText());
        assertEquals("todo", page.addOutput.getText());
        assertTrue(kanban.getItemIds("todo").contains("added-1"));
        assertEquals(3, kanban.getBoards().size());
        assertEquals(1, kanban.getRoot().findElements(By.className("kanban-container")).size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Kanban: dragging an item across columns updates DOM and fires drop event")
    void dragAndDropAcrossColumns(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();
        assertEquals("0", page.dropCount.getText());

        kanban.dragItemToBoard("item1", "done");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dropCount.getText()));
        assertFalse(kanban.getItemIds("todo").contains("item1"));
        assertTrue(kanban.getItemIds("done").contains("item1"));
        assertTrue(page.dropOutput.getText().startsWith("item1:todo->done@"), page.dropOutput.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("Kanban: reordering items within the same column fires drop with new position")
    void reorderWithinSameColumn(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();
        assertEquals(List.of("item3", "item4"), kanban.getItemIds("inprogress"));

        kanban.dragItemToItem("item3", "item4", 20);

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.dropCount.getText()));
        assertEquals(List.of("item4", "item3"), kanban.getItemIds("inprogress"));
        assertEquals("item3:inprogress->inprogress@1", page.dropOutput.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("Kanban: right-clicking an item fires itemRightClick and opens bound contextMenu")
    void itemRightClickAndContextMenu(final Page page) {
        final Kanban kanban = page.basic;
        kanban.waitForReady();
        assertEquals("0", page.rightClickCount.getText());

        kanban.rightClickItem("item5");

        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class)
                    .until(driver -> "1".equals(page.rightClickCount.getText()));
        assertEquals("item5@done", page.rightClickOutput.getText());
        PrimeSelenium.waitGui().until(driver -> page.ctxMenu.isDisplayed());

        PrimeSelenium.guardAjax(page.deleteMenuItem).click();
        kanban.waitForReady();

        assertFalse(kanban.hasItem("item5"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:basic")
        Kanban basic;

        @FindBy(id = "form:ctxMenu")
        WebElement ctxMenu;

        @FindBy(id = "form:deleteMenuItem")
        WebElement deleteMenuItem;

        @FindBy(id = "form:dropOutput")
        WebElement dropOutput;

        @FindBy(id = "form:dropCount")
        WebElement dropCount;

        @FindBy(id = "form:addOutput")
        WebElement addOutput;

        @FindBy(id = "form:addCount")
        WebElement addCount;

        @FindBy(id = "form:clickOutput")
        WebElement clickOutput;

        @FindBy(id = "form:clickCount")
        WebElement clickCount;

        @FindBy(id = "form:rightClickOutput")
        WebElement rightClickOutput;

        @FindBy(id = "form:rightClickCount")
        WebElement rightClickCount;

        @Override
        public String getLocation() {
            return "kanban/kanban001.xhtml";
        }
    }
}
