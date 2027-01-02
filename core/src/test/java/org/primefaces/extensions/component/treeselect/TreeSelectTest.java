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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.el.ELContext;
import jakarta.el.ExpressionFactory;
import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.application.Application;
import jakarta.faces.application.ApplicationWrapper;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIOutput;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.ExternalContextWrapper;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseStream;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.event.PhaseId;
import jakarta.faces.lifecycle.Lifecycle;
import jakarta.faces.render.RenderKit;
import jakarta.faces.render.RenderKitWrapper;

import org.junit.jupiter.api.Test;
import org.primefaces.component.api.UITree;
import org.primefaces.component.tree.UITreeNode;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

class TreeSelectTest {

    @Test
    void defaultPropertyValues() {
        final TreeSelect treeSelect = new TreeSelect();

        assertEquals("single", treeSelect.getSelectionMode());
        assertEquals("comma", treeSelect.getDisplay());
        assertEquals(", ", treeSelect.getLabelSeparator());
        assertEquals("lenient", treeSelect.getFilterMode());
        assertEquals("contains", treeSelect.getFilterMatchMode());
        assertEquals("400px", treeSelect.getScrollHeight());
        assertEquals("@(body)", treeSelect.getAppendTo());
        assertEquals("0", treeSelect.getTabindex());
        assertEquals("No available options", treeSelect.getEmptyMessage());
        assertFalse(treeSelect.isDisabled());
        assertFalse(treeSelect.isReadonly());
        assertFalse(treeSelect.isInvalid());
        assertFalse(treeSelect.isShowClear());
        assertFalse(treeSelect.isFilter());
        assertFalse(treeSelect.isFilterCaseSensitive());
        assertTrue(treeSelect.isFilterInputAutoFocus());
        assertFalse(treeSelect.isResetFilterOnHide());
        assertFalse(treeSelect.isMetaKeySelection());
        assertTrue(treeSelect.isAutoExpandSelected());
    }

    @Test
    void derivedClientIds() {
        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("treeSel");

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertEquals("treeSel_focus", treeSelect.getInputClientId());
            assertEquals("treeSel_selection", treeSelect.getValidatableInputClientId());
            assertEquals("treeSel_panel", treeSelect.getPanelClientId());
        }
        finally {
            context.release();
        }
    }

    @Test
    void resolveNodeLabelUsesDataNullAndItemLabel() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> plain = new DefaultTreeNode<>("Documents", root);
        final TreeNode<String> empty = new DefaultTreeNode<>(null, root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.updateNodePositions(root);
        treeSelect.setVar("item");
        final TreeSelectRenderer renderer = new TreeSelectRenderer();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertEquals("Documents", renderer.resolveNodeLabel(context, treeSelect, root, plain));
            assertEquals("", renderer.resolveNodeLabel(context, treeSelect, root, empty));
            assertEquals("", renderer.resolveNodeLabel(context, treeSelect, root, null));

            treeSelect.setValueExpression("itemLabel", createStaticExpression("Computed Label"));
            assertEquals("Computed Label", renderer.resolveNodeLabel(context, treeSelect, root, plain));
            assertNull(treeSelect.getNodePath(), "rowKey should be restored or updated via EL binding");
        }
        finally {
            context.release();
        }
    }

    @Test
    void collectSelectedNodesAndAutoExpandedKeys() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> docs = new DefaultTreeNode<>("Documents", root);
        final TreeNode<String> work = new DefaultTreeNode<>("Work", docs);
        final TreeNode<String> report = new DefaultTreeNode<>("Report.pdf", work);
        final TreeNode<String> movies = new DefaultTreeNode<>("Movies", root);
        final TreeNode<String> sciFi = new DefaultTreeNode<>("Sci-Fi", movies);
        new DefaultTreeNode<>("Dune", sciFi);

        docs.setSelected(false);
        work.setSelected(false);
        report.setSelected(true);
        sciFi.setSelected(true);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.updateNodePositions(root);

        final TreeSelectRenderer renderer = new TreeSelectRenderer();
        final List<TreeNode<?>> selected = new ArrayList<>();
        renderer.collectSelectedNodes(root, selected);

        assertEquals(2, selected.size());
        assertSame(report, selected.get(0));
        assertSame(sciFi, selected.get(1));

        renderer.expandSelectedAncestors(root, selected);

        assertTrue(docs.isExpanded());
        assertTrue(work.isExpanded());
        assertTrue(movies.isExpanded());
        assertFalse(root.isExpanded());
    }

    @Test
    void decodeSelectionSingleAndMultipleAndClear() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> a = new DefaultTreeNode<>("A", root);
        final TreeNode<String> b = new DefaultTreeNode<>("B", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("ts");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);
        final TreeSelectRenderer renderer = new TreeSelectRenderer();

        // Missing parameter preserves existing selection
        treeSelect.setSelection(a);
        runDecode(renderer, treeSelect, root, Collections.emptyMap());
        assertSame(a, treeSelect.getSelection());

        // Single selection chooses first key
        runDecode(renderer, treeSelect, root, Map.of("ts_selection", b.getPosition() + "," + a.getPosition()));
        assertSame(b, treeSelect.getSelection());

        // Blank parameter clears single selection
        runDecode(renderer, treeSelect, root, Map.of("ts_selection", ""));
        assertNull(treeSelect.getSelection());

        // Multiple selection with TreeNode[] target
        treeSelect.setSelectionMode("multiple");
        treeSelect.setSelection(null);
        treeSelect.setValueExpression("selection", createTypedExpression(TreeNode[].class));
        runDecode(renderer, treeSelect, root, Map.of("ts_selection", a.getPosition() + "," + b.getPosition()));
        final TreeNode<?>[] arrayResult = (TreeNode<?>[]) treeSelect.getSelection();
        assertEquals(2, arrayResult.length);
        assertSame(a, arrayResult[0]);
        assertSame(b, arrayResult[1]);

        // Multiple selection with List target
        treeSelect.setSelection(null);
        treeSelect.setValueExpression("selection", createTypedExpression(List.class));
        runDecode(renderer, treeSelect, root, Map.of("ts_selection", b.getPosition()));
        @SuppressWarnings("unchecked")
        final List<TreeNode<?>> listResult = (List<TreeNode<?>>) treeSelect.getSelection();
        assertEquals(1, listResult.size());
        assertSame(b, listResult.get(0));

        // Invalid selection binding type throws FacesException
        treeSelect.setValueExpression("selection", createTypedExpression(String.class));
        assertThrows(FacesException.class,
                    () -> runDecode(renderer, treeSelect, root, Map.of("ts_selection", a.getPosition())));

        // Missing selection binding in multiple mode throws FacesException
        treeSelect.setValueExpression("selection", null);
        assertThrows(FacesException.class,
                    () -> runDecode(renderer, treeSelect, root, Map.of("ts_selection", a.getPosition())));
    }

    @Test
    void decodeSelectedNodesWithoutVarPreservesUnselectableInCheckboxMode() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> locked = new DefaultTreeNode<>("Locked", root);
        locked.setSelectable(false);
        final TreeNode<String> open = new DefaultTreeNode<>("Open", root);
        final TreeNode<String> skipped = new DefaultTreeNode<>("Skipped", root);
        skipped.setSelectable(false);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setSelectionMode("checkbox");
        treeSelect.updateNodePositions(root);

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertNotNull(treeSelect.getVar());
            final List<TreeNode<?>> decoded = treeSelect.decodeSelectedNodes(
                        root,
                        new String[] {open.getPosition(), skipped.getPosition()},
                        new TreeNode<?>[] {locked});
            assertEquals(2, decoded.size());
            assertTrue(decoded.contains(open));
            assertTrue(decoded.contains(locked));
            assertFalse(decoded.contains(skipped));
        }
        finally {
            context.release();
        }
    }

    @Test
    void lifecycleWithoutExplicitVarDoesNotPassNullKeyToRequestMap() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("Child", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsNoVar");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);
        treeSelect.getFacets().put("header", new UIOutput());

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            treeSelect.setNodePath(root, null);
            treeSelect.processDecodes(context);
            treeSelect.processValidators(context);
            assertNotNull(treeSelect.getVar());
        }
        finally {
            context.release();
        }
    }

    @Test
    void resolveLocalSelectedSetAndCollectSelectedNodesPreferLocalSelection() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> staleSelected = new DefaultTreeNode<>("Stale", root);
        final TreeNode<String> decodedSelected = new DefaultTreeNode<>("Decoded", root);
        staleSelected.setSelected(true);
        decodedSelected.setSelected(false);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);
        final TreeSelectRenderer renderer = new TreeSelectRenderer();

        // When no local selection is set, fall back to TreeNode.isSelected()
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertNull(renderer.resolveLocalSelectedSet(treeSelect));
            final List<TreeNode<?>> fallback = new ArrayList<>();
            renderer.collectSelectedNodes(root, fallback, null);
            assertEquals(1, fallback.size());
            assertSame(staleSelected, fallback.get(0));

            // When local selection is set, prefer decoded local selection over stale flags
            treeSelect.setSelection(decodedSelected);
            final Set<TreeNode<?>> localSet = renderer.resolveLocalSelectedSet(treeSelect);
            assertNotNull(localSet);
            assertEquals(1, localSet.size());
            assertTrue(localSet.contains(decodedSelected));

            final List<TreeNode<?>> preferred = new ArrayList<>();
            renderer.collectSelectedNodes(root, preferred, localSet);
            assertEquals(1, preferred.size());
            assertSame(decodedSelected, preferred.get(0));
        }
        finally {
            context.release();
        }
    }

    @Test
    void decodeSetsRootRowKeyWithoutOverwritingExistingSelection() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> child = new DefaultTreeNode<>("Child", root);
        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsRoot");
        treeSelect.setValue(root);

        final TreeNode<?>[] holder = new TreeNode<?>[1];
        holder[0] = child;
        treeSelect.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return holder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                holder[0] = (TreeNode<?>) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final TreeSelectRenderer renderer = new TreeSelectRenderer();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertNull(root.getPosition());
            renderer.decode(context, treeSelect);
            assertEquals(UITree.ROOT_NODE_PATH, root.getPosition());
            assertNotNull(child.getPosition());
            assertSame(child, holder[0], "decode should not clear existing selection via initPreselection");

            // Calling initPreselection only when root.getRowKey() == null preserves existing selection
            if (root.getPosition() == null) {
                root.setPosition(UITree.ROOT_NODE_PATH);
                treeSelect.updateNodePositions(root);
                treeSelect.initPreselection();
            }
            assertSame(child, holder[0]);
        }
        finally {
            context.release();
        }
    }

    @Test
    void encodeMarkupRendersHeaderFacetAndFilterTogether() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("Child", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsHeaderFilter");
        treeSelect.setValue(root);
        treeSelect.setFilter(true);
        treeSelect.updateNodePositions(root);

        final UIOutput headerFacet = new UIOutput() {
            @Override
            public void encodeAll(final FacesContext context) throws IOException {
                context.getResponseWriter().writeText("Custom Header", null);
            }
        };
        treeSelect.getFacets().put("header", headerFacet);

        final StringBuilder html = new StringBuilder();
        final ResponseWriter writer = new RecordingResponseWriter(html);
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), writer);
        context.activate();
        try {
            final TreeSelectRenderer renderer = new TreeSelectRenderer();
            renderer.encodeMarkup(context, treeSelect, root, Collections.emptyList(), null);
        }
        finally {
            context.release();
        }

        final String output = html.toString();
        assertTrue(output.contains("Custom Header"), "Header facet should be rendered");
        assertTrue(output.contains(TreeSelect.FILTER_INPUT_CLASS), "Filter input should also be rendered when header facet is set");
    }

    @Test
    void processUpdatesSkipsSelectionOnToggleRequest() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> child = new DefaultTreeNode<>("Child", root);
        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsToggle");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final boolean[] written = new boolean[1];
        treeSelect.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return child;
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                written[0] = true;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final StubFacesContext context = new StubFacesContext(Map.of("tsToggle_expandNode", "0"));
        context.activate();
        try {
            assertTrue(treeSelect.isToggleRequest(context));
            treeSelect.processUpdates(context);
            assertFalse(written[0], "expand/collapse request must not write the selection to the model");
        }
        finally {
            context.release();
        }
    }

    @Test
    void processColumnChildrenHandlesNullTreeNodeType() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> child = new DefaultTreeNode<>(null, "Untyped", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsNullType");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final UITreeNode defaultTemplate = new UITreeNode();
        defaultTemplate.setType("default");
        final boolean[] decoded = new boolean[1];
        defaultTemplate.getChildren().add(new UIOutput() {
            @Override
            public void processDecodes(final FacesContext context) {
                decoded[0] = true;
            }
        });
        treeSelect.getChildren().add(defaultTemplate);

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            treeSelect.processColumnChildren(context, PhaseId.APPLY_REQUEST_VALUES, child, child.getPosition());
            assertTrue(decoded[0], "Null node type should fall back to default template without NPE");
        }
        finally {
            context.release();
        }
    }

    @Test
    void encodeMarkupResetsRowKeyBeforeEmptyMessageAndFooterFacets() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("First", root);
        new DefaultTreeNode<>("Second", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("ts");
        treeSelect.setVar("item");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final UITreeNode template = new UITreeNode();
        template.setType("default");
        template.getChildren().add(new UIOutput() {
            @Override
            public void encodeAll(final FacesContext context) throws IOException {
                context.getResponseWriter().writeText(String.valueOf(context.getExternalContext().getRequestMap().get("item")), null);
            }
        });
        treeSelect.getChildren().add(template);

        final String[] capturedEmpty = new String[2];
        final UIOutput emptyFacet = new UIOutput() {
            @Override
            public void encodeAll(final FacesContext context) {
                capturedEmpty[0] = treeSelect.getNodePath();
                capturedEmpty[1] = getClientId(context);
            }
        };
        emptyFacet.setId("emptyComp");
        treeSelect.getFacets().put("emptyMessage", emptyFacet);

        final String[] capturedFooter = new String[2];
        final UIOutput footerFacet = new UIOutput() {
            @Override
            public void encodeAll(final FacesContext context) {
                capturedFooter[0] = treeSelect.getNodePath();
                capturedFooter[1] = getClientId(context);
            }
        };
        footerFacet.setId("addBtn");
        treeSelect.getFacets().put("footer", footerFacet);

        final StringBuilder html = new StringBuilder();
        final ResponseWriter writer = new RecordingResponseWriter(html);
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), writer);
        context.activate();
        try {
            final TreeSelectRenderer renderer = new TreeSelectRenderer();
            renderer.encodeMarkup(context, treeSelect, root, Collections.emptyList(), null);
        }
        finally {
            context.release();
        }

        assertNull(capturedEmpty[0], "rowKey must be null when encoding emptyMessage facet");
        assertEquals("ts:emptyComp", capturedEmpty[1], "emptyMessage facet clientId must not contain a node rowKey");
        assertNull(capturedFooter[0], "rowKey must be null when encoding footer facet");
        assertEquals("ts:addBtn", capturedFooter[1], "footer facet clientId must not contain a node rowKey");
    }

    @Test
    void encodeMarkupDerivesLabelHighlightAndHiddenInputFromBoundSelection() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> alpha = new DefaultTreeNode<>("Alpha", root);
        final TreeNode<String> beta = new DefaultTreeNode<>("Beta", root);
        alpha.setSelected(true);
        beta.setSelected(false);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsBound");
        treeSelect.setPlaceholder("Choose");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final TreeNode<?>[] holder = new TreeNode<?>[1];
        treeSelect.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return holder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                holder[0] = (TreeNode<?>) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final TreeSelectRenderer renderer = new TreeSelectRenderer();

        // Case 1: Bean reset selection to null while alpha.isSelected() is still true
        holder[0] = null;
        final StringBuilder htmlReset = new StringBuilder();
        final StubFacesContext resetCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(htmlReset));
        resetCtx.activate();
        try {
            final Set<TreeNode<?>> selectedSet = renderer.resolveLocalSelectedSet(treeSelect);
            final List<TreeNode<?>> selectedNodes = new ArrayList<>();
            renderer.collectSelectedNodes(root, selectedNodes, selectedSet);
            renderer.encodeMarkup(resetCtx, treeSelect, root, selectedNodes, selectedSet);
        }
        finally {
            resetCtx.release();
        }
        final String resetOut = htmlReset.toString();
        assertTrue(resetOut.contains("Choose"), "Reset selection should render placeholder, not stale node label");
        assertFalse(resetOut.contains("p-treenode-selected"), "Reset selection must not highlight stale selected node");
        assertTrue(resetOut.contains("name=\"tsBound_selection\" value=\"\""), "Reset selection hidden input must be empty");

        // Case 2: Bean set selection to beta without toggling alpha/beta isSelected() flags
        holder[0] = beta;
        final StringBuilder htmlSwitched = new StringBuilder();
        final StubFacesContext switchedCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(htmlSwitched));
        switchedCtx.activate();
        try {
            final Set<TreeNode<?>> selectedSet = renderer.resolveLocalSelectedSet(treeSelect);
            final List<TreeNode<?>> selectedNodes = new ArrayList<>();
            renderer.collectSelectedNodes(root, selectedNodes, selectedSet);
            renderer.encodeMarkup(switchedCtx, treeSelect, root, selectedNodes, selectedSet);
        }
        finally {
            switchedCtx.release();
        }
        final String switchedOut = htmlSwitched.toString();
        assertTrue(switchedOut.contains("<div class=\"p-treeselect-label\">Beta</div>"), "Label must show bound node Beta");
        assertTrue(switchedOut.contains("data-rowkey=\"1\""), "Beta row must be rendered");
        assertTrue(switchedOut.contains("name=\"tsBound_selection\" value=\"1\""), "Hidden input must contain Beta's rowKey");
        assertTrue(switchedOut.contains("class=\"p-treenode p-treenode-leaf p-treenode-unselected\" data-rowkey=\"0\""),
                    "Stale Alpha node must not be highlighted as selected");
        assertTrue(switchedOut.contains("class=\"p-treenode p-treenode-leaf p-treenode-selected\" data-rowkey=\"1\""),
                    "Bound Beta node must be highlighted as selected");
    }

    @Test
    void validateSelectionHandlesNullLocalSelectionInMultipleAndCheckboxModes() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("Item", root);

        // Case 1: missing _selection parameter in multiple mode (TreeNode[] binding)
        final TreeSelect multiple = new TreeSelect();
        multiple.setId("tsReqMulti");
        multiple.setSelectionMode("multiple");
        multiple.setRequired(true);
        multiple.setRequiredMessage("Selection required");
        multiple.setValue(root);
        multiple.updateNodePositions(root);
        multiple.setValueExpression("selection", createTypedExpression(TreeNode[].class));

        final StubFacesContext ctxMissing = new StubFacesContext(Collections.emptyMap());
        ctxMissing.activate();
        try {
            new TreeSelectRenderer().decode(ctxMissing, multiple);
            multiple.processValidators(ctxMissing);
            assertTrue(ctxMissing.isValidationFailed(), "Missing parameter must fail required validation");
            assertEquals(1, ctxMissing.getMessageList("tsReqMulti").size());
            assertEquals("Selection required", ctxMissing.getMessageList("tsReqMulti").get(0).getSummary());
        }
        finally {
            ctxMissing.release();
        }

        // Case 2: value (root) is null in checkbox mode (List binding)
        final TreeSelect checkboxNullRoot = new TreeSelect();
        checkboxNullRoot.setId("tsReqCheckbox");
        checkboxNullRoot.setSelectionMode("checkbox");
        checkboxNullRoot.setRequired(true);
        checkboxNullRoot.setRequiredMessage("Checkbox required");
        checkboxNullRoot.setValue(null);
        checkboxNullRoot.setValueExpression("selection", createTypedExpression(List.class));

        final StubFacesContext ctxNullRoot = new StubFacesContext(Map.of("tsReqCheckbox_selection", ""));
        ctxNullRoot.activate();
        try {
            new TreeSelectRenderer().decode(ctxNullRoot, checkboxNullRoot);
            checkboxNullRoot.processValidators(ctxNullRoot);
            assertTrue(ctxNullRoot.isValidationFailed(), "Null root must fail required validation without NPE");
            assertEquals(1, ctxNullRoot.getMessageList("tsReqCheckbox").size());
            assertEquals("Checkbox required", ctxNullRoot.getMessageList("tsReqCheckbox").get(0).getSummary());
        }
        finally {
            ctxNullRoot.release();
        }
    }

    @Test
    void toggleRequestDoesNotLeaveStaleLocalSelection() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> parent = new DefaultTreeNode<>("Parent", root);
        final TreeNode<String> nodeA = new DefaultTreeNode<>("A", parent);
        final TreeNode<String> nodeB = new DefaultTreeNode<>("B", parent);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsToggleStale");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final TreeNode<?>[] holder = new TreeNode<?>[] {nodeA};
        treeSelect.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return holder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                holder[0] = (TreeNode<?>) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final TreeSelectRenderer renderer = new TreeSelectRenderer();
        final StubFacesContext toggleCtx = new StubFacesContext(Map.of(
                    "tsToggleStale_expandNode", parent.getPosition(),
                    "tsToggleStale_selection", nodeA.getPosition()));
        toggleCtx.activate();
        try {
            renderer.decode(toggleCtx, treeSelect);
            treeSelect.processValidators(toggleCtx);
            treeSelect.processUpdates(toggleCtx);

            assertTrue(parent.isExpanded(), "Expand toggle should still expand the node");
            assertNull(treeSelect.getLocalSelectedNodes(), "Toggle request must not leave stale local selection in state");

            // Bean later changes selection to B
            holder[0] = nodeB;
            final Set<TreeNode<?>> resolved = renderer.resolveLocalSelectedSet(treeSelect);
            assertNotNull(resolved);
            assertTrue(resolved.contains(nodeB), "Subsequent bean update to B must not be shadowed by stale local A");
            assertFalse(resolved.contains(nodeA));
        }
        finally {
            toggleCtx.release();
        }
    }

    @Test
    void processColumnChildrenFallsBackToDefaultTemplateForCustomNodeType() {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> folder = new DefaultTreeNode<>("folder", "Docs", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsFallbackTemplate");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final UITreeNode defaultTemplate = new UITreeNode();
        defaultTemplate.setType("default");
        final boolean[] phases = new boolean[3];
        defaultTemplate.getChildren().add(new UIOutput() {
            @Override
            public void processDecodes(final FacesContext context) {
                phases[0] = true;
            }

            @Override
            public void processValidators(final FacesContext context) {
                phases[1] = true;
            }

            @Override
            public void processUpdates(final FacesContext context) {
                phases[2] = true;
            }
        });
        treeSelect.getChildren().add(defaultTemplate);

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            treeSelect.processColumnChildren(context, PhaseId.APPLY_REQUEST_VALUES, folder, folder.getPosition());
            treeSelect.processColumnChildren(context, PhaseId.PROCESS_VALIDATIONS, folder, folder.getPosition());
            treeSelect.processColumnChildren(context, PhaseId.UPDATE_MODEL_VALUES, folder, folder.getPosition());

            assertTrue(phases[0], "Nested child must be decoded via default fallback template");
            assertTrue(phases[1], "Nested child must be validated via default fallback template");
            assertTrue(phases[2], "Nested child must be updated via default fallback template");
        }
        finally {
            context.release();
        }
    }

    @Test
    void encodeMarkupRendersHiddenClearIconWhenInitiallyDisabled() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> item = new DefaultTreeNode<>("Item", root);
        item.setSelected(true);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsDisabledClear");
        treeSelect.setValue(root);
        treeSelect.setShowClear(true);
        treeSelect.setDisabled(true);
        treeSelect.updateNodePositions(root);

        final StringBuilder html = new StringBuilder();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(html));
        context.activate();
        try {
            final TreeSelectRenderer renderer = new TreeSelectRenderer();
            renderer.encodeMarkup(context, treeSelect, root, List.of(item), null);
        }
        finally {
            context.release();
        }

        final String output = html.toString();
        assertTrue(output.contains(TreeSelect.CLEAR_ICON_CLASS + " p-hidden"),
                    "Clear icon must be rendered hidden when showClear=true and disabled=true so client enable() can reveal it");
    }

    @Test
    void clearedSingleSelectionPreservedWhenValidationFailsElsewhere() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> nodeA = new DefaultTreeNode<>("Alpha", root);
        final TreeNode<String> nodeB = new DefaultTreeNode<>("Beta", root);
        nodeA.setSelected(true);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsClearedSingle");
        treeSelect.setPlaceholder("Pick one");
        treeSelect.setValue(root);
        treeSelect.updateNodePositions(root);

        final TreeNode<?>[] holder = new TreeNode<?>[] {nodeA};
        treeSelect.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return holder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                holder[0] = (TreeNode<?>) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final TreeSelectRenderer renderer = new TreeSelectRenderer();
        final StringBuilder htmlAfterFailure = new StringBuilder();
        final StubFacesContext failCtx = new StubFacesContext(Map.of("tsClearedSingle_selection", ""),
                    new RecordingResponseWriter(htmlAfterFailure));
        failCtx.activate();
        try {
            // User submits cleared single selection, then another field fails validation (so processUpdates is skipped)
            renderer.decode(failCtx, treeSelect);
            final Set<TreeNode<?>> selectedSet = renderer.resolveLocalSelectedSet(treeSelect);
            final List<TreeNode<?>> selectedNodes = new ArrayList<>();
            renderer.collectSelectedNodes(root, selectedNodes, selectedSet);
            renderer.encodeMarkup(failCtx, treeSelect, root, selectedNodes, selectedSet);
        }
        finally {
            failCtx.release();
        }

        final String outAfterFailure = htmlAfterFailure.toString();
        assertTrue(outAfterFailure.contains("Pick one"), "Cleared single selection must keep placeholder after validation failure");
        assertFalse(outAfterFailure.contains("p-treenode-selected"), "Cleared single selection must not revert to old highlighted node");
        assertTrue(outAfterFailure.contains("name=\"tsClearedSingle_selection\" value=\"\""),
                    "Cleared single selection hidden input must stay empty after validation failure");

        // When processUpdates runs normally and a bean action sets a new selection, render reflects the new selection
        final StubFacesContext updateCtx = new StubFacesContext(Map.of("tsClearedSingle_selection", ""));
        updateCtx.activate();
        try {
            renderer.decode(updateCtx, treeSelect);
            treeSelect.processUpdates(updateCtx);
            assertNull(holder[0], "Model should be updated to null");

            holder[0] = nodeB;
            final Set<TreeNode<?>> afterAction = renderer.resolveLocalSelectedSet(treeSelect);
            assertNotNull(afterAction);
            assertTrue(afterAction.contains(nodeB), "Post-update bean change should be reflected on render");
        }
        finally {
            updateCtx.release();
        }
    }

    @Test
    void lazyTreeNodeDoesNotEagerlyLoadCollapsedChildren() throws IOException {
        final List<String> loaded = new ArrayList<>();
        final TreeNode<String> root = DefaultTreeNode.<String> builder()
                    .data("root")
                    .lazy(
                                data -> {
                                    loaded.add(data);
                                    if (loaded.size() > 10) {
                                        throw new IllegalStateException("Unbounded eager loading detected: " + loaded);
                                    }
                                    return List.of(data + "/a", data + "/b");
                                },
                                data -> false)
                    .build();

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsLazy");
        treeSelect.setValue(root);

        root.getChildren();
        root.setPosition(UITree.ROOT_NODE_PATH);
        treeSelect.updateNodePositions(root);
        assertEquals(List.of("root"), loaded, "Only root should be loaded initially");

        final StringBuilder html = new StringBuilder();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(html));
        context.activate();
        try {
            final TreeSelectRenderer renderer = new TreeSelectRenderer();
            final List<TreeNode<?>> selected = new ArrayList<>();
            renderer.collectSelectedNodes(root, selected, null);
            renderer.encodeMarkup(context, treeSelect, root, selected, null);
        }
        finally {
            context.release();
        }

        assertEquals(List.of("root"), loaded, "Collapsed unloaded LazyTreeNode children must not be eagerly loaded on render");
        final String output = html.toString();
        assertTrue(output.contains("data-label=\"root/a\""), "Top-level lazy child should be rendered");
        assertFalse(output.contains("data-label=\"root/a/a\""), "Grandchildren of unloaded lazy node must not be loaded or rendered");

        // An unloaded LazyTreeNode root must also not trigger lazy loading in encodePanel
        final List<String> unloadedRootLoads = new ArrayList<>();
        final TreeNode<String> unloadedRoot = DefaultTreeNode.<String> builder()
                    .data("unloaded")
                    .lazy(
                                data -> {
                                    unloadedRootLoads.add(data);
                                    return List.of("child");
                                },
                                data -> false)
                    .build();
        final TreeSelect tsUnloaded = new TreeSelect();
        tsUnloaded.setId("tsUnloadedRoot");
        tsUnloaded.setValue(unloadedRoot);
        final StringBuilder unloadedHtml = new StringBuilder();
        final StubFacesContext unloadedCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(unloadedHtml));
        unloadedCtx.activate();
        try {
            final TreeSelectRenderer renderer = new TreeSelectRenderer();
            renderer.encodeMarkup(unloadedCtx, tsUnloaded, unloadedRoot, Collections.emptyList(), null);
        }
        finally {
            unloadedCtx.release();
        }
        assertTrue(unloadedRootLoads.isEmpty(), "Unloaded LazyTreeNode root must not trigger lazy loading in encodePanel");
    }

    @Test
    void autoExpandSelectedOnlyExpandsOnInitialRenderAndRespectsUserCollapse() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> docs = new DefaultTreeNode<>("Documents", root);
        final TreeNode<String> report = new DefaultTreeNode<>("Report.pdf", docs);
        report.setSelected(true);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsAutoExpand");
        treeSelect.setValue(root);
        treeSelect.setAutoExpandSelected(true);

        final TreeSelectRenderer renderer = new TreeSelectRenderer();

        // 1. Initial render (root.getRowKey() == null) auto-expands ancestors of selected node on model
        final StringBuilder initialHtml = new StringBuilder();
        final StubFacesContext initialCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(initialHtml));
        initialCtx.activate();
        try {
            renderer.encodeMarkup(initialCtx, treeSelect);
        }
        finally {
            initialCtx.release();
        }
        assertTrue(docs.isExpanded(), "Initial render should auto-expand ancestor of initially selected node");
        assertTrue(initialHtml.toString()
                    .contains("data-rowkey=\"0\" data-nodetype=\"default\" data-label=\"Documents\" role=\"treeitem\" aria-expanded=\"true\""));

        // 2. User collapses Documents via AJAX collapse event
        final StubFacesContext collapseCtx = new StubFacesContext(Map.of("tsAutoExpand_collapseNode", docs.getPosition()));
        collapseCtx.activate();
        try {
            renderer.decode(collapseCtx, treeSelect);
        }
        finally {
            collapseCtx.release();
        }
        assertFalse(docs.isExpanded(), "Collapse decode should collapse Documents on model");

        // 3. Subsequent render must keep Documents collapsed
        final StringBuilder rerenderHtml = new StringBuilder();
        final StubFacesContext rerenderCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(rerenderHtml));
        rerenderCtx.activate();
        try {
            renderer.encodeMarkup(rerenderCtx, treeSelect);
        }
        finally {
            rerenderCtx.release();
        }

        final String output = rerenderHtml.toString();
        assertFalse(docs.isExpanded(), "Subsequent render must not re-expand user-collapsed ancestor");
        assertTrue(output.contains("data-rowkey=\"0\" data-nodetype=\"default\" data-label=\"Documents\" role=\"treeitem\" aria-expanded=\"false\""),
                    "Collapsed parent of selected node must stay collapsed on subsequent renders");
    }

    @Test
    void encodeTreeNodeSetsRowKeyBeforeEvaluatingTreeNodeAttributes() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("Alpha", root);
        new DefaultTreeNode<>("Beta", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsRowKeyOrder");
        treeSelect.setVar("item");
        treeSelect.setValue(root);

        final UITreeNode template = new UITreeNode();
        template.setType("default");
        template.setValueExpression("styleClass", createVarPrefixedExpression("cls-"));
        template.setValueExpression("ariaLabel", createVarPrefixedExpression("aria-"));
        template.setValueExpression("icon", createVarPrefixedExpression("icon-"));
        template.getChildren().add(new UIOutput() {
            @Override
            public void encodeAll(final FacesContext context) throws IOException {
                context.getResponseWriter().writeText(String.valueOf(context.getExternalContext().getRequestMap().get("item")), null);
            }
        });
        treeSelect.getChildren().add(template);

        final StringBuilder html = new StringBuilder();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(html));
        context.activate();
        try {
            new TreeSelectRenderer().encodeMarkup(context, treeSelect);
        }
        finally {
            context.release();
        }

        final String output = html.toString();
        assertTrue(output.contains("cls-Alpha\" data-rowkey=\"0\""), "First node styleClass must evaluate against Alpha, not null");
        assertTrue(output.contains("aria-label=\"aria-Alpha\""), "First node ariaLabel must evaluate against Alpha");
        assertTrue(output.contains("p-treenode-icon icon-Alpha"), "First node icon must evaluate against Alpha");
        assertTrue(output.contains("cls-Beta\" data-rowkey=\"1\""), "Second node styleClass must evaluate against Beta, not Alpha");
        assertTrue(output.contains("aria-label=\"aria-Beta\""), "Second node ariaLabel must evaluate against Beta");
        assertTrue(output.contains("p-treenode-icon icon-Beta"), "Second node icon must evaluate against Beta");
    }

    @Test
    void initPreselectionHonorsPresetBoundSelectionOnFirstRender() throws IOException {
        // Case 1: single mode with preset bean.selection (without calling node.setSelected(true))
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> folder = new DefaultTreeNode<>("Folder", root);
        final TreeNode<String> leaf = new DefaultTreeNode<>("Leaf.txt", folder);

        final TreeSelect single = new TreeSelect();
        single.setId("tsPresetSingle");
        single.setValue(root);
        single.setAutoExpandSelected(true);

        final TreeNode<?>[] singleHolder = new TreeNode<?>[] {leaf};
        single.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return singleHolder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                singleHolder[0] = (TreeNode<?>) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode.class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selected}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final StringBuilder singleHtml = new StringBuilder();
        final StubFacesContext singleCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(singleHtml));
        singleCtx.activate();
        try {
            new TreeSelectRenderer().encodeMarkup(singleCtx, single);
        }
        finally {
            singleCtx.release();
        }

        assertSame(leaf, singleHolder[0], "First render must not overwrite preset bound selection with null");
        assertTrue(leaf.isSelected(), "Preset bound node should be marked selected");
        assertTrue(folder.isExpanded(), "Ancestor of preset bound node should be auto-expanded on initial render");
        assertTrue(singleHtml.toString().contains("<div class=\"p-treeselect-label\">Leaf.txt</div>"));
        assertTrue(singleHtml.toString().contains("name=\"tsPresetSingle_selection\" value=\"0_0\""));

        // Case 2: multiple mode with preset TreeNode[] (without calling node.setSelected(true))
        final TreeNode<String> multiRoot = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> first = new DefaultTreeNode<>("First", multiRoot);
        final TreeNode<String> second = new DefaultTreeNode<>("Second", multiRoot);

        final TreeSelect multiple = new TreeSelect();
        multiple.setId("tsPresetMulti");
        multiple.setSelectionMode("multiple");
        multiple.setValue(multiRoot);

        final TreeNode<?>[][] multiHolder = new TreeNode<?>[][] {new TreeNode<?>[] {first, second}};
        multiple.setValueExpression("selection", new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return multiHolder[0];
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                multiHolder[0] = (TreeNode<?>[]) newValue;
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return TreeNode[].class;
            }

            @Override
            public Class<?> getExpectedType() {
                return TreeNode[].class;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selectedArray}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        });

        final StringBuilder multiHtml = new StringBuilder();
        final StubFacesContext multiCtx = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(multiHtml));
        multiCtx.activate();
        try {
            new TreeSelectRenderer().encodeMarkup(multiCtx, multiple);
        }
        finally {
            multiCtx.release();
        }

        assertNotNull(multiHolder[0], "First render must not overwrite preset TreeNode[] selection with null");
        assertEquals(2, multiHolder[0].length);
        assertTrue(first.isSelected());
        assertTrue(second.isSelected());
        assertTrue(multiHtml.toString().contains("name=\"tsPresetMulti_selection\" value=\"0,1\""));
    }

    @Test
    void encodeMarkupOmitsChipRemoveIconAndClearIconForLockedNonSelectableNodes() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        final TreeNode<String> locked = new DefaultTreeNode<>("Locked", root);
        locked.setSelectable(false);
        locked.setSelected(true);
        final TreeNode<String> editable = new DefaultTreeNode<>("Editable", root);
        editable.setSelected(true);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsLockedChips");
        treeSelect.setSelectionMode("checkbox");
        treeSelect.setDisplay("chip");
        treeSelect.setShowClear(true);
        treeSelect.setValue(root);

        final StringBuilder html = new StringBuilder();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(html));
        context.activate();
        try {
            new TreeSelectRenderer().encodeMarkup(context, treeSelect);
        }
        finally {
            context.release();
        }

        final String output = html.toString();
        assertTrue(output.contains(
                    "<div class=\"p-treeselect-token p-chip\" data-rowkey=\"0\"><span class=\"p-treeselect-token-label p-chip-text\">Locked</span></div>"),
                    "Locked non-selectable node chip must not render a remove icon");
        assertTrue(output.contains(
                    "<div class=\"p-treeselect-token p-chip\" data-rowkey=\"1\"><span class=\"p-treeselect-token-label p-chip-text\">Editable</span><span class=\""
                                + TreeSelect.TOKEN_REMOVE_ICON_CLASS + "\""),
                    "Selectable node chip must still render a remove icon");
    }

    @Test
    void encodeTreeNodeSkipsNodeWhenUITreeNodeIsNotRendered() throws IOException {
        final TreeNode<String> root = new DefaultTreeNode<>("Root", null);
        new DefaultTreeNode<>("default", "Public", root);
        new DefaultTreeNode<>("admin", "Secret", root);

        final TreeSelect treeSelect = new TreeSelect();
        treeSelect.setId("tsRendered");
        treeSelect.setValue(root);

        final UITreeNode defaultNode = new UITreeNode();
        defaultNode.setType("default");
        defaultNode.setRendered(true);
        treeSelect.getChildren().add(defaultNode);

        final UITreeNode adminNode = new UITreeNode();
        adminNode.setType("admin");
        adminNode.setRendered(false);
        treeSelect.getChildren().add(adminNode);

        final StringBuilder html = new StringBuilder();
        final StubFacesContext context = new StubFacesContext(Collections.emptyMap(), new RecordingResponseWriter(html));
        context.activate();
        try {
            new TreeSelectRenderer().encodeMarkup(context, treeSelect);
        }
        finally {
            context.release();
        }

        final String output = html.toString();
        assertTrue(output.contains("data-label=\"Public\""), "Rendered node type must still be encoded");
        assertFalse(output.contains("data-nodetype=\"admin\""), "Unrendered UITreeNode must not emit a row");
        assertFalse(output.contains("Secret"), "Unrendered UITreeNode must not expose node label in data-label");
    }

    private static ValueExpression createVarPrefixedExpression(final String prefix) {
        return new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                final Object item = FacesContext.getCurrentInstance().getExternalContext().getRequestMap().get("item");
                return prefix + item;
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                // no-op
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return true;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return String.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return String.class;
            }

            @Override
            public String getExpressionString() {
                return prefix + "#{item}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        };
    }

    @Test
    void saveStateResetsCachedTreeNodes() {
        final TreeSelect treeSelect = new TreeSelect();
        final UITreeNode defaultNode = new UITreeNode();
        defaultNode.setType("default");
        treeSelect.getChildren().add(defaultNode);

        final StubFacesContext context = new StubFacesContext(Collections.emptyMap());
        context.activate();
        try {
            assertSame(defaultNode, treeSelect.getUITreeNodeByType("unknown"));
            assertNotNull(treeSelect.getTreeNodes().get("default"));

            treeSelect.saveState(context);
            treeSelect.getChildren().clear();

            assertNull(treeSelect.getUITreeNodeByType("default"));
            assertTrue(treeSelect.getTreeNodes().isEmpty());
        }
        finally {
            context.release();
        }
    }

    private static void runDecode(final TreeSelectRenderer renderer, final TreeSelect treeSelect, final TreeNode<?> root,
                final Map<String, String> params) {
        final StubFacesContext context = new StubFacesContext(params);
        context.activate();
        try {
            renderer.decodeSelection(context, treeSelect, root);
        }
        finally {
            context.release();
        }
    }

    private static ValueExpression createStaticExpression(final String value) {
        return new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return value;
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                // no-op
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return true;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return String.class;
            }

            @Override
            public Class<?> getExpectedType() {
                return String.class;
            }

            @Override
            public String getExpressionString() {
                return value;
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        };
    }

    private static ValueExpression createTypedExpression(final Class<?> type) {
        return new ValueExpression() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getValue(final ELContext context) {
                return null;
            }

            @Override
            public void setValue(final ELContext context, final Object newValue) {
                // no-op
            }

            @Override
            public boolean isReadOnly(final ELContext context) {
                return false;
            }

            @Override
            public Class<?> getType(final ELContext context) {
                return type;
            }

            @Override
            public Class<?> getExpectedType() {
                return type;
            }

            @Override
            public String getExpressionString() {
                return "#{bean.selection}";
            }

            @Override
            public boolean equals(final Object obj) {
                return this == obj;
            }

            @Override
            public int hashCode() {
                return System.identityHashCode(this);
            }

            @Override
            public boolean isLiteralText() {
                return false;
            }
        };
    }

    private static final class StubFacesContext extends FacesContext {

        private final Map<String, Object> requestMap = new HashMap<>() {
            private static final long serialVersionUID = 1L;

            @Override
            public Object put(final String key, final Object value) {
                key.toString();
                return super.put(key, value);
            }

            @Override
            public Object remove(final Object key) {
                key.toString();
                return super.remove(key);
            }
        };
        private final ExternalContext externalContext;
        private final ELContext elContext;
        private final Map<String, List<FacesMessage>> messages = new HashMap<>();
        private ResponseWriter responseWriter;
        private boolean validationFailed;
        private boolean renderResponse;

        StubFacesContext(final Map<String, String> params) {
            this(params, null);
        }

        StubFacesContext(final Map<String, String> params, final ResponseWriter responseWriter) {
            this.responseWriter = responseWriter;
            this.externalContext = new ExternalContextWrapper(null) {
                @Override
                public ExternalContext getWrapped() {
                    return null;
                }

                @Override
                public Map<String, String> getRequestParameterMap() {
                    return params;
                }

                @Override
                public Map<String, Object> getRequestMap() {
                    return requestMap;
                }

                @Override
                public String getInitParameter(final String name) {
                    return null;
                }
            };
            this.elContext = new ELContext() {
                @Override
                public jakarta.el.ELResolver getELResolver() {
                    return null;
                }

                @Override
                public jakarta.el.FunctionMapper getFunctionMapper() {
                    return null;
                }

                @Override
                public jakarta.el.VariableMapper getVariableMapper() {
                    return null;
                }
            };
        }

        void activate() {
            setCurrentInstance(this);
        }

        @Override
        public Application getApplication() {
            return new ApplicationWrapper(null) {
                @Override
                public Application getWrapped() {
                    return null;
                }

                @Override
                public ExpressionFactory getExpressionFactory() {
                    return ExpressionFactory.newInstance();
                }

                @Override
                public void publishEvent(final FacesContext context, final Class<? extends jakarta.faces.event.SystemEvent> systemEventClass,
                            final Object source) {
                    // no-op
                }

                @Override
                public void publishEvent(final FacesContext context, final Class<? extends jakarta.faces.event.SystemEvent> systemEventClass,
                            final Class<?> sourceBaseType, final Object source) {
                    // no-op
                }
            };
        }

        @Override
        public Lifecycle getLifecycle() {
            return null;
        }

        @Override
        public Iterator<String> getClientIdsWithMessages() {
            return Collections.emptyIterator();
        }

        @Override
        public ExternalContext getExternalContext() {
            return externalContext;
        }

        @Override
        public ELContext getELContext() {
            return elContext;
        }

        @Override
        public FacesMessage.Severity getMaximumSeverity() {
            return null;
        }

        @Override
        public Iterator<FacesMessage> getMessages() {
            return Collections.emptyIterator();
        }

        @Override
        public Iterator<FacesMessage> getMessages(final String clientId) {
            return Collections.emptyIterator();
        }

        @Override
        public List<FacesMessage> getMessageList(final String clientId) {
            return messages.getOrDefault(clientId, Collections.emptyList());
        }

        @Override
        public RenderKit getRenderKit() {
            return new RenderKitWrapper(null) {
                @Override
                public RenderKit getWrapped() {
                    return null;
                }

                @Override
                public jakarta.faces.render.Renderer getRenderer(final String family, final String rendererType) {
                    return null;
                }
            };
        }

        @Override
        public boolean getRenderResponse() {
            return renderResponse;
        }

        @Override
        public boolean isValidationFailed() {
            return validationFailed;
        }

        @Override
        public void validationFailed() {
            validationFailed = true;
        }

        @Override
        public boolean getResponseComplete() {
            return false;
        }

        @Override
        public ResponseStream getResponseStream() {
            return null;
        }

        @Override
        public void setResponseStream(final ResponseStream responseStream) {
            // no-op
        }

        @Override
        public ResponseWriter getResponseWriter() {
            return responseWriter;
        }

        @Override
        public void setResponseWriter(final ResponseWriter responseWriter) {
            this.responseWriter = responseWriter;
        }

        @Override
        public UIViewRoot getViewRoot() {
            return null;
        }

        @Override
        public void setViewRoot(final UIViewRoot root) {
            // no-op
        }

        @Override
        public void addMessage(final String clientId, final FacesMessage message) {
            messages.computeIfAbsent(clientId, k -> new ArrayList<>()).add(message);
        }

        @Override
        public void release() {
            setCurrentInstance(null);
        }

        @Override
        public void renderResponse() {
            renderResponse = true;
        }

        @Override
        public void responseComplete() {
            // no-op
        }
    }

    private static final class RecordingResponseWriter extends ResponseWriter {

        private final StringBuilder out;
        private boolean openTag;

        RecordingResponseWriter(final StringBuilder out) {
            this.out = out;
        }

        private void closeOpenTag() {
            if (openTag) {
                out.append('>');
                openTag = false;
            }
        }

        @Override
        public String getContentType() {
            return "text/html";
        }

        @Override
        public String getCharacterEncoding() {
            return "UTF-8";
        }

        @Override
        public void flush() {
            // no-op
        }

        @Override
        public void startDocument() {
            // no-op
        }

        @Override
        public void endDocument() {
            // no-op
        }

        @Override
        public void startElement(final String name, final UIComponent component) {
            closeOpenTag();
            out.append('<').append(name);
            openTag = true;
        }

        @Override
        public void endElement(final String name) {
            closeOpenTag();
            out.append("</").append(name).append('>');
        }

        @Override
        public void writeAttribute(final String name, final Object value, final String property) {
            if (value != null) {
                out.append(' ').append(name).append("=\"").append(value).append('"');
            }
        }

        @Override
        public void writeURIAttribute(final String name, final Object value, final String property) {
            writeAttribute(name, value, property);
        }

        @Override
        public void writeComment(final Object comment) {
            closeOpenTag();
        }

        @Override
        public void writeText(final Object text, final String property) {
            closeOpenTag();
            if (text != null) {
                out.append(text);
            }
        }

        @Override
        public void writeText(final char[] text, final int off, final int len) {
            closeOpenTag();
            out.append(text, off, len);
        }

        @Override
        public ResponseWriter cloneWithWriter(final Writer writer) {
            return this;
        }

        @Override
        public void write(final char[] cbuf, final int off, final int len) {
            closeOpenTag();
            out.append(cbuf, off, len);
        }

        @Override
        public void close() {
            // no-op
        }
    }
}
