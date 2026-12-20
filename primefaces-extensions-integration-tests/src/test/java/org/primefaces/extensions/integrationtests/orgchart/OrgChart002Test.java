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
package org.primefaces.extensions.integrationtests.orgchart;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.primefaces.extensions.integrationtests.AbstractPrimeExtensionsPageTest;
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;

public class OrgChart002Test extends AbstractPrimeExtensionsPageTest {

    @Test
    @DisplayName("OrgChart: graph datasource renders multi-parent nodes and edges")
    void graphDatasourceRendersMultiParent(Page page) {
        PrimeSelenium.waitGui().until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector(".orgchart.graph-chart .node")));

        assertEquals("9", PrimeSelenium.executeScript(
                    "return String(PF('orgChartGraphWidget').orgchart.getGraph().nodes.length);"));
        assertEquals("11", PrimeSelenium.executeScript(
                    "return String(PF('orgChartGraphWidget').orgchart.getGraph().edges.length);"));
        assertEquals("9", PrimeSelenium.executeScript(
                    "return String(PF('orgChartGraphWidget').orgchart.getGraph().nodes.filter(node => node.employeeId != null).length);"));
        assertEquals("9", PrimeSelenium.executeScript(
                    "return String(document.querySelectorAll('.orgchart.graph-chart .node').length);"));
        assertEquals("1", PrimeSelenium.executeScript(
                    "return String(document.querySelectorAll('.orgchart.graph-chart .node#shared').length);"));
        assertEquals("3", PrimeSelenium.executeScript(
                    "return String(document.querySelectorAll('.orgchart.graph-chart .graph-lines path[data-to=\"shared\"]').length);"));

        assertNoJavascriptErrors();
    }

    @Test
    @DisplayName("OrgChart: clicking a multi-parent node fires the click event")
    void clickMultiParentNode(Page page) {
        PrimeSelenium.waitGui().until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector(".orgchart.graph-chart .node#shared")));

        page.shared.click();
        PrimeSelenium.waitGui().until(ExpectedConditions.textToBe(By.id("form:clickedNode"), "shared"));

        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(css = ".orgchart.graph-chart .node#shared")
        WebElement shared;

        @Override
        public String getLocation() {
            return "orgchart/orgchart002.xhtml";
        }
    }
}
