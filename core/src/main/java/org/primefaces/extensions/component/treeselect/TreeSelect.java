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
package org.primefaces.extensions.component.treeselect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.el.ValueExpression;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.PhaseId;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.component.api.UITree;
import org.primefaces.component.tree.UITreeNode;
import org.primefaces.event.NodeCollapseEvent;
import org.primefaces.event.NodeExpandEvent;
import org.primefaces.event.NodeSelectEvent;
import org.primefaces.event.NodeUnselectEvent;
import org.primefaces.extensions.util.Constants;
import org.primefaces.model.LazyTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.MessageFactory;

/**
 * <code>TreeSelect</code> is a form component to choose from hierarchical data.
 * <p>
 * Note: {@code TreeSelect} renders the loaded tree structure client-side for immediate overlay display and client-side filtering; lazy on-demand node loading
 * ({@link org.primefaces.model.LazyTreeNode}) is not supported and unloaded lazy subtrees are skipped during rendering.
 *
 * @since 17.0.0
 */
@FacesComponent(value = TreeSelect.COMPONENT_TYPE, namespace = TreeSelect.COMPONENT_FAMILY)
@FacesComponentInfo(name = "treeSelect", description = "TreeSelect is a form component to choose from hierarchical data.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
@ResourceDependency(library = Constants.LIBRARY, name = "treeselect/treeselect.css")
@ResourceDependency(library = Constants.LIBRARY, name = "treeselect/treeselect.js")
public class TreeSelect extends TreeSelectBaseImpl {

    public static final String CONTAINER_CLASS = "p-treeselect p-component p-inputwrapper";
    public static final String LABEL_CONTAINER_CLASS = "p-treeselect-label-container";
    public static final String LABEL_CLASS = "p-treeselect-label";
    public static final String LABEL_EMPTY_CLASS = "p-treeselect-label-empty";
    public static final String LABEL_PLACEHOLDER_CLASS = "p-placeholder";
    public static final String TOKEN_CLASS = "p-treeselect-token p-chip";
    public static final String TOKEN_LABEL_CLASS = "p-treeselect-token-label p-chip-text";
    public static final String TOKEN_REMOVE_ICON_CLASS = "p-treeselect-token-icon p-chip-remove-icon p-icon p-icon-close";
    public static final String CLEAR_ICON_CLASS = "p-treeselect-clear-icon p-icon p-icon-close";
    public static final String TRIGGER_CLASS = "p-treeselect-trigger";
    public static final String TRIGGER_ICON_CLASS = "p-treeselect-trigger-icon p-icon p-icon-dropdown";
    public static final String PANEL_CLASS = "p-treeselect-panel p-component p-component-content p-hidden p-input-overlay";
    public static final String HEADER_CLASS = "p-treeselect-header";
    public static final String FILTER_CONTAINER_CLASS = "p-treeselect-filter-container";
    public static final String FILTER_INPUT_CLASS = "p-treeselect-filter p-inputfield p-inputtext p-component p-state-default";
    public static final String FILTER_ICON_CLASS = "p-treeselect-filter-icon p-icon p-icon-search";
    public static final String CLOSE_BUTTON_CLASS = "p-treeselect-close";
    public static final String CLOSE_ICON_CLASS = "p-treeselect-close-icon p-icon p-icon-close";
    public static final String ITEMS_WRAPPER_CLASS = "p-treeselect-items-wrapper";
    public static final String EMPTY_MESSAGE_CLASS = "p-treeselect-empty-message";
    public static final String FOOTER_CLASS = "p-treeselect-footer";
    public static final String TREE_CLASS = "p-tree p-component p-noborder";
    public static final String TREE_RTL_CLASS = "p-tree p-tree-rtl p-component p-noborder";

    private static final String DEFAULT_VAR = "org.primefaces.extensions.TreeSelect.node";

    private transient Map<String, UITreeNode> nodes;
    private transient boolean localSelectionSet;

    /**
     * Returns the iteration variable name, falling back to an internal default so {@code UITree.setRowKey} never passes a {@code null} key to the request map
     * on MyFaces or Mojarra.
     *
     * @return the effective variable name
     */
    @Override
    public String getVar() {
        final String var = super.getVar();
        return var != null ? var : DEFAULT_VAR;
    }

    /**
     * Returns the effective selection mode, defaulting to {@code "single"}.
     *
     * @return the selection mode
     */
    @Override
    public String getSelectionMode() {
        final String mode = super.getSelectionMode();
        return mode == null ? "single" : mode;
    }

    /**
     * Returns the client ID of the hidden accessible focusable element.
     *
     * @return the focus input client ID
     */
    @Override
    public String getInputClientId() {
        return getClientId(getFacesContext()) + "_focus";
    }

    /**
     * Returns the client ID of the validatable hidden selection input element.
     *
     * @return the selection input client ID
     */
    @Override
    public String getValidatableInputClientId() {
        return getClientId(getFacesContext()) + "_selection";
    }

    /**
     * Returns the client ID of the overlay panel element.
     *
     * @return the panel client ID
     */
    public String getPanelClientId() {
        return getClientId(getFacesContext()) + "_panel";
    }

    /**
     * Returns a map of child {@link UITreeNode} components keyed by node type.
     *
     * @return map of node types to {@link UITreeNode} instances
     */
    public Map<String, UITreeNode> getTreeNodes() {
        if (nodes == null) {
            nodes = new HashMap<>();
            final List<UIComponent> children = getChildren();
            for (int i = 0; i < children.size(); i++) {
                final UIComponent child = children.get(i);
                if (child instanceof UITreeNode node) {
                    nodes.put(node.getType(), node);
                }
            }
        }
        return nodes;
    }

    /**
     * Resolves the {@link UITreeNode} template for the given node type, falling back to {@code "default"} when defined.
     *
     * @param type the tree node type
     * @return matching {@link UITreeNode}, or {@code null} if no {@link UITreeNode} children exist
     */
    public UITreeNode getUITreeNodeByType(final String type) {
        final Map<String, UITreeNode> treeNodes = getTreeNodes();
        if (treeNodes.isEmpty()) {
            return null;
        }
        final UITreeNode node = treeNodes.get(type);
        if (node != null) {
            return node;
        }
        return treeNodes.get("default");
    }

    /**
     * Returns whether the current request is a node expand or collapse request for this component.
     *
     * @param context the current {@link FacesContext}
     * @return {@code true} if expanding or collapsing a node
     */
    public boolean isToggleRequest(final FacesContext context) {
        final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        final String clientId = getClientId(context);
        return params.containsKey(clientId + "_expandNode") || params.containsKey(clientId + "_collapseNode");
    }

    /**
     * Finds a {@link TreeNode} by its row key without modifying request-scoped iteration variables.
     *
     * @param root the root {@link TreeNode}
     * @param rowKey the row key to locate
     * @return matching node, or {@code null} if not found
     */
    public TreeNode<?> findTreeNodeByRowKey(final TreeNode<?> root, final String rowKey) {
        if (root == null || rowKey == null) {
            return null;
        }
        return findTreeNode(root, rowKey);
    }

    @Override
    public void initPreselection() {
        final ValueExpression selectionVE = getValueExpression("selection");
        if (selectionVE != null && isSelectionEnabled()) {
            final TreeNode<?> root = getValue();
            if (root != null && !hasSelectedNode(root)) {
                final Object currentSelection = selectionVE.getValue(getFacesContext().getELContext());
                if (currentSelection != null) {
                    applySelectionToNodes(currentSelection);
                    return;
                }
            }
        }
        super.initPreselection();
    }

    private boolean hasSelectedNode(final TreeNode<?> node) {
        if (node == null || (node instanceof LazyTreeNode lazyNode && !lazyNode.isLoaded())) {
            return false;
        }
        final List<? extends TreeNode<?>> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            final TreeNode<?> child = children.get(i);
            if (child.isSelected() || hasSelectedNode(child)) {
                return true;
            }
        }
        return false;
    }

    private void applySelectionToNodes(final Object currentSelection) {
        if (currentSelection instanceof TreeNode<?> singleNode) {
            singleNode.setSelected(true);
        }
        else if (currentSelection instanceof TreeNode<?>[] arrayNodes) {
            for (int i = 0; i < arrayNodes.length; i++) {
                if (arrayNodes[i] != null) {
                    arrayNodes[i].setSelected(true);
                }
            }
        }
        else if (currentSelection instanceof Collection<?> collection) {
            final Iterator<?> it = collection.iterator();
            while (it.hasNext()) {
                final Object item = it.next();
                if (item instanceof TreeNode<?> colNode) {
                    colNode.setSelected(true);
                }
            }
        }
    }

    @Override
    public List<TreeNode<?>> decodeSelectedNodes(final TreeNode<?> root, final String[] selectedRowKeys, final Object currentSelection) {
        final Set<TreeNode<?>> previous = new HashSet<>();
        if (currentSelection instanceof TreeNode<?> singleNode) {
            previous.add(singleNode);
        }
        else if (currentSelection instanceof TreeNode<?>[] arrayNodes) {
            for (int i = 0; i < arrayNodes.length; i++) {
                if (arrayNodes[i] != null) {
                    previous.add(arrayNodes[i]);
                }
            }
        }
        else if (currentSelection instanceof Collection<?> collection) {
            final Iterator<?> it = collection.iterator();
            while (it.hasNext()) {
                final Object item = it.next();
                if (item instanceof TreeNode<?> colNode) {
                    previous.add(colNode);
                }
            }
        }

        final Set<TreeNode<?>> selected = new LinkedHashSet<>();
        if (selectedRowKeys != null) {
            for (int i = 0; i < selectedRowKeys.length; i++) {
                final TreeNode<?> node = findTreeNodeByRowKey(root, selectedRowKeys[i]);
                if (node != null && (node.isSelectable() || previous.contains(node))) {
                    selected.add(node);
                }
            }
        }

        if (isCheckboxSelectionMode()) {
            final Iterator<TreeNode<?>> it = previous.iterator();
            while (it.hasNext()) {
                final TreeNode<?> prevNode = it.next();
                if (prevNode.isSelectable()) {
                    continue;
                }
                final TreeNode<?> matched = findTreeNodeByRowKey(root, prevNode.getRowKey());
                if (matched != null && matched.equals(prevNode) && !matched.isSelectable()) {
                    selected.add(matched);
                }
            }
        }

        return new ArrayList<>(selected);
    }

    @Override
    public void queueEvent(final FacesEvent event) {
        final FacesContext context = getFacesContext();
        if (ComponentUtils.isRequestSource(this, context) && event instanceof AjaxBehaviorEvent behaviorEvent) {
            final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            final String clientId = getClientId(context);
            final TreeNode<?> root = getValue();
            FacesEvent wrapperEvent = null;

            if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.select)) {
                final TreeNode<?> selectedNode = findTreeNodeByRowKey(root, params.get(clientId + "_instantSelection"));
                wrapperEvent = new NodeSelectEvent(this, behaviorEvent.getBehavior(), selectedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.unselect)) {
                final TreeNode<?> unselectedNode = findTreeNodeByRowKey(root, params.get(clientId + "_instantUnselection"));
                wrapperEvent = new NodeUnselectEvent(this, behaviorEvent.getBehavior(), unselectedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.expand)) {
                final TreeNode<?> expandedNode = findTreeNodeByRowKey(root, params.get(clientId + "_expandNode"));
                if (expandedNode != null) {
                    expandedNode.setExpanded(true);
                }
                wrapperEvent = new NodeExpandEvent(this, behaviorEvent.getBehavior(), expandedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.collapse)) {
                final TreeNode<?> collapsedNode = findTreeNodeByRowKey(root, params.get(clientId + "_collapseNode"));
                if (collapsedNode != null) {
                    collapsedNode.setExpanded(false);
                }
                wrapperEvent = new NodeCollapseEvent(this, behaviorEvent.getBehavior(), collapsedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.clear)) {
                wrapperEvent = behaviorEvent;
            }

            if (wrapperEvent != null) {
                wrapperEvent.setPhaseId(behaviorEvent.getPhaseId());
                super.queueEvent(wrapperEvent);
                return;
            }
        }
        super.queueEvent(event);
    }

    @Override
    public void processDecodes(final FacesContext context) {
        if (!isRendered() || isDisabled() || isReadonly()) {
            return;
        }
        if (isToggleRequest(context)) {
            decode(context);
        }
        else {
            super.processDecodes(context);
        }
    }

    @Override
    public void processValidators(final FacesContext context) {
        if (!isRendered() || isDisabled() || isReadonly() || isToggleRequest(context)) {
            return;
        }
        super.processValidators(context);
    }

    @Override
    protected void validateSelection(final FacesContext context) {
        if (!isSelectionEnabled() || !isRequired()) {
            return;
        }

        final Object localSelection = getLocalSelectedNodes();
        final boolean valid;
        if (isMultipleSelectionMode()) {
            if (localSelection instanceof TreeNode<?>[] arrayNodes) {
                valid = arrayNodes.length > 0;
            }
            else if (localSelection instanceof Collection<?> collection) {
                valid = !collection.isEmpty();
            }
            else {
                valid = false;
            }
        }
        else {
            valid = localSelection != null;
        }

        if (!valid) {
            final String requiredMessageStr = getRequiredMessage();
            final FacesMessage message;
            if (requiredMessageStr != null) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, requiredMessageStr, requiredMessageStr);
            }
            else {
                message = MessageFactory.getFacesMessage(context, UITree.REQUIRED_MESSAGE_ID, FacesMessage.SEVERITY_ERROR, getClientId(context));
            }
            context.addMessage(getClientId(context), message);
            context.validationFailed();
            context.renderResponse();
        }
    }

    /**
     * Returns whether a selection value was decoded for this component during the current request, allowing an explicitly cleared single selection
     * ({@code null}) to be distinguished from "not submitted".
     *
     * @return {@code true} if a local selection was decoded during this request
     */
    public boolean isLocalSelectionSet() {
        return localSelectionSet;
    }

    /**
     * Marks whether a local selection value was decoded during the current request.
     *
     * @param localSelectionSet {@code true} when a selection parameter was decoded
     */
    public void setLocalSelectionSet(final boolean localSelectionSet) {
        this.localSelectionSet = localSelectionSet;
    }

    @Override
    public void updateSelection(final FacesContext context) {
        super.updateSelection(context);
        if (getValueExpression("selection") != null) {
            localSelectionSet = false;
        }
    }

    @Override
    public void processUpdates(final FacesContext context) {
        // expand/collapse requests skip validation, so they must not write the selection to the model either
        if (!isRendered() || isDisabled() || isReadonly() || isToggleRequest(context)) {
            return;
        }
        super.processUpdates(context);
    }

    @Override
    protected void processColumnChildren(final FacesContext context, final PhaseId phaseId, final TreeNode<?> root, final String nodeKey) {
        if (nodeKey == null || getTreeNodes().isEmpty()) {
            return;
        }
        final TreeNode<?> treeNode = findTreeNodeByRowKey(root, nodeKey);
        if (treeNode == null) {
            return;
        }
        final boolean bindVar = getVar() != null;
        if (bindVar) {
            setRowKey(root, nodeKey);
        }

        final String rawType = treeNode.getType();
        final String treeNodeType = rawType != null ? rawType : "default";
        final UITreeNode uiTreeNode = getUITreeNodeByType(treeNodeType);
        if (uiTreeNode == null || !uiTreeNode.isRendered()) {
            return;
        }

        final List<UIComponent> grandKids = uiTreeNode.getChildren();
        for (int j = 0; j < grandKids.size(); j++) {
            final UIComponent grandKid = grandKids.get(j);
            if (!grandKid.isRendered()) {
                continue;
            }

            if (phaseId == PhaseId.APPLY_REQUEST_VALUES) {
                grandKid.processDecodes(context);
            }
            else if (phaseId == PhaseId.PROCESS_VALIDATIONS) {
                grandKid.processValidators(context);
            }
            else if (phaseId == PhaseId.UPDATE_MODEL_VALUES) {
                grandKid.processUpdates(context);
            }
            else {
                throw new IllegalArgumentException();
            }
        }
    }

    @Override
    public Object saveState(final FacesContext context) {
        nodes = null;
        return super.saveState(context);
    }
}
