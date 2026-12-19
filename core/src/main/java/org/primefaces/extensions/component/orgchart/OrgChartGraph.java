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
package org.primefaces.extensions.component.orgchart;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Graph datasource for {@link OrgChart} where a node may report to multiple managers.
 *
 * @since 17.0.0
 */
public class OrgChartGraph implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<OrgChartNode> nodes;

    private List<OrgChartEdge> edges;

    public OrgChartGraph() {
        super();
        nodes = new ArrayList<>();
        edges = new ArrayList<>();
    }

    public OrgChartGraph(final List<OrgChartNode> nodes, final List<OrgChartEdge> edges) {
        super();
        this.nodes = nodes == null ? new ArrayList<>() : nodes;
        this.edges = edges == null ? new ArrayList<>() : edges;
    }

    public List<OrgChartNode> getNodes() {
        return nodes;
    }

    public void setNodes(final List<OrgChartNode> nodes) {
        this.nodes = nodes == null ? new ArrayList<>() : nodes;
    }

    public void addNode(final OrgChartNode node) {
        nodes.add(Objects.requireNonNull(node, "node"));
    }

    public List<OrgChartEdge> getEdges() {
        return edges;
    }

    public void setEdges(final List<OrgChartEdge> edges) {
        this.edges = edges == null ? new ArrayList<>() : edges;
    }

    public void addEdge(final OrgChartEdge edge) {
        edges.add(Objects.requireNonNull(edge, "edge"));
    }

    public void addEdge(final String from, final String to) {
        edges.add(new OrgChartEdge(from, to));
    }

    public void addEdge(final String from, final String to, final String kind) {
        edges.add(new OrgChartEdge(from, to, kind));
    }

}
