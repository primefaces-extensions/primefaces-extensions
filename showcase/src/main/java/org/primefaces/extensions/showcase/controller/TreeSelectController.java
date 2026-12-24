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
package org.primefaces.extensions.showcase.controller;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.event.NodeCollapseEvent;
import org.primefaces.event.NodeExpandEvent;
import org.primefaces.event.NodeSelectEvent;
import org.primefaces.event.NodeUnselectEvent;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

/**
 * Backing bean for the TreeSelect showcase page.
 */
@Named
@ViewScoped
public class TreeSelectController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private TreeNode<FileEntry> basicRoot;
    private TreeNode<FileEntry> selectedBasic;

    private TreeNode<String> multipleCommaRoot;
    private TreeNode<String> multipleChipRoot;
    private TreeNode<String>[] selectedMultipleComma;
    private List<TreeNode<String>> selectedMultipleChip;

    private TreeNode<String> checkboxRoot;
    private TreeNode<String>[] selectedCheckbox;

    private TreeNode<String> filterLenientRoot;
    private TreeNode<String> selectedFilterLenient;

    private TreeNode<String> filterStrictRoot;
    private TreeNode<String> selectedFilterStrict;

    private TreeNode<String> facetRoot;
    private TreeNode<String> selectedFacet;

    private TreeNode<String> floatRoot;
    private TreeNode<String> validationRoot;
    private TreeNode<String> disabledRoot;
    private TreeNode<String> readonlyRoot;
    private TreeNode<String> selectedValidation;
    private TreeNode<String> selectedFloat;

    @PostConstruct
    public void init() {
        basicRoot = buildFileTree();
        multipleCommaRoot = buildCategoryTree();
        multipleChipRoot = buildCategoryTree();
        selectedMultipleChip = new ArrayList<>();
        checkboxRoot = buildCheckboxTree();
        filterLenientRoot = buildCategoryTree();
        filterStrictRoot = buildCategoryTree();
        facetRoot = buildCategoryTree();
        floatRoot = buildCategoryTree();
        validationRoot = buildCategoryTree();
        disabledRoot = buildCategoryTree();
        readonlyRoot = buildCategoryTree();
    }

    private TreeNode<FileEntry> buildFileTree() {
        final TreeNode<FileEntry> root = new DefaultTreeNode<>(new FileEntry("Files", "folder"), null);

        final TreeNode<FileEntry> documents = new DefaultTreeNode<>("folder", new FileEntry("Documents", "folder"), root);
        final TreeNode<FileEntry> work = new DefaultTreeNode<>("folder", new FileEntry("Work", "folder"), documents);
        new DefaultTreeNode<>("document", new FileEntry("Expenses.doc", "document"), work);
        new DefaultTreeNode<>("document", new FileEntry("Resume.doc", "document"), work);
        final TreeNode<FileEntry> home = new DefaultTreeNode<>("folder", new FileEntry("Home", "folder"), documents);
        new DefaultTreeNode<>("document", new FileEntry("Invoices.txt", "document"), home);

        final TreeNode<FileEntry> events = new DefaultTreeNode<>("folder", new FileEntry("Events", "folder"), root);
        new DefaultTreeNode<>("event", new FileEntry("Meeting", "event"), events);
        new DefaultTreeNode<>("event", new FileEntry("Product Launch", "event"), events);
        new DefaultTreeNode<>("event", new FileEntry("Report Review", "event"), events);

        final TreeNode<FileEntry> movies = new DefaultTreeNode<>("folder", new FileEntry("Movies", "folder"), root);
        final TreeNode<FileEntry> alPacino = new DefaultTreeNode<>("folder", new FileEntry("Al Pacino", "folder"), movies);
        new DefaultTreeNode<>("movie", new FileEntry("Scarface", "movie"), alPacino);
        new DefaultTreeNode<>("movie", new FileEntry("Serpico", "movie"), alPacino);
        final TreeNode<FileEntry> robertDeNiro = new DefaultTreeNode<>("folder", new FileEntry("Robert De Niro", "folder"), movies);
        new DefaultTreeNode<>("movie", new FileEntry("Goodfellas", "movie"), robertDeNiro);
        new DefaultTreeNode<>("movie", new FileEntry("Untouchables", "movie"), robertDeNiro);

        return root;
    }

    private TreeNode<String> buildCategoryTree() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);

        final TreeNode<String> documents = new DefaultTreeNode<>("Documents", root);
        final TreeNode<String> work = new DefaultTreeNode<>("Work", documents);
        new DefaultTreeNode<>("Expenses.doc", work);
        new DefaultTreeNode<>("Resume.doc", work);
        final TreeNode<String> home = new DefaultTreeNode<>("Home", documents);
        new DefaultTreeNode<>("Invoices.txt", home);

        final TreeNode<String> events = new DefaultTreeNode<>("Events", root);
        new DefaultTreeNode<>("Meeting", events);
        new DefaultTreeNode<>("Product Launch", events);
        new DefaultTreeNode<>("Report Review", events);

        final TreeNode<String> movies = new DefaultTreeNode<>("Movies", root);
        final TreeNode<String> alPacino = new DefaultTreeNode<>("Al Pacino", movies);
        new DefaultTreeNode<>("Scarface", alPacino);
        new DefaultTreeNode<>("Serpico", alPacino);
        final TreeNode<String> robertDeNiro = new DefaultTreeNode<>("Robert De Niro", movies);
        new DefaultTreeNode<>("Goodfellas", robertDeNiro);
        new DefaultTreeNode<>("Untouchables", robertDeNiro);

        return root;
    }

    private TreeNode<String> buildCheckboxTree() {
        final TreeNode<String> root = new CheckboxTreeNode<>("Root", null);

        final TreeNode<String> documents = new CheckboxTreeNode<>("Documents", root);
        final TreeNode<String> work = new CheckboxTreeNode<>("Work", documents);
        new CheckboxTreeNode<>("Expenses.doc", work);
        new CheckboxTreeNode<>("Resume.doc", work);
        final TreeNode<String> home = new CheckboxTreeNode<>("Home", documents);
        new CheckboxTreeNode<>("Invoices.txt", home);

        final TreeNode<String> events = new CheckboxTreeNode<>("Events", root);
        new CheckboxTreeNode<>("Meeting", events);
        new CheckboxTreeNode<>("Product Launch", events);
        new CheckboxTreeNode<>("Report Review", events);

        final TreeNode<String> movies = new CheckboxTreeNode<>("Movies", root);
        final TreeNode<String> alPacino = new CheckboxTreeNode<>("Al Pacino", movies);
        new CheckboxTreeNode<>("Scarface", alPacino);
        new CheckboxTreeNode<>("Serpico", alPacino);
        final TreeNode<String> robertDeNiro = new CheckboxTreeNode<>("Robert De Niro", movies);
        new CheckboxTreeNode<>("Goodfellas", robertDeNiro);
        new CheckboxTreeNode<>("Untouchables", robertDeNiro);

        return root;
    }

    public void onNodeSelect(final NodeSelectEvent event) {
        addMessage("Selected", event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onNodeUnselect(final NodeUnselectEvent event) {
        addMessage("Unselected", event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onNodeExpand(final NodeExpandEvent event) {
        addMessage("Expanded", event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onNodeCollapse(final NodeCollapseEvent event) {
        addMessage("Collapsed", event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onClear(final AjaxBehaviorEvent event) {
        addMessage("Cleared", "Selection has been cleared.");
    }

    public void submitValidation() {
        addMessage("Submitted", selectedValidation != null ? String.valueOf(selectedValidation.getData()) : "None");
    }

    private void addMessage(final String summary, final String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, summary, detail));
    }

    public TreeNode<FileEntry> getBasicRoot() {
        return basicRoot;
    }

    public TreeNode<FileEntry> getSelectedBasic() {
        return selectedBasic;
    }

    public void setSelectedBasic(final TreeNode<FileEntry> selectedBasic) {
        this.selectedBasic = selectedBasic;
    }

    public TreeNode<String> getMultipleCommaRoot() {
        return multipleCommaRoot;
    }

    public TreeNode<String> getMultipleChipRoot() {
        return multipleChipRoot;
    }

    public TreeNode<String>[] getSelectedMultipleComma() {
        return selectedMultipleComma;
    }

    public void setSelectedMultipleComma(final TreeNode<String>[] selectedMultipleComma) {
        this.selectedMultipleComma = selectedMultipleComma;
    }

    public List<TreeNode<String>> getSelectedMultipleChip() {
        return selectedMultipleChip;
    }

    public void setSelectedMultipleChip(final List<TreeNode<String>> selectedMultipleChip) {
        this.selectedMultipleChip = selectedMultipleChip;
    }

    public TreeNode<String> getCheckboxRoot() {
        return checkboxRoot;
    }

    public TreeNode<String>[] getSelectedCheckbox() {
        return selectedCheckbox;
    }

    public void setSelectedCheckbox(final TreeNode<String>[] selectedCheckbox) {
        this.selectedCheckbox = selectedCheckbox;
    }

    public TreeNode<String> getFilterLenientRoot() {
        return filterLenientRoot;
    }

    public TreeNode<String> getSelectedFilterLenient() {
        return selectedFilterLenient;
    }

    public void setSelectedFilterLenient(final TreeNode<String> selectedFilterLenient) {
        this.selectedFilterLenient = selectedFilterLenient;
    }

    public TreeNode<String> getFilterStrictRoot() {
        return filterStrictRoot;
    }

    public TreeNode<String> getSelectedFilterStrict() {
        return selectedFilterStrict;
    }

    public void setSelectedFilterStrict(final TreeNode<String> selectedFilterStrict) {
        this.selectedFilterStrict = selectedFilterStrict;
    }

    public TreeNode<String> getFacetRoot() {
        return facetRoot;
    }

    public TreeNode<String> getSelectedFacet() {
        return selectedFacet;
    }

    public void setSelectedFacet(final TreeNode<String> selectedFacet) {
        this.selectedFacet = selectedFacet;
    }

    public TreeNode<String> getFloatRoot() {
        return floatRoot;
    }

    public TreeNode<String> getValidationRoot() {
        return validationRoot;
    }

    public TreeNode<String> getDisabledRoot() {
        return disabledRoot;
    }

    public TreeNode<String> getReadonlyRoot() {
        return readonlyRoot;
    }

    public TreeNode<String> getSelectedValidation() {
        return selectedValidation;
    }

    public void setSelectedValidation(final TreeNode<String> selectedValidation) {
        this.selectedValidation = selectedValidation;
    }

    public TreeNode<String> getSelectedFloat() {
        return selectedFloat;
    }

    public void setSelectedFloat(final TreeNode<String> selectedFloat) {
        this.selectedFloat = selectedFloat;
    }

    /**
     * Simple hierarchical node payload used by the basic demo.
     */
    public static class FileEntry implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private final String name;
        private final String type;

        public FileEntry(final String name, final String type) {
            this.name = name;
            this.type = type;
        }

        public String getName() {
            return name;
        }

        public String getType() {
            return type;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
