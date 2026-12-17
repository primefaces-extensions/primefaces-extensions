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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Kanban;

public class Kanban003Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @Order(1)
    @DisplayName("Kanban: gutter, widthBoard, and responsivePercentage are applied and updated on ajax")
    void layoutOptionsAndAjaxUpdate(final Page page) {
        final Kanban kanban = page.layoutKanban;
        kanban.waitForReady();

        final WebElement firstBoard = kanban.getBoard("l1");
        assertEquals("220px", firstBoard.getCssValue("width"));
        assertEquals("20px", firstBoard.getCssValue("margin-left"));
        assertEquals("20px", firstBoard.getCssValue("margin-right"));

        PrimeSelenium.guardAjax(page.enableResponsive).click();
        kanban.waitForReady();

        assertEquals(1, kanban.getRoot().findElements(By.className("kanban-container")).size());
        assertEquals("100%", PrimeSelenium.executeScript("return arguments[0].style.width;", kanban.getContainer()));
        final String boardInlineWidth = PrimeSelenium.executeScript("return arguments[0].style.width;", kanban.getBoard("l1"));
        final String boardInlineMargin = PrimeSelenium.executeScript("return arguments[0].style.marginLeft;", kanban.getBoard("l1"));
        assertTrue(boardInlineWidth != null && boardInlineWidth.endsWith("%"), boardInlineWidth);
        assertEquals("1%", boardInlineMargin);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Kanban: extender customizes board data and item handle options")
    void extenderCustomizesBoardsAndHandles(final Page page) {
        final Kanban kanban = page.extenderKanban;
        kanban.waitForReady();

        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.kanbanExtenderCalled;"));
        final WebElement item = kanban.getItem("e-item1");
        assertEquals("high", item.findElement(By.className("ext-badge")).getText());
        assertFalse(item.findElements(By.className("custom_grip")).isEmpty());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Kanban: client-side widget API methods manipulate and query boards and items")
    void clientSideWidgetApi(final Page page) {
        final Kanban kanban = page.apiKanban;
        kanban.waitForReady();

        assertNotNull(kanban.findBoard("todo"));
        assertNull(kanban.findBoard("missing-board"));
        assertNotNull(kanban.findElement("api1"));
        assertNull(kanban.findElement("missing-item"));
        assertEquals("todo", kanban.getParentBoardID("api1"));
        assertNull(kanban.getParentBoardID("missing-item"));
        assertEquals(1, kanban.getBoardElementsCount("todo"));

        kanban.addElement("todo", "api-added", "Added via API");
        assertEquals(2, kanban.getBoardElementsCount("todo"));
        assertEquals("todo", kanban.getParentBoardID("api-added"));

        kanban.replaceElement("api-added", "Replaced via API");
        assertTrue(kanban.getItem("api-added").getText().contains("Replaced via API"));

        kanban.addForm("done", "<form class=\"api-inline-form\">Inline Form</form>");
        final WebElement addedForm = kanban.getBoardDragArea("done").findElement(By.cssSelector("form.api-inline-form"));
        assertTrue(PrimeSelenium.hasCssClass(addedForm, "not-draggable"));

        kanban.removeBoard("done");
        assertFalse(kanban.hasBoard("done"));
        assertNull(kanban.findBoard("done"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Kanban: deferred rendering initializes cleanly when dialog opens")
    void deferredRenderingInsideDialog(final Page page) {
        final Kanban kanban = page.dialogKanban;
        assertFalse(kanban.isReady());

        page.openDialog.click();
        kanban.waitForReady();

        assertTrue(kanban.isReady());
        assertEquals(2, kanban.getBoards().size());
        assertTrue(kanban.getItem("d1").isDisplayed());
        assertTrue(kanban.getItem("d2").isDisplayed());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:layoutKanban")
        Kanban layoutKanban;

        @FindBy(id = "form:enableResponsive")
        CommandButton enableResponsive;

        @FindBy(id = "form:extenderKanban")
        Kanban extenderKanban;

        @FindBy(id = "form:apiKanban")
        Kanban apiKanban;

        @FindBy(id = "form:openDialogButton")
        CommandButton openDialog;

        @FindBy(id = "form:dialogKanban")
        Kanban dialogKanban;

        @Override
        public String getLocation() {
            return "kanban/kanban003.xhtml";
        }
    }
}
