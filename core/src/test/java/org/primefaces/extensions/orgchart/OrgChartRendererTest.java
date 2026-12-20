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
package org.primefaces.extensions.orgchart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.primefaces.extensions.component.orgchart.DefaultOrgChartNode;
import org.primefaces.extensions.component.orgchart.OrgChartGraph;
import org.primefaces.extensions.component.orgchart.OrgChartNode;
import org.primefaces.extensions.component.orgchart.OrgChartRenderer;
import org.primefaces.shaded.json.JSONObject;

/**
 * <code>orgchart</code> component.
 *
 * @author @jxmai / last modified by $Author$
 * @version $Revision$
 * @since 6.3
 */
public class OrgChartRendererTest {

    private OrgChartRenderer renderer = new OrgChartRenderer();

    private OrgChartNode root = new DefaultOrgChartNode("root", "root");

    public OrgChartRenderer getRenderer() {
        return renderer;
    }

    public void setRenderer(OrgChartRenderer renderer) {
        this.renderer = renderer;
    }

    public OrgChartNode getRoot() {
        return root;
    }

    public void setRoot(OrgChartNode root) {
        this.root = root;
    }

    @BeforeEach
    void before() {
        final OrgChartNode child1 = new DefaultOrgChartNode("children 1", "children 1");
        final OrgChartNode child2 = new DefaultOrgChartNode("children 2", "children 2");

        child1.setParent(root);
        child2.setParent(root);

        root.addChild(child1);
        root.addChild(child2);
    }

    @AfterEach
    void after() {

    }

    @Test
    void parent() {

        assertEquals(root, root.getChildren().get(0).getParent());
    }

    @Test
    void graphToJSON() {
        final OrgChartGraph graph = new OrgChartGraph();
        final DefaultOrgChartNode rootNode = new DefaultOrgChartNode("root", "Root", "Root Title");
        rootNode.setClassName("gold-level");
        rootNode.setCompact(true);
        rootNode.addChild(new DefaultOrgChartNode("ignored", "Ignored", "Ignored"));
        graph.addNode(rootNode);
        graph.addNode(new DefaultOrgChartNode("child", "Child", "Child Title"));
        graph.addNode(new DefaultOrgChartNode("other", "Other", "Other Title"));
        graph.addEdge("root", "child");
        graph.addEdge("root", "other", "matrix");
        graph.addEdge("child", "other", "");

        final JSONObject json = OrgChartRenderer.toJSON(graph);

        assertEquals(3, json.getJSONArray("nodes").length());
        final JSONObject rootJson = json.getJSONArray("nodes").getJSONObject(0);
        assertEquals("root", rootJson.getString("id"));
        assertEquals("Root", rootJson.getString("name"));
        assertEquals("Root Title", rootJson.getString("title"));
        assertEquals("gold-level", rootJson.getString("className"));
        assertFalse(rootJson.has("children"));
        assertFalse(rootJson.has("compact"));

        assertEquals(3, json.getJSONArray("edges").length());
        final JSONObject edge = json.getJSONArray("edges").getJSONObject(0);
        assertEquals("root", edge.getString("from"));
        assertEquals("child", edge.getString("to"));
        assertFalse(edge.has("kind"));
        assertEquals("matrix", json.getJSONArray("edges").getJSONObject(1).getString("kind"));
        assertFalse(json.getJSONArray("edges").getJSONObject(2).has("kind"));
    }

    @Test
    void graphToJSONUsesConfiguredNodeId() {
        final OrgChartGraph graph = new OrgChartGraph();
        graph.addNode(new DefaultOrgChartNode("employee-1", "Jane", "Engineer"));

        final JSONObject json = OrgChartRenderer.toJSON(graph, "employeeId");

        final JSONObject nodeJson = json.getJSONArray("nodes").getJSONObject(0);
        assertEquals("employee-1", nodeJson.getString("employeeId"));
        assertFalse(nodeJson.has("id"));
    }

}
