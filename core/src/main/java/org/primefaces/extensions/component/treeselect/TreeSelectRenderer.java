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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.UITree;
import org.primefaces.component.tree.UITreeNode;
import org.primefaces.expression.SearchExpressionUtils;
import org.primefaces.extensions.util.Attrs;
import org.primefaces.model.TreeNode;
import org.primefaces.renderkit.CoreRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.EscapeUtils;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

/**
 * Renderer for {@link TreeSelect}.
 *
 * @since 17.0.0
 */
@FacesRenderer(rendererType = TreeSelect.DEFAULT_RENDERER, componentFamily = TreeSelect.COMPONENT_FAMILY)
@FacesRendererInfo
public class TreeSelectRenderer extends CoreRenderer<TreeSelect> {

    @Override
    public void decode(final FacesContext context, final TreeSelect component) {
        if (component.isDisabled() || component.isReadonly()) {
            return;
        }

        final TreeNode<?> root = component.getValue();
        final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        final String clientId = component.getClientId(context);

        if (root != null) {
            if (root.getPosition() == null && root.isLoaded()) {
                root.setPosition(UITree.ROOT_NODE_PATH);
                component.updateNodePositions(root);
            }

            final String expandKey = params.get(clientId + "_expandNode");
            if (expandKey != null) {
                final TreeNode<?> node = component.findTreeNodeByRowKey(root, expandKey);
                if (node != null) {
                    node.setExpanded(true);
                }
            }

            final String collapseKey = params.get(clientId + "_collapseNode");
            if (collapseKey != null) {
                final TreeNode<?> node = component.findTreeNodeByRowKey(root, collapseKey);
                if (node != null) {
                    node.setExpanded(false);
                }
            }

            if (!component.isToggleRequest(context)) {
                decodeSelection(context, component, root);
            }
        }

        decodeBehaviors(context, component);
    }

    /**
     * Decodes the submitted selection row keys and updates the component selection.
     *
     * @param context the current {@link FacesContext}
     * @param component the {@link TreeSelect} component
     * @param root the root {@link TreeNode}
     */
    protected void decodeSelection(final FacesContext context, final TreeSelect component, final TreeNode<?> root) {
        final Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        final String paramName = component.getValidatableInputClientId();
        if (!params.containsKey(paramName)) {
            return;
        }

        final boolean multiple = component.isMultipleSelectionMode();
        final Class<?> selectionType = component.getSelectionType();
        if (multiple && (selectionType == null || (!selectionType.isArray() && !List.class.isAssignableFrom(selectionType)))) {
            throw new FacesException("Multiple selection on TreeSelect '" + component.getClientId(context)
                        + "' requires a TreeNode[] or List<TreeNode<?>> selection binding.");
        }

        final String rawValue = params.get(paramName);
        String[] keys = isValueBlank(rawValue) ? new String[0] : rawValue.split(",");
        if (!multiple && keys.length > 1) {
            keys = new String[] {keys[0]};
        }

        final List<TreeNode<?>> selectedNodes = component.decodeSelectedNodes(root, keys, component.getSelection());
        if (multiple) {
            if (selectionType.isArray()) {
                component.setSelection(selectedNodes.toArray(new TreeNode<?>[selectedNodes.size()]));
            }
            else {
                component.setSelection(selectedNodes);
            }
        }
        else {
            component.setSelection(selectedNodes.isEmpty() ? null : selectedNodes.get(0));
        }
        component.setLocalSelectionSet(true);
    }

    @Override
    public void encodeEnd(final FacesContext context, final TreeSelect component) throws IOException {
        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void encodeMarkup(final FacesContext context, final TreeSelect component) throws IOException {
        final TreeNode<?> root = component.getValue();
        final List<TreeNode<?>> selectedNodes = new ArrayList<>();
        Set<TreeNode<?>> localSelectedSet = null;

        if (root != null) {
            final boolean initialRender = root.getPosition() == null;
            if (root.isLoaded()) {
                component.prepareModel();
            }
            localSelectedSet = resolveLocalSelectedSet(component);
            collectSelectedNodes(root, selectedNodes, localSelectedSet);
            if (initialRender && component.isAutoExpandSelected()) {
                expandSelectedAncestors(root, selectedNodes);
            }
        }

        encodeMarkup(context, component, root, selectedNodes, localSelectedSet);
    }

    protected void encodeMarkup(final FacesContext context, final TreeSelect component, final TreeNode<?> root,
                final List<TreeNode<?>> selectedNodes, final Set<TreeNode<?>> localSelectedSet) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);
        final boolean disabled = component.isDisabled();
        final boolean readonly = component.isReadonly();
        final boolean invalid = component.isInvalid() || !context.getMessageList(clientId).isEmpty();
        final boolean hasValue = !selectedNodes.isEmpty();
        final boolean chipDisplay = "chip".equals(component.getDisplay());
        final boolean rtl = component.isRTL();
        final boolean showClear = component.isShowClear();
        final boolean clearable = showClear && !disabled && !readonly;
        boolean hasClearableValue = false;
        for (int i = 0; i < selectedNodes.size(); i++) {
            if (selectedNodes.get(i).isSelectable()) {
                hasClearableValue = true;
                break;
            }
        }

        final String styleClass = getStyleClassBuilder(context)
                    .add(TreeSelect.CONTAINER_CLASS)
                    .add(chipDisplay, "p-treeselect-chip")
                    .add(clearable, "p-treeselect-clearable")
                    .add(rtl, "p-treeselect-rtl")
                    .add(disabled, "p-state-disabled")
                    .add(readonly, "p-state-readonly")
                    .add(invalid, "p-state-error")
                    .add(hasValue, "p-inputwrapper-filled")
                    .add(component.getStyleClass())
                    .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute(Attrs.CLASS, styleClass, "styleClass");
        if (component.getStyle() != null) {
            writer.writeAttribute(Attrs.STYLE, component.getStyle(), Attrs.STYLE);
        }

        encodeFocusInput(context, component, disabled, readonly, invalid);
        encodeSelectionHolder(context, component, selectedNodes);
        encodeLabelContainer(context, component, root, selectedNodes, chipDisplay, disabled || readonly);

        if (showClear) {
            encodeClearIcon(writer, hasClearableValue && clearable);
        }

        encodeTrigger(writer);
        encodePanel(context, component, root, localSelectedSet, rtl);

        writer.endElement("div");
    }

    private void encodeFocusInput(final FacesContext context, final TreeSelect component, final boolean disabled,
                final boolean readonly, final boolean invalid) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-hidden-accessible", null);

        writer.startElement("input", null);
        writer.writeAttribute("id", component.getInputClientId(), null);
        writer.writeAttribute("type", "text", null);
        writer.writeAttribute("readonly", "readonly", null);
        writer.writeAttribute("autocomplete", "off", null);
        writer.writeAttribute(HTML.ARIA_ROLE, "combobox", null);
        writer.writeAttribute(HTML.ARIA_HASPOPUP, "tree", null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, "false", null);
        writer.writeAttribute(HTML.ARIA_CONTROLS, clientId + "_list", null);
        writer.writeAttribute("tabindex", disabled ? "-1" : component.getTabindex(), null);

        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
            writer.writeAttribute(HTML.ARIA_DISABLED, "true", null);
        }
        if (readonly) {
            writer.writeAttribute(HTML.ARIA_READONLY, "true", null);
        }
        if (component.isRequired()) {
            writer.writeAttribute(HTML.ARIA_REQUIRED, "true", null);
        }
        if (invalid) {
            writer.writeAttribute(HTML.ARIA_INVALID, "true", null);
        }
        if (component.getAriaLabel() != null) {
            writer.writeAttribute(HTML.ARIA_LABEL, component.getAriaLabel(), null);
        }
        if (component.getAriaLabelledBy() != null) {
            writer.writeAttribute(HTML.ARIA_LABELLEDBY, component.getAriaLabelledBy(), null);
        }
        if (component.getAriaDescribedBy() != null) {
            writer.writeAttribute(HTML.ARIA_DESCRIBEDBY, component.getAriaDescribedBy(), null);
        }

        writer.endElement("input");
        writer.endElement("div");
    }

    private void encodeSelectionHolder(final FacesContext context, final TreeSelect component, final List<TreeNode<?>> selectedNodes) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String selectionId = component.getValidatableInputClientId();
        final StringBuilder selectedKeys = new StringBuilder();
        for (int i = 0; i < selectedNodes.size(); i++) {
            final String rowKey = component.getNodePath(selectedNodes.get(i));
            if (rowKey != null) {
                if (selectedKeys.length() > 0) {
                    selectedKeys.append(',');
                }
                selectedKeys.append(rowKey);
            }
        }

        writer.startElement("input", null);
        writer.writeAttribute("type", "hidden", null);
        writer.writeAttribute("id", selectionId, null);
        writer.writeAttribute("name", selectionId, null);
        writer.writeAttribute("value", selectedKeys.toString(), null);
        writer.writeAttribute("autocomplete", "off", null);
        writer.endElement("input");
    }

    private void encodeLabelContainer(final FacesContext context, final TreeSelect component, final TreeNode<?> root,
                final List<TreeNode<?>> selectedNodes, final boolean chipDisplay, final boolean readOnlyOrDisabled) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String placeholder = component.getPlaceholder();
        final boolean empty = selectedNodes.isEmpty();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.LABEL_CONTAINER_CLASS, null);

        final String labelClass = getStyleClassBuilder(context)
                    .add(TreeSelect.LABEL_CLASS)
                    .add(empty && LangUtils.isNotBlank(placeholder), TreeSelect.LABEL_PLACEHOLDER_CLASS)
                    .add(empty && LangUtils.isBlank(placeholder), TreeSelect.LABEL_EMPTY_CLASS)
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, labelClass, null);

        if (empty) {
            if (LangUtils.isNotBlank(placeholder)) {
                writer.writeText(placeholder, null);
            }
        }
        else if (chipDisplay) {
            for (int i = 0; i < selectedNodes.size(); i++) {
                final TreeNode<?> node = selectedNodes.get(i);
                final String nodeLabel = resolveNodeLabel(context, component, root, node);

                writer.startElement("div", null);
                writer.writeAttribute(Attrs.CLASS, TreeSelect.TOKEN_CLASS, null);
                writer.writeAttribute("data-rowkey", component.getNodePath(node), null);

                writer.startElement("span", null);
                writer.writeAttribute(Attrs.CLASS, TreeSelect.TOKEN_LABEL_CLASS, null);
                writer.writeText(nodeLabel, null);
                writer.endElement("span");

                if (!readOnlyOrDisabled && node.isSelectable()) {
                    writer.startElement("span", null);
                    writer.writeAttribute(Attrs.CLASS, TreeSelect.TOKEN_REMOVE_ICON_CLASS, null);
                    writer.writeAttribute(HTML.ARIA_ROLE, "button", null);
                    writer.writeAttribute("tabindex", "-1", null);
                    writer.writeAttribute(HTML.ARIA_LABEL, "Remove", null);
                    writer.endElement("span");
                }

                writer.endElement("div");
            }
        }
        else {
            final String separator = component.getLabelSeparator();
            final StringBuilder sb = new StringBuilder();
            for (int i = 0; i < selectedNodes.size(); i++) {
                if (i > 0) {
                    sb.append(separator);
                }
                sb.append(resolveNodeLabel(context, component, root, selectedNodes.get(i)));
            }
            writer.writeText(sb.toString(), null);
        }

        writer.endElement("div");
        writer.endElement("div");
    }

    private void encodeClearIcon(final ResponseWriter writer, final boolean hasValue) throws IOException {
        final String clearClass = hasValue ? TreeSelect.CLEAR_ICON_CLASS : TreeSelect.CLEAR_ICON_CLASS + " p-hidden";
        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, clearClass, null);
        writer.writeAttribute(HTML.ARIA_ROLE, "button", null);
        writer.writeAttribute("tabindex", "0", null);
        writer.writeAttribute(HTML.ARIA_LABEL, "Clear", null);
        writer.endElement("span");
    }

    private void encodeTrigger(final ResponseWriter writer) throws IOException {
        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.TRIGGER_CLASS, null);
        writer.writeAttribute(HTML.ARIA_ROLE, "button", null);
        writer.writeAttribute(HTML.ARIA_HASPOPUP, "tree", null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, "false", null);

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.TRIGGER_ICON_CLASS, null);
        writer.endElement("span");

        writer.endElement("div");
    }

    private void encodePanel(final FacesContext context, final TreeSelect component, final TreeNode<?> root,
                final Set<TreeNode<?>> localSelectedSet, final boolean rtl) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String clientId = component.getClientId(context);
        final String panelClass = getStyleClassBuilder(context)
                    .add(TreeSelect.PANEL_CLASS)
                    .add(component.getPanelStyleClass())
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute("id", component.getPanelClientId(), null);
        writer.writeAttribute(Attrs.CLASS, panelClass, null);
        if (component.getPanelStyle() != null) {
            writer.writeAttribute(Attrs.STYLE, component.getPanelStyle(), null);
        }

        final UIComponent headerFacet = component.getHeaderFacet();
        if (FacetUtils.shouldRenderFacet(headerFacet)) {
            writer.startElement("div", null);
            writer.writeAttribute(Attrs.CLASS, TreeSelect.HEADER_CLASS, null);
            headerFacet.encodeAll(context);
            writer.endElement("div");
        }
        if (component.isFilter()) {
            encodeHeader(writer, component);
        }

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.ITEMS_WRAPPER_CLASS, null);
        final String scrollHeight = component.getScrollHeight();
        if (LangUtils.isNotBlank(scrollHeight)) {
            writer.writeAttribute(Attrs.STYLE, "max-height:" + scrollHeight, null);
        }

        final String treeClass = getStyleClassBuilder(context)
                    .add(rtl ? TreeSelect.TREE_RTL_CLASS : TreeSelect.TREE_CLASS)
                    .add(component.isShowUnselectableCheckbox(), "p-tree-checkbox-all")
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, treeClass, null);

        writer.startElement("ul", null);
        writer.writeAttribute("id", clientId + "_list", null);
        writer.writeAttribute(Attrs.CLASS, "p-tree-container", null);
        writer.writeAttribute(HTML.ARIA_ROLE, "tree", null);
        writer.writeAttribute("aria-multiselectable", String.valueOf(component.isMultipleSelectionMode()), null);

        final boolean hasChildren = root != null
                    && root.isLoaded()
                    && root.getChildCount() > 0;
        if (hasChildren) {
            final List<? extends TreeNode<?>> children = root.getChildren();
            try {
                for (int i = 0; i < children.size(); i++) {
                    final TreeNode<?> child = children.get(i);
                    encodeTreeNode(context, component, root, child, component.childNodePath(root, child, i, null), localSelectedSet);
                }
            }
            finally {
                component.setNodePath(root, null);
            }
        }

        writer.endElement("ul");
        writer.endElement("div");

        encodeEmptyMessage(context, component, hasChildren);

        writer.endElement("div");

        final UIComponent footerFacet = component.getFooterFacet();
        if (FacetUtils.shouldRenderFacet(footerFacet)) {
            writer.startElement("div", null);
            writer.writeAttribute(Attrs.CLASS, TreeSelect.FOOTER_CLASS, null);
            footerFacet.encodeAll(context);
            writer.endElement("div");
        }

        writer.endElement("div");
    }

    private void encodeHeader(final ResponseWriter writer, final TreeSelect component) throws IOException {
        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.HEADER_CLASS, null);

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.FILTER_CONTAINER_CLASS, null);

        writer.startElement("input", null);
        writer.writeAttribute("type", "text", null);
        writer.writeAttribute("autocomplete", "off", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.FILTER_INPUT_CLASS, null);
        if (component.getFilterPlaceholder() != null) {
            writer.writeAttribute("placeholder", component.getFilterPlaceholder(), null);
        }
        if (component.isDisabled()) {
            writer.writeAttribute("disabled", "disabled", null);
        }
        writer.endElement("input");

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.FILTER_ICON_CLASS, null);
        writer.endElement("span");

        writer.endElement("div");

        writer.startElement("button", null);
        writer.writeAttribute("type", "button", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.CLOSE_BUTTON_CLASS, null);
        writer.writeAttribute(HTML.ARIA_LABEL, "Close", null);

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, TreeSelect.CLOSE_ICON_CLASS, null);
        writer.endElement("span");

        writer.endElement("button");
        writer.endElement("div");
    }

    private void encodeEmptyMessage(final FacesContext context, final TreeSelect component, final boolean hasChildren) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String emptyClass = hasChildren ? TreeSelect.EMPTY_MESSAGE_CLASS + " p-hidden" : TreeSelect.EMPTY_MESSAGE_CLASS;

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, emptyClass, null);

        final UIComponent emptyFacet = component.getEmptyMessageFacet();
        if (FacetUtils.shouldRenderFacet(emptyFacet)) {
            emptyFacet.encodeAll(context);
        }
        else if (component.getEmptyMessage() != null) {
            writer.writeText(component.getEmptyMessage(), null);
        }

        writer.endElement("div");
    }

    private void encodeTreeNode(final FacesContext context, final TreeSelect component, final TreeNode<?> root,
                final TreeNode<?> node, final String nodePath, final Set<TreeNode<?>> localSelectedSet) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        component.setRowNode(node, nodePath);
        final String nodeType = node.getType();
        final UITreeNode uiTreeNode = component.getUITreeNodeByType(nodeType);
        if (uiTreeNode != null && !uiTreeNode.isRendered()) {
            return;
        }
        final boolean isLeaf = node.isLeaf();
        final boolean expanded = node.isExpanded();
        final boolean selected = localSelectedSet != null ? localSelectedSet.contains(node) : node.isSelected();
        final boolean partialSelected = !selected && (localSelectedSet == null || !localSelectedSet.isEmpty()) && node.isPartialSelected();
        final boolean checkboxMode = component.isCheckboxSelectionMode();
        final boolean selectable = node.isSelectable();
        final String label = resolveNodeLabel(context, component, root, node);

        final String liClass = getStyleClassBuilder(context)
                    .add("p-treenode")
                    .add(isLeaf ? "p-treenode-leaf" : "p-treenode-parent")
                    .add(selected, "p-treenode-selected")
                    .add(!selected && partialSelected, "p-treenode-hasselected")
                    .add(!selected && !partialSelected, "p-treenode-unselected")
                    .add(uiTreeNode != null ? uiTreeNode.getStyleClass() : null)
                    .build();

        writer.startElement("li", null);
        writer.writeAttribute(Attrs.CLASS, liClass, null);
        writer.writeAttribute("data-rowkey", nodePath, null);
        writer.writeAttribute("data-nodetype", nodeType, null);
        writer.writeAttribute("data-label", label, null);
        writer.writeAttribute(HTML.ARIA_ROLE, "treeitem", null);
        if (!isLeaf) {
            writer.writeAttribute(HTML.ARIA_EXPANDED, String.valueOf(expanded), null);
        }
        writer.writeAttribute(HTML.ARIA_SELECTED, String.valueOf(selected), null);
        if (checkboxMode) {
            writer.writeAttribute(HTML.ARIA_CHECKED, partialSelected ? "mixed" : String.valueOf(selected), null);
        }
        if (uiTreeNode != null && uiTreeNode.getAriaLabel() != null) {
            writer.writeAttribute(HTML.ARIA_LABEL, uiTreeNode.getAriaLabel(), null);
        }

        final String contentClass = getStyleClassBuilder(context)
                    .add("p-treenode-content")
                    .add(selectable, "p-tree-selectable")
                    .add(selected && !checkboxMode, "p-state-highlight")
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, contentClass, null);

        if (isLeaf) {
            writer.startElement("span", null);
            writer.writeAttribute(Attrs.CLASS, "p-treenode-leaf-icon", null);
            writer.endElement("span");
        }
        else {
            writer.startElement("span", null);
            writer.writeAttribute(Attrs.CLASS, "p-tree-toggler p-icon p-tree-toggle-icon", null);
            writer.endElement("span");
        }

        if (checkboxMode) {
            encodeCheckbox(context, selected, partialSelected);
        }

        encodeNodeIcon(writer, uiTreeNode, expanded);

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, "p-treenode-label", null);
        writer.writeAttribute("tabindex", "-1", null);
        if (uiTreeNode != null && uiTreeNode.getChildCount() > 0) {
            uiTreeNode.encodeAll(context);
        }
        else {
            writer.writeText(label, null);
        }
        writer.endElement("span");

        writer.endElement("div");

        if (!isLeaf) {
            writer.startElement("ul", null);
            writer.writeAttribute(Attrs.CLASS, "p-treenode-children", null);
            writer.writeAttribute(HTML.ARIA_ROLE, "group", null);
            if (!expanded) {
                writer.writeAttribute(Attrs.STYLE, "display:none", null);
            }

            if (node.isLoaded()) {
                final List<? extends TreeNode<?>> children = node.getChildren();
                for (int i = 0; i < children.size(); i++) {
                    final TreeNode<?> child = children.get(i);
                    encodeTreeNode(context, component, root, child, component.childNodePath(root, child, i, nodePath), localSelectedSet);
                }
            }

            writer.endElement("ul");
        }

        writer.endElement("li");
    }

    private void encodeCheckbox(final FacesContext context, final boolean selected, final boolean partialSelected) throws IOException {
        final ResponseWriter writer = context.getResponseWriter();
        final String boxClass = getStyleClassBuilder(context)
                    .add("p-checkbox-box p-component")
                    .add(selected, "p-state-active")
                    .build();
        final String iconClass = getStyleClassBuilder(context)
                    .add("p-icon p-checkbox-icon")
                    .add(selected, "p-checkbox-checked-icon")
                    .add(!selected && partialSelected, "p-checkbox-indeterminate-icon")
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, "p-checkbox p-selection", null);

        writer.startElement("div", null);
        writer.writeAttribute(Attrs.CLASS, boxClass, null);

        writer.startElement("span", null);
        writer.writeAttribute(Attrs.CLASS, iconClass, null);
        writer.endElement("span");

        writer.endElement("div");
        writer.endElement("div");
    }

    private void encodeNodeIcon(final ResponseWriter writer, final UITreeNode uiTreeNode, final boolean expanded) throws IOException {
        if (uiTreeNode == null) {
            return;
        }
        String icon = uiTreeNode.getIcon();
        if (icon == null) {
            icon = expanded ? uiTreeNode.getExpandedIcon() : uiTreeNode.getCollapsedIcon();
        }
        if (icon != null) {
            writer.startElement("span", null);
            writer.writeAttribute(Attrs.CLASS, HTML.CUSTOM_ICON_CLASS + " p-treenode-icon " + icon, null);
            writer.endElement("span");
        }
    }

    /**
     * Resolves the display label for a tree node using {@code itemLabel} when configured, or {@code String.valueOf(data)}.
     *
     * @param context the current {@link FacesContext}
     * @param component the {@link TreeSelect} component
     * @param root the root {@link TreeNode}
     * @param node the node whose label to resolve
     * @return the resolved label string (never {@code null})
     */
    protected String resolveNodeLabel(final FacesContext context, final TreeSelect component, final TreeNode<?> root, final TreeNode<?> node) {
        if (node == null) {
            return "";
        }
        if (component.getValueExpression("itemLabel") != null) {
            if (component.getVar() != null) {
                final TreeNode<?> previousNode = component.getRowNode();
                final String previousNodePath = component.getNodePath();
                try {
                    final String nodePath = component.getNodePath(node);
                    component.setRowNode(node, nodePath != null ? nodePath : node.getPosition());
                    final String evaluated = component.getItemLabel();
                    return evaluated != null ? evaluated : "";
                }
                finally {
                    component.setRowNode(previousNode, previousNodePath);
                }
            }
            final String evaluated = component.getItemLabel();
            return evaluated != null ? evaluated : "";
        }
        final Object data = node.getData();
        return data != null ? data.toString() : "";
    }

    /**
     * Resolves the effective selection (decoded local selection first, then the bound {@code selection} value expression when present) into a set of
     * {@link TreeNode} instances, or {@code null} when neither exists so callers fall back to {@link TreeNode#isSelected()}.
     *
     * @param component the {@link TreeSelect} component
     * @return set of selected nodes, or {@code null} to fall back to {@link TreeNode#isSelected()}
     */
    protected Set<TreeNode<?>> resolveLocalSelectedSet(final TreeSelect component) {
        final Object localSelected = component.getLocalSelectedNodes();
        final Object effectiveSelection;
        if (localSelected != null || component.isLocalSelectionSet()) {
            effectiveSelection = localSelected;
        }
        else if (component.getValueExpression("selection") != null) {
            effectiveSelection = component.getSelection();
        }
        else {
            return null;
        }
        final Set<TreeNode<?>> result = new HashSet<>();
        if (effectiveSelection instanceof TreeNode<?> singleNode) {
            result.add(singleNode);
        }
        else if (effectiveSelection instanceof TreeNode<?>[] arrayNodes) {
            for (int i = 0; i < arrayNodes.length; i++) {
                if (arrayNodes[i] != null) {
                    result.add(arrayNodes[i]);
                }
            }
        }
        else if (effectiveSelection instanceof Collection<?> collection) {
            final Iterator<?> it = collection.iterator();
            while (it.hasNext()) {
                final Object item = it.next();
                if (item instanceof TreeNode<?> colNode) {
                    result.add(colNode);
                }
            }
        }
        return result;
    }

    /**
     * Collects selected nodes in pre-order traversal order.
     *
     * @param node current node to inspect
     * @param target accumulator list for selected nodes
     */
    protected void collectSelectedNodes(final TreeNode<?> node, final List<TreeNode<?>> target) {
        collectSelectedNodes(node, target, null);
    }

    /**
     * Collects selected nodes in pre-order traversal order, preferring {@code localSelectedSet} over {@link TreeNode#isSelected()} when provided.
     *
     * @param node current node to inspect
     * @param target accumulator list for selected nodes
     * @param localSelectedSet decoded local selection set, or {@code null} to read {@link TreeNode#isSelected()}
     */
    protected void collectSelectedNodes(final TreeNode<?> node, final List<TreeNode<?>> target, final Set<TreeNode<?>> localSelectedSet) {
        if (node == null || !node.isLoaded()) {
            return;
        }
        final List<? extends TreeNode<?>> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            final TreeNode<?> child = children.get(i);
            final boolean isSelected = localSelectedSet != null ? localSelectedSet.contains(child) : child.isSelected();
            if (isSelected) {
                target.add(child);
            }
            collectSelectedNodes(child, target, localSelectedSet);
        }
    }

    /**
     * Marks ancestor nodes (excluding the root) of the given selected nodes as expanded on the model.
     *
     * @param root the root {@link TreeNode}
     * @param selectedNodes the initially selected nodes
     */
    protected void expandSelectedAncestors(final TreeNode<?> root, final List<TreeNode<?>> selectedNodes) {
        for (int i = 0; i < selectedNodes.size(); i++) {
            TreeNode<?> parent = selectedNodes.get(i).getParent();
            while (parent != null && parent != root) {
                parent.setExpanded(true);
                parent = parent.getParent();
            }
        }
    }

    protected void encodeScript(final FacesContext context, final TreeSelect component) throws IOException {
        final ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init("ExtTreeSelect", component);
        wb.attr("selectionMode", component.getSelectionMode(), "single");
        wb.attr("display", component.getDisplay(), "comma");
        wb.attr("labelSeparator", component.getLabelSeparator(), ", ");
        wb.attr("placeholder", component.getPlaceholder(), null);
        wb.attr("showClear", component.isShowClear(), false);
        wb.attr("disabled", component.isDisabled(), false);
        wb.attr("readonly", component.isReadonly(), false);
        wb.attr("filter", component.isFilter(), false);
        wb.attr("filterMatchMode", component.getFilterMatchMode(), "contains");
        wb.attr("filterMode", component.getFilterMode(), "lenient");
        wb.attr("filterCaseSensitive", component.isFilterCaseSensitive(), false);
        wb.attr("filterInputAutoFocus", component.isFilterInputAutoFocus(), true);
        wb.attr("resetFilterOnHide", component.isResetFilterOnHide(), false);
        wb.attr("metaKeySelection", component.isMetaKeySelection(), false);
        wb.attr("propagateUp", component.isPropagateSelectionUp(), true);
        wb.attr("propagateDown", component.isPropagateSelectionDown(), true);
        wb.attr("tabindex", component.getTabindex(), "0");
        wb.attr("appendTo", SearchExpressionUtils.resolveOptionalClientIdForClientSide(context, component, component.getAppendTo()), null);

        encodeIconStates(component, wb);

        if (component.getOnShow() != null) {
            wb.callback("onShow", "function()", component.getOnShow());
        }
        if (component.getOnHide() != null) {
            wb.callback("onHide", "function()", component.getOnHide());
        }
        if (component.getOnChange() != null) {
            wb.callback("onChange", "function()", component.getOnChange());
        }

        encodeClientBehaviors(context, component);
        wb.finish();
    }

    private void encodeIconStates(final TreeSelect component, final ComponentScriptBuilder wb) throws IOException {
        final Map<String, UITreeNode> treeNodes = component.getTreeNodes();
        if (treeNodes.isEmpty()) {
            return;
        }
        final StringBuilder json = new StringBuilder();
        boolean hasState = false;
        for (final Map.Entry<String, UITreeNode> entry : treeNodes.entrySet()) {
            final UITreeNode uiTreeNode = entry.getValue();
            final String expandedIcon = uiTreeNode.getExpandedIcon();
            final String collapsedIcon = uiTreeNode.getCollapsedIcon();
            if (expandedIcon != null || collapsedIcon != null) {
                if (hasState) {
                    json.append(',');
                }
                else {
                    json.append('{');
                    hasState = true;
                }
                json.append('"').append(EscapeUtils.forJavaScriptAttribute(entry.getKey())).append("\":{");
                boolean needComma = false;
                if (expandedIcon != null) {
                    json.append("\"expandedIcon\":\"").append(EscapeUtils.forJavaScriptAttribute(expandedIcon)).append('"');
                    needComma = true;
                }
                if (collapsedIcon != null) {
                    if (needComma) {
                        json.append(',');
                    }
                    json.append("\"collapsedIcon\":\"").append(EscapeUtils.forJavaScriptAttribute(collapsedIcon)).append('"');
                }
                json.append('}');
            }
        }
        if (hasState) {
            json.append('}');
            wb.nativeAttr("iconStates", json.toString());
        }
    }

    @Override
    public void encodeChildren(final FacesContext context, final TreeSelect component) throws IOException {
        // Rendering happens in encodeEnd
    }

    @Override
    public boolean getRendersChildren() {
        return true;
    }
}
