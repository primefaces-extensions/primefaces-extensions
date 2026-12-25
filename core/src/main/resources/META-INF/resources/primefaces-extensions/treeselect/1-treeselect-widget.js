/**
 * PrimeFaces Extensions TreeSelect component.
 *
 * @since 17.0.0
 */
PrimeFaces.component.ExtTreeSelect = class extends PrimeFaces.component.DynamicOverlayComponent {

    init(cfg) {
        this.panel = $(PrimeFaces.escapeClientId(cfg.id) + '_panel');
        this.cfg = cfg;
        this.id = cfg.id;
        this.jqId = PrimeFaces.escapeClientId(cfg.id);
        this.jq = $(this.jqId);

        this.cfg.selectionMode = this.cfg.selectionMode || 'single';
        this.cfg.display = this.cfg.display || 'comma';
        this.cfg.labelSeparator = this.cfg.labelSeparator !== undefined ? this.cfg.labelSeparator : ', ';
        this.cfg.filterMatchMode = this.cfg.filterMatchMode || 'contains';
        this.cfg.filterMode = this.cfg.filterMode || 'lenient';
        this.cfg.propagateUp = this.cfg.propagateUp !== false;
        this.cfg.propagateDown = this.cfg.propagateDown !== false;
        this.cfg.filterInputAutoFocus = this.cfg.filterInputAutoFocus !== false;

        this.focusInput = $(this.jqId + '_focus');
        this.selectionHolder = $(this.jqId + '_selection');
        this.labelContainer = this.jq.children('.p-treeselect-label-container');
        this.label = this.labelContainer.children('.p-treeselect-label');
        this.clearIcon = this.jq.children('.p-treeselect-clear-icon');
        this.trigger = this.jq.children('.p-treeselect-trigger');
        this.triggers = this.labelContainer.add(this.trigger);
        this.filterInput = this.panel.find('.p-treeselect-filter');
        this.closeButton = this.panel.find('.p-treeselect-close');
        this.tree = this.panel.find('.p-tree');
        this.treeContainer = this.tree.children('.p-tree-container');
        this.emptyMessage = this.panel.find('.p-treeselect-empty-message');

        const rawSelection = this.selectionHolder.val();
        this.selections = (rawSelection && rawSelection.length > 0) ? String(rawSelection).split(',') : [];
        this.preFilterExpanded = null;
        this.focusedNode = null;
        this.hideOverlayHandler = null;
        this.resizeHandler = null;
        this.scrollHandler = null;

        super.init(cfg, this.panel, cfg.id + '_panel');
        this.overlayRegistered = !this.cfg.disabled;

        if (this.isCheckboxSelection() && this.cfg.propagateUp) {
            this.preselectCheckbox();
        }

        if (this.panel.hasClass('p-hidden')) {
            this.panel.removeClass('p-hidden').css('display', 'none');
        }

        this.bindEvents();
    }

    bindEvents() {
        const ns = '.treeselect';

        this.jq.off('click' + ns)
            .on('click' + ns, '.p-treeselect-token-icon', (e) => {
                e.stopPropagation();
                if (this.isDisabledOrReadonly()) {
                    return;
                }
                const rowKey = $(e.currentTarget).closest('.p-treeselect-token').attr('data-rowkey');
                if (rowKey !== undefined) {
                    this.unselectByChip(rowKey);
                }
            })
            .on('click' + ns, '.p-treeselect-clear-icon', (e) => {
                e.stopPropagation();
                if (!this.isDisabledOrReadonly()) {
                    this.clear();
                }
            })
            .on('keydown' + ns, '.p-treeselect-clear-icon', (e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    e.stopPropagation();
                    if (!this.isDisabledOrReadonly()) {
                        this.clear();
                    }
                }
            });

        this.triggers.off('click' + ns).on('click' + ns, (e) => {
            if ($(e.target).closest('.p-treeselect-token-icon, .p-treeselect-clear-icon').length > 0) {
                return;
            }
            if (this.isDisabledOrReadonly()) {
                return;
            }
            this.focus();
            this.toggle();
            e.preventDefault();
        });

        this.focusInput.off(ns)
            .on('focus' + ns, () => {
                if (!this.cfg.disabled) {
                    this.jq.addClass('p-state-focus');
                }
            })
            .on('blur' + ns, () => {
                this.jq.removeClass('p-state-focus');
            })
            .on('keydown' + ns, (e) => {
                if (this.isDisabledOrReadonly()) {
                    return;
                }
                switch (e.key) {
                    case 'ArrowDown':
                        e.preventDefault();
                        if (!this.isVisible()) {
                            this.show();
                        }
                        else {
                            this.focusFirstNode();
                        }
                        break;

                    case 'Enter':
                    case ' ':
                        e.preventDefault();
                        this.toggle();
                        break;

                    case 'Escape':
                        if (this.isVisible()) {
                            e.preventDefault();
                            this.hide();
                        }
                        break;

                    case 'Tab':
                        if (this.isVisible()) {
                            this.hide();
                        }
                        break;

                    default:
                        break;
                }
            });

        if (this.closeButton.length) {
            this.closeButton.off('click' + ns).on('click' + ns, (e) => {
                e.preventDefault();
                this.hide();
                this.focus();
            });
        }

        if (this.filterInput.length) {
            this.filterInput.off(ns)
                .on('input' + ns, (e) => {
                    this.filter($(e.currentTarget).val());
                })
                .on('keydown' + ns, (e) => {
                    if (e.key === 'ArrowDown' || e.key === 'Enter') {
                        e.preventDefault();
                        this.focusFirstNode();
                    }
                    else if (e.key === 'Escape') {
                        e.preventDefault();
                        this.hide();
                        this.focus();
                    }
                });
        }

        this.panel.off(ns)
            .on('click' + ns, '.p-tree-toggler', (e) => {
                e.stopPropagation();
                if (this.isDisabledOrReadonly()) {
                    return;
                }
                const node = $(e.currentTarget).closest('li.p-treenode');
                this.toggleNodeElement(node);
            })
            .on('click' + ns, '.p-treenode-content', (e) => {
                if ($(e.target).closest('.p-tree-toggler').length > 0 || this.isInteractiveTarget(e.target)) {
                    return;
                }
                if (this.isDisabledOrReadonly()) {
                    return;
                }
                const content = $(e.currentTarget);
                if (!content.hasClass('p-tree-selectable')) {
                    return;
                }
                const node = content.parent('li.p-treenode');
                this.handleNodeClick(node, e);
            })
            .on('keydown' + ns, '.p-treenode-label', (e) => {
                if (this.isInteractiveTarget(e.target)) {
                    return;
                }
                this.handleNodeKeyDown($(e.currentTarget).closest('li.p-treenode'), e);
            })
            .on('keydown' + ns, (e) => {
                if (e.key === 'Escape' && this.isVisible()) {
                    e.preventDefault();
                    this.hide();
                    this.focus();
                }
            });
    }

    bindPanelEvents() {
        this.hideOverlayHandler = PrimeFaces.utils.registerHideOverlayHandler(
            this,
            'mousedown.' + this.id + '_hide',
            this.panel,
            () => this.triggers.add(this.jq),
            (e, eventTarget) => {
                if (!(this.panel.is(eventTarget) || this.panel.has(eventTarget[0] || '').length > 0)) {
                    this.hide();
                }
            }
        );

        this.resizeHandler = PrimeFaces.utils.registerResizeHandler(
            this,
            'resize.' + this.id + '_hide',
            this.panel,
            () => this.handleViewportChange()
        );

        this.scrollHandler = PrimeFaces.utils.registerConnectedOverlayScrollHandler(
            this,
            'scroll.' + this.id + '_hide',
            this.jq,
            () => this.handleViewportChange()
        );
    }

    unbindPanelEvents() {
        if (this.hideOverlayHandler) {
            this.hideOverlayHandler.unbind();
            this.hideOverlayHandler = null;
        }
        if (this.resizeHandler) {
            this.resizeHandler.unbind();
            this.resizeHandler = null;
        }
        if (this.scrollHandler) {
            this.scrollHandler.unbind();
            this.scrollHandler = null;
        }
    }

    handleViewportChange() {
        if (PrimeFaces.env.mobile || PrimeFaces.hideOverlaysOnViewportChange === false) {
            this.alignPanel();
        }
        else {
            this.hide();
        }
    }

    alignPanel() {
        this.panel.css('min-width', this.jq.outerWidth() + 'px');

        if (this.panel.parent().is(this.jq)) {
            this.panel.css({
                left: '0px',
                top: this.jq.innerHeight() + 'px',
                'transform-origin': 'center top'
            });
        }
        else {
            PrimeFaces.utils.position(this.panel.css({ left: '0px', top: '0px', 'transform-origin': 'center top' }), {
                my: 'left top',
                at: 'left bottom',
                of: this.jq,
                collision: 'flipfit',
                using: function(pos, directions) {
                    $(this).css('transform-origin', 'center ' + directions.vertical).css(pos);
                }
            });
        }
    }

    show() {
        if (this.isDisabledOrReadonly() || this.isVisible()) {
            return;
        }

        PrimeFaces.nextZindex(this.panel);
        this.panel.css('display', 'block');
        this.alignPanel();
        this.jq.addClass('p-inputwrapper-focus');
        this.focusInput.attr('aria-expanded', 'true');
        this.trigger.attr('aria-expanded', 'true');
        this.bindPanelEvents();
        if (this.filterInput.length && this.cfg.filterInputAutoFocus) {
            this.filterInput.trigger('focus');
        }
        if (this.cfg.onShow) {
            this.cfg.onShow.call(this);
        }
    }

    hide() {
        if (!this.isVisible()) {
            return;
        }

        this.unbindPanelEvents();
        this.panel.css({ display: 'none', 'z-index': '' });
        this.jq.removeClass('p-inputwrapper-focus');
        this.focusInput.attr('aria-expanded', 'false');
        this.trigger.attr('aria-expanded', 'false');
        if (this.cfg.filter && this.cfg.resetFilterOnHide) {
            this.resetFilter();
        }
        if (this.cfg.onHide) {
            this.cfg.onHide.call(this);
        }
    }

    toggle() {
        if (this.isVisible()) {
            this.hide();
        }
        else {
            this.show();
        }
    }

    isVisible() {
        return this.panel.is(':visible');
    }

    isDisabledOrReadonly() {
        return Boolean(this.cfg.disabled || this.cfg.readonly || this.jq.hasClass('p-state-disabled') || this.jq.hasClass('p-state-readonly'));
    }

    isInteractiveTarget(target) {
        return $(target).closest('input, textarea, select, button, a, [contenteditable="true"]').length > 0;
    }

    isSingleSelection() {
        return this.cfg.selectionMode === 'single';
    }

    isMultipleSelection() {
        return this.cfg.selectionMode === 'multiple';
    }

    isCheckboxSelection() {
        return this.cfg.selectionMode === 'checkbox';
    }

    handleNodeClick(node, event) {
        const rowKey = node.attr('data-rowkey');
        const selected = node.hasClass('p-treenode-selected');

        if (this.isCheckboxSelection()) {
            this.toggleCheckboxNode(node, !selected, true);
            return;
        }

        if (this.isSingleSelection()) {
            if (!selected) {
                this.unselectAllVisual();
                this.selections = [];
                this.markNodeSelected(node);
                this.addSelectionKey(rowKey);
                this.updateLabel();
                this.fireBehaviorEvent('select', '_instantSelection', rowKey);
                this.fireOnChange();
            }
            this.hide();
            this.focus();
            return;
        }

        const metaKey = event && (event.metaKey || event.ctrlKey);
        if (this.cfg.metaKeySelection && !metaKey) {
            this.unselectAllVisual();
            this.selections = [];
            this.markNodeSelected(node);
            this.addSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('select', '_instantSelection', rowKey);
            this.fireOnChange();
        }
        else if (selected) {
            this.markNodeUnselected(node);
            this.removeSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('unselect', '_instantUnselection', rowKey);
            this.fireOnChange();
        }
        else {
            this.markNodeSelected(node);
            this.addSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('select', '_instantSelection', rowKey);
            this.fireOnChange();
        }
    }

    unselectByChip(rowKey) {
        const node = this.findNodeElement(rowKey);
        if (!node.length) {
            this.removeSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('unselect', '_instantUnselection', rowKey);
            this.fireOnChange();
            return;
        }

        if (!node.children('.p-treenode-content').hasClass('p-tree-selectable')) {
            return;
        }

        if (this.isCheckboxSelection()) {
            this.toggleCheckboxNode(node, false, true);
        }
        else {
            this.markNodeUnselected(node);
            this.removeSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('unselect', '_instantUnselection', rowKey);
            this.fireOnChange();
        }
    }

    toggleCheckboxNode(node, check, notify) {
        const rowKey = node.attr('data-rowkey');
        if (check) {
            this.checkNode(node);
        }
        else {
            this.uncheckNode(node);
        }

        if (this.cfg.propagateDown) {
            this.propagateCheckboxDown(node, check);
        }

        if (this.cfg.propagateUp) {
            this.propagateCheckboxUp(node);
        }

        this.updateLabel();

        if (notify) {
            if (check) {
                this.fireBehaviorEvent('select', '_instantSelection', rowKey);
            }
            else {
                this.fireBehaviorEvent('unselect', '_instantUnselection', rowKey);
            }
            this.fireOnChange();
        }
    }

    propagateCheckboxDown(node, check) {
        const directChildren = node.children('.p-treenode-children').children('li.p-treenode');
        for (let i = 0; i < directChildren.length; i++) {
            const childNode = $(directChildren[i]);
            if (!childNode.children('.p-treenode-content').hasClass('p-tree-selectable')) {
                continue;
            }
            if (check) {
                this.checkNode(childNode);
            }
            else {
                this.uncheckNode(childNode);
            }
            this.propagateCheckboxDown(childNode, check);
        }
    }

    propagateCheckboxUp(node) {
        let parentNode = node.parent('.p-treenode-children').parent('li.p-treenode');
        while (parentNode.length > 0) {
            if (!parentNode.children('.p-treenode-content').hasClass('p-tree-selectable')) {
                parentNode = parentNode.parent('.p-treenode-children').parent('li.p-treenode');
                continue;
            }

            const directChildren = parentNode.children('.p-treenode-children').children('li.p-treenode');
            let totalSelectable = 0;
            let checkedCount = 0;
            let partialCount = 0;

            directChildren.each((_i, childEl) => {
                const child = $(childEl);
                if (!child.children('.p-treenode-content').hasClass('p-tree-selectable')) {
                    return;
                }
                totalSelectable++;
                if (child.hasClass('p-treenode-selected')) {
                    checkedCount++;
                }
                else if (child.hasClass('p-treenode-hasselected')) {
                    partialCount++;
                }
            });

            if (totalSelectable > 0) {
                if (checkedCount === totalSelectable) {
                    this.checkNode(parentNode);
                }
                else if (checkedCount > 0 || partialCount > 0) {
                    this.partialCheckNode(parentNode);
                }
                else {
                    this.uncheckNode(parentNode);
                }
            }

            parentNode = parentNode.parent('.p-treenode-children').parent('li.p-treenode');
        }
    }

    preselectCheckbox() {
        const allParents = this.treeContainer.find('li.p-treenode-parent').get().reverse();
        for (let i = 0; i < allParents.length; i++) {
            const parent = $(allParents[i]);
            if (parent.hasClass('p-treenode-selected') || !parent.children('.p-treenode-content').hasClass('p-tree-selectable')) {
                continue;
            }
            const descendants = parent.children('.p-treenode-children').find('li.p-treenode-selected');
            if (descendants.length > 0) {
                this.partialCheckNode(parent);
            }
        }
    }

    checkNode(node) {
        const rowKey = node.attr('data-rowkey');
        const checkbox = node.children('.p-treenode-content').children('.p-checkbox');
        const box = checkbox.children('.p-checkbox-box');
        const icon = box.children('.p-checkbox-icon');

        box.addClass('p-state-active');
        icon.removeClass('p-checkbox-indeterminate-icon').addClass('p-checkbox-checked-icon');
        node.removeClass('p-treenode-hasselected p-treenode-unselected')
            .addClass('p-treenode-selected')
            .attr('aria-selected', 'true')
            .attr('aria-checked', 'true');
        this.addSelectionKey(rowKey);
    }

    partialCheckNode(node) {
        const rowKey = node.attr('data-rowkey');
        const checkbox = node.children('.p-treenode-content').children('.p-checkbox');
        const box = checkbox.children('.p-checkbox-box');
        const icon = box.children('.p-checkbox-icon');

        box.removeClass('p-state-active');
        icon.removeClass('p-checkbox-checked-icon').addClass('p-checkbox-indeterminate-icon');
        node.removeClass('p-treenode-selected p-treenode-unselected')
            .addClass('p-treenode-hasselected')
            .attr('aria-selected', 'false')
            .attr('aria-checked', 'mixed');
        this.removeSelectionKey(rowKey);
    }

    uncheckNode(node) {
        const rowKey = node.attr('data-rowkey');
        const checkbox = node.children('.p-treenode-content').children('.p-checkbox');
        const box = checkbox.children('.p-checkbox-box');
        const icon = box.children('.p-checkbox-icon');

        box.removeClass('p-state-active');
        icon.removeClass('p-checkbox-checked-icon p-checkbox-indeterminate-icon');
        node.removeClass('p-treenode-selected p-treenode-hasselected')
            .addClass('p-treenode-unselected')
            .attr('aria-selected', 'false')
            .attr('aria-checked', 'false');
        this.removeSelectionKey(rowKey);
    }

    markNodeSelected(node) {
        node.removeClass('p-treenode-unselected').addClass('p-treenode-selected').attr('aria-selected', 'true');
        node.children('.p-treenode-content').addClass('p-state-highlight');
    }

    markNodeUnselected(node) {
        node.removeClass('p-treenode-selected').addClass('p-treenode-unselected').attr('aria-selected', 'false');
        node.children('.p-treenode-content').removeClass('p-state-highlight');
    }

    unselectAllVisual() {
        const nodes = this.treeContainer.find('li.p-treenode');
        nodes.removeClass('p-treenode-selected p-treenode-hasselected')
            .addClass('p-treenode-unselected')
            .attr('aria-selected', 'false');
        nodes.children('.p-treenode-content').removeClass('p-state-highlight');

        if (this.isCheckboxSelection()) {
            nodes.attr('aria-checked', 'false');
            nodes.find('.p-checkbox-box').removeClass('p-state-active');
            nodes.find('.p-checkbox-icon').removeClass('p-checkbox-checked-icon p-checkbox-indeterminate-icon');
        }
    }

    addSelectionKey(rowKey) {
        if (rowKey !== undefined && this.selections.indexOf(rowKey) === -1) {
            this.selections.push(rowKey);
        }
    }

    removeSelectionKey(rowKey) {
        const idx = this.selections.indexOf(rowKey);
        if (idx !== -1) {
            this.selections.splice(idx, 1);
        }
    }

    updateLabel() {
        const selectedNodes = this.getSelectedNodeElements();
        const empty = selectedNodes.length === 0;
        let hasSelectableSelection = false;
        for (let i = 0; i < selectedNodes.length; i++) {
            if ($(selectedNodes[i]).children('.p-treenode-content').hasClass('p-tree-selectable')) {
                hasSelectableSelection = true;
                break;
            }
        }

        this.selectionHolder.val(this.selections.join(','));
        this.jq.toggleClass('p-inputwrapper-filled', !empty);
        if (this.clearIcon.length) {
            this.clearIcon.toggleClass('p-hidden', !hasSelectableSelection || this.isDisabledOrReadonly());
        }

        if (empty) {
            if (this.cfg.placeholder) {
                this.label.removeClass('p-treeselect-label-empty').addClass('p-placeholder').text(this.cfg.placeholder);
            }
            else {
                this.label.removeClass('p-placeholder').addClass('p-treeselect-label-empty').empty();
            }
            return;
        }

        this.label.removeClass('p-placeholder p-treeselect-label-empty');

        if (this.cfg.display === 'chip') {
            this.label.empty();
            const showRemove = !this.isDisabledOrReadonly();
            for (let i = 0; i < selectedNodes.length; i++) {
                const node = $(selectedNodes[i]);
                const rowKey = node.attr('data-rowkey');
                const nodeLabel = node.attr('data-label') || '';
                const isSelectable = node.children('.p-treenode-content').hasClass('p-tree-selectable');
                const token = $('<div class="p-treeselect-token p-chip"></div>').attr('data-rowkey', rowKey);
                const tokenLabel = $('<span class="p-treeselect-token-label p-chip-text"></span>').text(nodeLabel);
                token.append(tokenLabel);
                if (showRemove && isSelectable) {
                    token.append('<span class="p-treeselect-token-icon p-chip-remove-icon p-icon p-icon-close" role="button" tabindex="-1" aria-label="Remove"></span>');
                }
                this.label.append(token);
            }
        }
        else {
            const labels = [];
            for (let i = 0; i < selectedNodes.length; i++) {
                labels.push($(selectedNodes[i]).attr('data-label') || '');
            }
            this.label.text(labels.join(this.cfg.labelSeparator));
        }
    }

    getSelectedNodeElements() {
        return this.treeContainer.find('li.p-treenode-selected').get();
    }

    clear() {
        const keptKeys = [];
        const nodes = this.treeContainer.find('li.p-treenode');
        nodes.each((_i, el) => {
            const node = $(el);
            const content = node.children('.p-treenode-content');
            const isSelectable = content.hasClass('p-tree-selectable');
            if (!isSelectable && node.hasClass('p-treenode-selected')) {
                const rowKey = node.attr('data-rowkey');
                if (rowKey !== undefined) {
                    keptKeys.push(rowKey);
                }
                return;
            }
            if (isSelectable) {
                if (this.isCheckboxSelection()) {
                    this.uncheckNode(node);
                }
                else {
                    this.markNodeUnselected(node);
                }
            }
        });
        this.selections = keptKeys;
        if (this.isCheckboxSelection() && this.cfg.propagateUp) {
            this.preselectCheckbox();
        }
        this.updateLabel();
        if (this.hasBehavior && this.hasBehavior('clear')) {
            this.callBehavior('clear');
        }
        this.fireOnChange();
    }

    toggleNodeElement(node) {
        if (node.attr('aria-expanded') === 'true') {
            this.collapseNodeElement(node, true);
        }
        else {
            this.expandNodeElement(node, true);
        }
    }

    expandNodeElement(node, notify) {
        if (!node.length || !node.hasClass('p-treenode-parent')) {
            return;
        }
        node.attr('aria-expanded', 'true');
        node.children('.p-treenode-children').show();
        this.updateNodeIconState(node, true);
        if (this.isVisible()) {
            this.alignPanel();
        }
        if (notify) {
            this.fireBehaviorEvent('expand', '_expandNode', node.attr('data-rowkey'));
        }
    }

    collapseNodeElement(node, notify) {
        if (!node.length || !node.hasClass('p-treenode-parent')) {
            return;
        }
        node.attr('aria-expanded', 'false');
        node.children('.p-treenode-children').hide();
        this.updateNodeIconState(node, false);
        if (this.isVisible()) {
            this.alignPanel();
        }
        if (notify) {
            this.fireBehaviorEvent('collapse', '_collapseNode', node.attr('data-rowkey'));
        }
    }

    updateNodeIconState(node, expanded) {
        if (!this.cfg.iconStates) {
            return;
        }
        const nodeType = node.attr('data-nodetype');
        const state = this.cfg.iconStates[nodeType];
        if (!state) {
            return;
        }
        const icon = node.children('.p-treenode-content').children('.p-treenode-icon');
        if (!icon.length) {
            return;
        }
        if (expanded) {
            if (state.collapsedIcon) {
                icon.removeClass(state.collapsedIcon);
            }
            if (state.expandedIcon) {
                icon.addClass(state.expandedIcon);
            }
        }
        else {
            if (state.expandedIcon) {
                icon.removeClass(state.expandedIcon);
            }
            if (state.collapsedIcon) {
                icon.addClass(state.collapsedIcon);
            }
        }
    }

    filter(query) {
        const rawQuery = query !== undefined && query !== null ? String(query) : '';
        const normalizedQuery = this.cfg.filterCaseSensitive ? rawQuery.trim() : rawQuery.trim().toLowerCase();
        const allNodes = this.treeContainer.find('li.p-treenode');

        if (normalizedQuery === '') {
            allNodes.removeClass('p-treenode-hidden');
            if (this.preFilterExpanded !== null) {
                const expandedSet = this.preFilterExpanded;
                this.preFilterExpanded = null;
                this.treeContainer.find('li.p-treenode-parent').each((_i, el) => {
                    const node = $(el);
                    if (expandedSet[node.attr('data-rowkey')]) {
                        this.expandNodeElement(node, false);
                    }
                    else {
                        this.collapseNodeElement(node, false);
                    }
                });
            }
            this.emptyMessage.toggleClass('p-hidden', allNodes.length > 0);
            if (this.isVisible()) {
                this.alignPanel();
            }
            return;
        }

        if (this.preFilterExpanded === null) {
            this.preFilterExpanded = {};
            this.treeContainer.find('li.p-treenode-parent[aria-expanded="true"]').each((_i, el) => {
                this.preFilterExpanded[$(el).attr('data-rowkey')] = true;
            });
        }

        const strict = this.cfg.filterMode === 'strict';
        let anyVisible = false;
        const rootChildren = this.treeContainer.children('li.p-treenode');
        for (let i = 0; i < rootChildren.length; i++) {
            if (this.filterNodeRecursive($(rootChildren[i]), normalizedQuery, strict)) {
                anyVisible = true;
            }
        }

        this.emptyMessage.toggleClass('p-hidden', anyVisible);
        if (this.isVisible()) {
            this.alignPanel();
        }
    }

    filterNodeRecursive(node, normalizedQuery, strict) {
        const label = node.attr('data-label') || '';
        const normalizedLabel = this.cfg.filterCaseSensitive ? label : label.toLowerCase();
        const selfMatches = this.matchesFilter(normalizedLabel, normalizedQuery);
        let childMatches = false;

        if (node.hasClass('p-treenode-parent')) {
            const children = node.children('.p-treenode-children').children('li.p-treenode');
            if (selfMatches && !strict) {
                children.find('li.p-treenode').addBack().removeClass('p-treenode-hidden');
                childMatches = true;
            }
            else {
                for (let i = 0; i < children.length; i++) {
                    if (this.filterNodeRecursive($(children[i]), normalizedQuery, strict)) {
                        childMatches = true;
                    }
                }
            }
        }

        const visible = selfMatches || childMatches;
        node.toggleClass('p-treenode-hidden', !visible);

        if (node.hasClass('p-treenode-parent')) {
            if (childMatches) {
                this.expandNodeElement(node, false);
            }
            else if (selfMatches && strict) {
                this.collapseNodeElement(node, false);
            }
        }

        return visible;
    }

    matchesFilter(text, query) {
        switch (this.cfg.filterMatchMode) {
            case 'startsWith':
                return text.indexOf(query) === 0;
            case 'endsWith':
                return text.length >= query.length && text.lastIndexOf(query) === text.length - query.length;
            case 'exact':
                return text === query;
            case 'contains':
            default:
                return text.indexOf(query) !== -1;
        }
    }

    resetFilter() {
        if (this.filterInput.length) {
            this.filterInput.val('');
        }
        this.filter('');
    }

    handleNodeKeyDown(node, event) {
        if (!node.length) {
            return;
        }

        switch (event.key) {
            case 'ArrowDown': {
                event.preventDefault();
                const visibleNodes = this.getVisibleNodeElements();
                const idx = visibleNodes.indexOf(node[0]);
                if (idx >= 0 && idx + 1 < visibleNodes.length) {
                    this.focusNodeElement($(visibleNodes[idx + 1]));
                }
                break;
            }

            case 'ArrowUp': {
                event.preventDefault();
                const visibleNodes = this.getVisibleNodeElements();
                const idx = visibleNodes.indexOf(node[0]);
                if (idx > 0) {
                    this.focusNodeElement($(visibleNodes[idx - 1]));
                }
                else if (this.filterInput.length) {
                    this.filterInput.trigger('focus');
                }
                break;
            }

            case 'ArrowRight':
                if (node.hasClass('p-treenode-parent')) {
                    event.preventDefault();
                    if (node.attr('aria-expanded') !== 'true') {
                        this.expandNodeElement(node, true);
                    }
                    else {
                        const firstChild = node.children('.p-treenode-children').children('li.p-treenode:not(.p-treenode-hidden)').first();
                        if (firstChild.length) {
                            this.focusNodeElement(firstChild);
                        }
                    }
                }
                break;

            case 'ArrowLeft':
                if (node.hasClass('p-treenode-parent') && node.attr('aria-expanded') === 'true') {
                    event.preventDefault();
                    this.collapseNodeElement(node, true);
                }
                else {
                    const parentNode = node.parent('.p-treenode-children').parent('li.p-treenode');
                    if (parentNode.length) {
                        event.preventDefault();
                        this.focusNodeElement(parentNode);
                    }
                }
                break;

            case 'Home': {
                event.preventDefault();
                const visibleNodes = this.getVisibleNodeElements();
                if (visibleNodes.length > 0) {
                    this.focusNodeElement($(visibleNodes[0]));
                }
                break;
            }

            case 'End': {
                event.preventDefault();
                const visibleNodes = this.getVisibleNodeElements();
                if (visibleNodes.length > 0) {
                    this.focusNodeElement($(visibleNodes[visibleNodes.length - 1]));
                }
                break;
            }

            case 'Enter':
            case ' ':
                event.preventDefault();
                if (node.children('.p-treenode-content').hasClass('p-tree-selectable')) {
                    this.handleNodeClick(node, event);
                }
                break;

            case 'Escape':
                event.preventDefault();
                this.hide();
                this.focus();
                break;

            default:
                break;
        }
    }

    getVisibleNodeElements() {
        return this.treeContainer.find('li.p-treenode:visible:not(.p-treenode-hidden)').get();
    }

    focusFirstNode() {
        const visibleNodes = this.getVisibleNodeElements();
        if (visibleNodes.length > 0) {
            this.focusNodeElement($(visibleNodes[0]));
        }
    }

    focusNodeElement(node) {
        this.treeContainer.find('.p-treenode-label').attr('tabindex', '-1');
        const label = node.children('.p-treenode-content').children('.p-treenode-label');
        label.attr('tabindex', '0').trigger('focus');
        this.focusedNode = node;
    }

    findNodeElement(rowKey) {
        if (rowKey === undefined || rowKey === null) {
            return $();
        }
        return this.treeContainer.find('li.p-treenode[data-rowkey="' + CSS.escape(String(rowKey)) + '"]');
    }

    selectNode(rowKey) {
        const node = this.findNodeElement(rowKey);
        if (!node.length || !node.children('.p-treenode-content').hasClass('p-tree-selectable')) {
            return;
        }
        if (this.isCheckboxSelection()) {
            this.toggleCheckboxNode(node, true, true);
        }
        else if (this.isSingleSelection()) {
            this.unselectAllVisual();
            this.selections = [];
            this.markNodeSelected(node);
            this.addSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('select', '_instantSelection', rowKey);
            this.fireOnChange();
        }
        else if (!node.hasClass('p-treenode-selected')) {
            this.markNodeSelected(node);
            this.addSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('select', '_instantSelection', rowKey);
            this.fireOnChange();
        }
    }

    unselectNode(rowKey) {
        const node = this.findNodeElement(rowKey);
        if (!node.length || !node.children('.p-treenode-content').hasClass('p-tree-selectable')) {
            return;
        }
        if (this.isCheckboxSelection()) {
            this.toggleCheckboxNode(node, false, true);
        }
        else if (node.hasClass('p-treenode-selected')) {
            this.markNodeUnselected(node);
            this.removeSelectionKey(rowKey);
            this.updateLabel();
            this.fireBehaviorEvent('unselect', '_instantUnselection', rowKey);
            this.fireOnChange();
        }
    }

    expandNode(rowKey) {
        this.expandNodeElement(this.findNodeElement(rowKey), false);
    }

    collapseNode(rowKey) {
        this.collapseNodeElement(this.findNodeElement(rowKey), false);
    }

    expandAll() {
        this.treeContainer.find('li.p-treenode-parent').each((_i, el) => {
            this.expandNodeElement($(el), false);
        });
    }

    collapseAll() {
        this.treeContainer.find('li.p-treenode-parent').each((_i, el) => {
            this.collapseNodeElement($(el), false);
        });
    }

    getSelectedKeys() {
        return this.selections.slice();
    }

    disable() {
        this.hide();
        this.cfg.disabled = true;
        this.jq.addClass('p-state-disabled').removeClass('p-treeselect-clearable');
        this.focusInput.prop('disabled', true).attr('tabindex', '-1').attr('aria-disabled', 'true');
        if (this.filterInput.length) {
            this.filterInput.prop('disabled', true);
        }
        this.updateLabel();
    }

    enable() {
        this.cfg.disabled = false;
        this.jq.removeClass('p-state-disabled');
        if (this.cfg.showClear && !this.cfg.readonly) {
            this.jq.addClass('p-treeselect-clearable');
        }
        this.focusInput.prop('disabled', false).attr('tabindex', this.cfg.tabindex || '0').removeAttr('aria-disabled');
        if (this.filterInput.length) {
            this.filterInput.prop('disabled', false);
        }
        if (!this.overlayRegistered) {
            this.cfg.appendTo = PrimeFaces.utils.resolveAppendTo(this, this.jq, this.panel);
            PrimeFaces.utils.registerDynamicOverlay(this, this.panel, this.id + '_panel');
            this.overlayRegistered = true;
        }
        this.updateLabel();
    }

    focus() {
        const el = this.focusInput[0];
        if (el) {
            el.focus({ preventScroll: true });
        }
    }

    fireBehaviorEvent(eventName, paramSuffix, rowKey) {
        if (this.hasBehavior && this.hasBehavior(eventName)) {
            this.callBehavior(eventName, {
                params: [
                    { name: this.id + paramSuffix, value: rowKey }
                ]
            });
        }
    }

    fireOnChange() {
        if (this.cfg.onChange) {
            this.cfg.onChange.call(this);
        }
    }

    refresh(cfg) {
        this.unbindPanelEvents();
        super.refresh(cfg);
    }

    destroy() {
        this.unbindPanelEvents();
        super.destroy();
    }
};
