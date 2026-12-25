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

import jakarta.faces.component.UIComponent;
import jakarta.faces.event.AjaxBehaviorEvent;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.InputHolder;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.RTLAware;
import org.primefaces.component.api.StyleAware;
import org.primefaces.component.api.UITree;
import org.primefaces.event.NodeCollapseEvent;
import org.primefaces.event.NodeExpandEvent;
import org.primefaces.event.NodeSelectEvent;
import org.primefaces.event.NodeUnselectEvent;

/**
 * <code>TreeSelect</code> component base class.
 *
 * @since 17.0.0
 */
@FacesComponentBase
@FacesBehaviorEvents({
            @FacesBehaviorEvent(name = "select", event = NodeSelectEvent.class, description = "Fires when a node is selected.", defaultEvent = true),
            @FacesBehaviorEvent(name = "unselect", event = NodeUnselectEvent.class, description = "Fires when a node is unselected."),
            @FacesBehaviorEvent(name = "expand", event = NodeExpandEvent.class, description = "Fires when a node is expanded."),
            @FacesBehaviorEvent(name = "collapse", event = NodeCollapseEvent.class, description = "Fires when a node is collapsed."),
            @FacesBehaviorEvent(name = "clear", event = AjaxBehaviorEvent.class, description = "Fires when the selection is cleared.")
})
public abstract class TreeSelectBase extends UITree implements PrimeClientComponent, InputHolder, StyleAware, RTLAware {

    public static final String COMPONENT_TYPE = "org.primefaces.extensions.component.TreeSelect";
    public static final String COMPONENT_FAMILY = "org.primefaces.extensions.component";
    public static final String DEFAULT_RENDERER = "org.primefaces.extensions.component.TreeSelectRenderer";

    public TreeSelectBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Facet(description = "Custom header content displayed at the top of the overlay panel.")
    public abstract UIComponent getHeaderFacet();

    @Facet(description = "Custom footer content displayed at the bottom of the overlay panel.")
    public abstract UIComponent getFooterFacet();

    @Facet(description = "Custom content displayed when no nodes are available or match the filter.")
    public abstract UIComponent getEmptyMessageFacet();

    @Property(description = "Placeholder text displayed when no node is selected.")
    public abstract String getPlaceholder();

    @Property(description = "How selected nodes are displayed in the trigger: 'comma' or 'chip'.", defaultValue = "comma", allowedValues = {"comma", "chip"})
    public abstract String getDisplay();

    @Property(description = "Separator used to join selected node labels in comma display mode.", defaultValue = ", ")
    public abstract String getLabelSeparator();

    @Property(description = "Optional EL expression evaluated with var/nodeVar to compute the label text of a node.")
    public abstract String getItemLabel();

    @Property(description = "Disables the component.", defaultValue = "false")
    public abstract boolean isDisabled();

    @Property(description = "Makes the component read-only.", defaultValue = "false")
    public abstract boolean isReadonly();

    @Property(description = "Applies invalid visual state styling to the component.", defaultValue = "false")
    public abstract boolean isInvalid();

    @Property(description = "Displays a clear icon when a selection exists.", defaultValue = "false")
    public abstract boolean isShowClear();

    @Property(description = "Displays a filter input in the overlay header.", defaultValue = "false")
    public abstract boolean isFilter();

    @Property(description = "Placeholder text for the filter input.")
    public abstract String getFilterPlaceholder();

    @Property(description = "Match mode for filtering: 'contains', 'startsWith', 'endsWith', or 'exact'.", defaultValue = "contains",
                allowedValues = {"contains", "startsWith", "endsWith", "exact"})
    public abstract String getFilterMatchMode();

    @Property(description = "Tree filtering mode: 'lenient' or 'strict'.", defaultValue = "lenient", allowedValues = {"lenient", "strict"})
    public abstract String getFilterMode();

    @Property(description = "Performs case-sensitive filtering when true.", defaultValue = "false")
    public abstract boolean isFilterCaseSensitive();

    @Property(description = "Automatically focuses the filter input when the overlay opens.", defaultValue = "true")
    public abstract boolean isFilterInputAutoFocus();

    @Property(description = "Clears the filter value when the overlay is hidden.", defaultValue = "false")
    public abstract boolean isResetFilterOnHide();

    @Property(description = "Requires holding Meta/Ctrl key to toggle multiple selection when true.", defaultValue = "false")
    public abstract boolean isMetaKeySelection();

    @Property(description = "Message displayed when there are no nodes or no filter matches.", defaultValue = "No available options")
    public abstract String getEmptyMessage();

    @Property(description = "Maximum height of the overlay tree container.", defaultValue = "400px")
    public abstract String getScrollHeight();

    @Property(description = "Search expression for the element to append the overlay panel to.", defaultValue = "@(body)")
    public abstract String getAppendTo();

    @Property(description = "Inline style for the overlay panel.")
    public abstract String getPanelStyle();

    @Property(description = "Style class for the overlay panel.")
    public abstract String getPanelStyleClass();

    @Property(description = "Tab index of the focusable trigger element.", defaultValue = "0")
    public abstract String getTabindex();

    @Property(description = "Accessible label for the component.")
    public abstract String getAriaLabel();

    @Property(description = "Automatically expands ancestor branches of initially selected nodes.", defaultValue = "true")
    public abstract boolean isAutoExpandSelected();

    @Property(description = "Client-side callback executed when the overlay is shown.")
    public abstract String getOnShow();

    @Property(description = "Client-side callback executed when the overlay is hidden.")
    public abstract String getOnHide();

    @Property(description = "Client-side callback executed when the selection changes.")
    public abstract String getOnChange();
}
