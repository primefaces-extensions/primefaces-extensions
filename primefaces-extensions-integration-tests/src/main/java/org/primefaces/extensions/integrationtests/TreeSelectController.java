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
package org.primefaces.extensions.integrationtests;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.event.NodeSelectEvent;
import org.primefaces.event.NodeUnselectEvent;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

@Named
@ViewScoped
public class TreeSelectController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final TreeNode<String> singleRoot;
    private TreeNode<String> selectedSingle;

    private final TreeNode<String> multipleRoot;
    private List<TreeNode<String>> selectedMultiple;

    private final TreeNode<String> checkboxRoot;
    private TreeNode<String>[] selectedCheckbox;

    private final TreeNode<String> filterLenientRoot;
    private TreeNode<String> selectedFilterLenient;

    private final TreeNode<String> filterStrictRoot;
    private TreeNode<String> selectedFilterStrict;

    private final TreeNode<String> requiredRoot;
    private TreeNode<String> selectedRequired;

    private String lastEvent = "";
    private int selectCount;
    private int clearCount;
    private String submittedSingle = "";
    private String submittedMultiple = "";
    private String submittedCheckbox = "";
    private String submittedRequired = "";

    public TreeSelectController() {
        singleRoot = buildTree();
        multipleRoot = buildTree();
        selectedMultiple = new ArrayList<>();
        checkboxRoot = buildCheckboxTree();
        filterLenientRoot = buildTree();
        filterStrictRoot = buildTree();
        requiredRoot = buildTree();
    }

    private TreeNode<String> buildTree() {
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

        final TreeNode<String> movies = new DefaultTreeNode<>("Movies", root);
        new DefaultTreeNode<>("Scarface", movies);
        new DefaultTreeNode<>("Goodfellas", movies);

        return root;
    }

    private TreeNode<String> buildCheckboxTree() {
        final TreeNode<String> root = new CheckboxTreeNode<>("Root", null);

        final TreeNode<String> documents = new CheckboxTreeNode<>("Documents", root);
        new CheckboxTreeNode<>("Expenses.doc", documents);
        new CheckboxTreeNode<>("Resume.doc", documents);

        final TreeNode<String> events = new CheckboxTreeNode<>("Events", root);
        new CheckboxTreeNode<>("Meeting", events);
        new CheckboxTreeNode<>("Product Launch", events);

        return root;
    }

    public void onNodeSelect(final NodeSelectEvent event) {
        selectCount++;
        lastEvent = "select:" + (event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onNodeUnselect(final NodeUnselectEvent event) {
        lastEvent = "unselect:" + (event.getTreeNode() != null ? String.valueOf(event.getTreeNode().getData()) : "");
    }

    public void onClear(final AjaxBehaviorEvent event) {
        clearCount++;
        lastEvent = "clear";
    }

    public void submitSingle() {
        submittedSingle = selectedSingle != null ? String.valueOf(selectedSingle.getData()) : "NONE";
    }

    public void submitMultiple() {
        submittedMultiple = joinNodes(selectedMultiple);
    }

    public void submitCheckbox() {
        if (selectedCheckbox == null || selectedCheckbox.length == 0) {
            submittedCheckbox = "NONE";
            return;
        }
        final List<TreeNode<String>> list = new ArrayList<>(selectedCheckbox.length);
        for (int i = 0; i < selectedCheckbox.length; i++) {
            list.add(selectedCheckbox[i]);
        }
        submittedCheckbox = joinNodes(list);
    }

    public void submitRequired() {
        submittedRequired = selectedRequired != null ? String.valueOf(selectedRequired.getData()) : "NONE";
    }

    private String joinNodes(final List<TreeNode<String>> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return "NONE";
        }
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nodes.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(nodes.get(i).getData());
        }
        return sb.toString();
    }

    public TreeNode<String> getSingleRoot() {
        return singleRoot;
    }

    public TreeNode<String> getSelectedSingle() {
        return selectedSingle;
    }

    public void setSelectedSingle(final TreeNode<String> selectedSingle) {
        this.selectedSingle = selectedSingle;
    }

    public TreeNode<String> getMultipleRoot() {
        return multipleRoot;
    }

    public List<TreeNode<String>> getSelectedMultiple() {
        return selectedMultiple;
    }

    public void setSelectedMultiple(final List<TreeNode<String>> selectedMultiple) {
        this.selectedMultiple = selectedMultiple;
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

    public TreeNode<String> getRequiredRoot() {
        return requiredRoot;
    }

    public TreeNode<String> getSelectedRequired() {
        return selectedRequired;
    }

    public void setSelectedRequired(final TreeNode<String> selectedRequired) {
        this.selectedRequired = selectedRequired;
    }

    public String getLastEvent() {
        return lastEvent;
    }

    public int getSelectCount() {
        return selectCount;
    }

    public int getClearCount() {
        return clearCount;
    }

    public String getSubmittedSingle() {
        return submittedSingle;
    }

    public String getSubmittedMultiple() {
        return submittedMultiple;
    }

    public String getSubmittedCheckbox() {
        return submittedCheckbox;
    }

    public String getSubmittedRequired() {
        return submittedRequired;
    }
}
