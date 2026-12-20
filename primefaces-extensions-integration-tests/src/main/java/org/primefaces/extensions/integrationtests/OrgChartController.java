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

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.extensions.component.orgchart.DefaultOrgChartNode;
import org.primefaces.extensions.component.orgchart.OrgChartGraph;
import org.primefaces.extensions.component.orgchart.OrgChartNode;
import org.primefaces.extensions.event.OrgChartClickEvent;

@Named
@ViewScoped
public class OrgChartController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final OrgChartNode orgChartNode;

    private final OrgChartGraph orgChartGraph;

    private String clickedNodeId;

    public OrgChartController() {
        orgChartNode = new DefaultOrgChartNode("root", "Root", "Root");
        orgChartNode.addChild(new DefaultOrgChartNode("child", "Child", "Child"));

        orgChartGraph = new OrgChartGraph();
        orgChartGraph.addNode(new DefaultOrgChartNode("ceo", "CEO", "Chief Executive Officer"));
        orgChartGraph.addNode(new DefaultOrgChartNode("sponsor", "Sponsor", "Executive Sponsor"));
        orgChartGraph.addNode(new DefaultOrgChartNode("cfo", "Finance Director", "Finance"));
        orgChartGraph.addNode(new DefaultOrgChartNode("finance", "Finance Lead", "Finance"));
        orgChartGraph.addNode(new DefaultOrgChartNode("vp", "Operations VP", "Operations"));
        orgChartGraph.addNode(new DefaultOrgChartNode("region", "Regional Manager", "Operations"));
        orgChartGraph.addNode(new DefaultOrgChartNode("ops", "Operations Lead", "Operations"));
        orgChartGraph.addNode(new DefaultOrgChartNode("shared", "Shared Assistant", "Administration"));
        orgChartGraph.addNode(new DefaultOrgChartNode("specialist", "Specialist", "Engineering"));

        orgChartGraph.addEdge("ceo", "sponsor");
        orgChartGraph.addEdge("ceo", "cfo");
        orgChartGraph.addEdge("ceo", "vp");
        orgChartGraph.addEdge("cfo", "finance");
        orgChartGraph.addEdge("vp", "region");
        orgChartGraph.addEdge("region", "ops");
        orgChartGraph.addEdge("sponsor", "shared");
        orgChartGraph.addEdge("finance", "shared");
        orgChartGraph.addEdge("ops", "shared");
        orgChartGraph.addEdge("shared", "specialist");
        orgChartGraph.addEdge("finance", "specialist");
    }

    public void onClick(final OrgChartClickEvent event) {
        clickedNodeId = event.getId();
    }

    public OrgChartNode getOrgChartNode() {
        return orgChartNode;
    }

    public OrgChartGraph getOrgChartGraph() {
        return orgChartGraph;
    }

    public String getClickedNodeId() {
        return clickedNodeId;
    }
}
