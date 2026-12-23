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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

/**
 * Component wrapper for the PrimeFaces Extensions {@code pe:treeSelect}.
 */
public abstract class TreeSelect extends AbstractComponent {

    /**
     * Returns the overlay panel element associated with this component.
     *
     * @return the panel element
     */
    public WebElement getPanel() {
        return getWebDriver().findElement(By.id(getId() + "_panel"));
    }

    /**
     * Returns whether the overlay panel is currently visible.
     *
     * @return {@code true} if visible
     */
    public boolean isPanelVisible() {
        return getPanel().isDisplayed();
    }

    /**
     * Opens the overlay panel using the client-side widget API and waits until it is visible.
     */
    public void show() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".show();");
        PrimeSelenium.waitGui().until(driver -> isPanelVisible());
    }

    /**
     * Hides the overlay panel using the client-side widget API and waits until it is hidden.
     */
    public void hide() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".hide();");
        PrimeSelenium.waitGui().until(driver -> !isPanelVisible());
    }

    /**
     * Clicks the dropdown trigger element.
     */
    public void clickTrigger() {
        getRoot().findElement(By.cssSelector(".p-treeselect-trigger")).click();
    }

    /**
     * Returns the current displayed label text.
     *
     * @return the label text
     */
    public String getLabel() {
        return getRoot().findElement(By.cssSelector(".p-treeselect-label")).getText();
    }

    /**
     * Returns the text labels of rendered chip tokens.
     *
     * @return list of chip labels
     */
    public List<String> getChips() {
        final List<WebElement> tokens = getRoot().findElements(By.cssSelector(".p-treeselect-token-label"));
        final List<String> labels = new ArrayList<>(tokens.size());
        for (int i = 0; i < tokens.size(); i++) {
            labels.add(tokens.get(i).getText());
        }
        return labels;
    }

    /**
     * Removes the chip with the matching label by clicking its remove icon.
     *
     * @param label the chip label
     */
    public void removeChip(final String label) {
        final List<WebElement> tokens = getRoot().findElements(By.cssSelector(".p-treeselect-token"));
        for (int i = 0; i < tokens.size(); i++) {
            final WebElement token = tokens.get(i);
            final String text = token.findElement(By.cssSelector(".p-treeselect-token-label")).getText();
            if (label.equals(text)) {
                token.findElement(By.cssSelector(".p-treeselect-token-icon")).click();
                return;
            }
        }
        throw new IllegalArgumentException("No chip found with label: " + label);
    }

    /**
     * Clicks the clear icon.
     */
    public void clickClear() {
        getRoot().findElement(By.cssSelector(".p-treeselect-clear-icon")).click();
    }

    /**
     * Returns whether the clear icon is currently visible.
     *
     * @return {@code true} if present and displayed
     */
    public boolean isClearIconVisible() {
        final List<WebElement> icons = getRoot().findElements(By.cssSelector(".p-treeselect-clear-icon"));
        return !icons.isEmpty() && icons.get(0).isDisplayed();
    }

    /**
     * Finds a tree node element inside the panel by its {@code data-label} attribute.
     *
     * @param label the node label
     * @return the matching {@code li.p-treenode} element
     */
    public WebElement getTreeNode(final String label) {
        return getPanel().findElement(By.cssSelector("li.p-treenode[data-label=\"" + escapeCssValue(label) + "\"]"));
    }

    /**
     * Clicks the node content element to select or toggle the node.
     *
     * @param label the node label
     */
    public void selectNode(final String label) {
        final WebElement content = getTreeNode(label).findElement(By.cssSelector(":scope > .p-treenode-content"));
        PrimeSelenium.waitGui().until(ExpectedConditions.elementToBeClickable(content));
        content.click();
    }

    /**
     * Clicks the expand/collapse toggler of a parent node.
     *
     * @param label the node label
     */
    public void toggleNode(final String label) {
        final WebElement toggler = getTreeNode(label).findElement(By.cssSelector(":scope > .p-treenode-content > .p-tree-toggler"));
        PrimeSelenium.waitGui().until(ExpectedConditions.elementToBeClickable(toggler));
        toggler.click();
    }

    /**
     * Returns whether the node with the given label is selected.
     *
     * @param label the node label
     * @return {@code true} if selected
     */
    public boolean isNodeSelected(final String label) {
        final String classes = getTreeNode(label).getAttribute("class");
        return classes != null && Arrays.asList(classes.split("\\s+")).contains("p-treenode-selected");
    }

    /**
     * Returns whether the node with the given label is in an indeterminate checkbox state.
     *
     * @param label the node label
     * @return {@code true} if partially selected
     */
    public boolean isNodeIndeterminate(final String label) {
        final WebElement node = getTreeNode(label);
        final String classes = node.getAttribute("class");
        final boolean hasPartialClass = classes != null && Arrays.asList(classes.split("\\s+")).contains("p-treenode-hasselected");
        final boolean hasIndeterminateIcon = !node.findElements(By.cssSelector(":scope > .p-treenode-content .p-checkbox-indeterminate-icon")).isEmpty();
        return hasPartialClass && hasIndeterminateIcon;
    }

    /**
     * Returns whether the node with the given label is expanded.
     *
     * @param label the node label
     * @return {@code true} if {@code aria-expanded="true"}
     */
    public boolean isNodeExpanded(final String label) {
        return "true".equals(getTreeNode(label).getAttribute("aria-expanded"));
    }

    /**
     * Returns whether the node with the given label is visible (not filtered out and displayed).
     *
     * @param label the node label
     * @return {@code true} if visible
     */
    public boolean isNodeVisible(final String label) {
        final WebElement node = getTreeNode(label);
        final String classes = node.getAttribute("class");
        final boolean hidden = classes != null && Arrays.asList(classes.split("\\s+")).contains("p-treenode-hidden");
        return !hidden && node.isDisplayed();
    }

    /**
     * Returns the filter input element in the overlay header.
     *
     * @return the filter input element
     */
    public WebElement getFilterInput() {
        return getPanel().findElement(By.cssSelector(".p-treeselect-filter"));
    }

    /**
     * Enters a filter query into the filter input.
     *
     * @param query the query string
     */
    public void filter(final String query) {
        final WebElement input = getFilterInput();
        input.clear();
        if (query != null && !query.isEmpty()) {
            input.sendKeys(query);
        }
        else {
            PrimeSelenium.executeScript(getClientComponentScript() + ".filter('');");
        }
    }

    /**
     * Returns whether the empty message is currently visible.
     *
     * @return {@code true} if visible
     */
    public boolean isEmptyMessageVisible() {
        final WebElement msg = getPanel().findElement(By.cssSelector(".p-treeselect-empty-message"));
        final String classes = msg.getAttribute("class");
        final boolean hidden = classes != null && Arrays.asList(classes.split("\\s+")).contains("p-hidden");
        return !hidden && msg.isDisplayed();
    }

    /**
     * Clears the selection using the client-side widget API.
     */
    public void clear() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".clear();");
    }

    /**
     * Expands all nodes using the client-side widget API.
     */
    public void expandAll() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".expandAll();");
    }

    /**
     * Collapses all nodes using the client-side widget API.
     */
    public void collapseAll() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".collapseAll();");
    }

    /**
     * Disables the component using the client-side widget API.
     */
    public void disable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".disable();");
    }

    /**
     * Enables the component using the client-side widget API.
     */
    public void enable() {
        PrimeSelenium.executeScript(getClientComponentScript() + ".enable();");
    }

    /**
     * Returns the selected row keys from the client-side widget API.
     *
     * @return list of selected row keys
     */
    @SuppressWarnings("unchecked")
    public List<String> getSelectedKeys() {
        final Object result = PrimeSelenium.executeScript("return " + getClientComponentScript() + ".getSelectedKeys();");
        if (result instanceof List<?> list) {
            final List<String> keys = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                keys.add(String.valueOf(list.get(i)));
            }
            return keys;
        }
        return Collections.emptyList();
    }

    /**
     * Returns whether the component currently has the disabled state class.
     *
     * @return {@code true} if disabled
     */
    public boolean isDisabled() {
        return hasCssClass("p-state-disabled");
    }

    /**
     * Returns whether the component currently has the error/invalid state class.
     *
     * @return {@code true} if invalid
     */
    public boolean isInvalid() {
        return hasCssClass("p-state-error");
    }

    private boolean hasCssClass(final String cssClass) {
        final String classes = getRoot().getAttribute("class");
        return classes != null && Arrays.asList(classes.split("\\s+")).contains(cssClass);
    }

    private static String escapeCssValue(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
