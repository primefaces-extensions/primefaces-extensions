/**
 * PrimeFaces Extensions Kanban Widget
 * Copyright (c) 2011-2026 PrimeFaces Extensions
 */
if (PrimeFaces.component) {
    PrimeFaces.component.ExtKanban = class extends PrimeFaces.component.DeferredComponent {

        init(cfg) {
            super.init(cfg);
            this.cfg = cfg;
            this.boards = typeof cfg.boards === 'string' ? JSON.parse(cfg.boards) : (cfg.boards || []);

            if (this.cfg.extender && typeof this.cfg.extender === 'function') {
                this.cfg.extender.call(this);
            }

            this.renderDeferred();
        }

        _render() {
            var $this = this;

            var options = {
                element: PrimeFaces.escapeClientId(this.id),
                boards: this.boards,
                dragItems: this.cfg.draggable !== false,
                dragBoards: this.cfg.dragBoards !== false,
                gutter: this.cfg.gutter || '15px',
                widthBoard: this.cfg.widthBoard || '250px',
                responsivePercentage: this.cfg.responsivePercentage === true,
                itemAddOptions: {
                    enabled: this.cfg.addItemButton || false,
                    content: '+ Add Item',
                    footer: false
                },
                itemHandleOptions: this._buildHandleOptions(),
                dropEl: function(el, target, source, sibling) {
                    if (!target.contains(el)) {
                        return;
                    }
                    var itemId = el.getAttribute('data-eid');
                    var sourceBoard = source.closest('.kanban-board');
                    var targetBoard = target.closest('.kanban-board');
                    var sourceId = sourceBoard ? sourceBoard.getAttribute('data-id') : null;
                    var targetId = targetBoard ? targetBoard.getAttribute('data-id') : null;
                    var targetIndex = Array.prototype.slice.call(target.children).indexOf(el);
                    $this.onDrop(itemId, sourceId, targetId, targetIndex);
                },
                buttonClick: function(el, boardId) {
                    $this.onAddItem(boardId);
                },
                click: function(el) {
                    var itemId = el.getAttribute('data-eid');
                    var board = el.closest('.kanban-board');
                    var columnId = board ? board.getAttribute('data-id') : null;
                    $this.onItemClick(itemId, columnId);
                },
                context: function(el, event) {
                    var itemId = el.getAttribute('data-eid');
                    var board = el.closest('.kanban-board');
                    var columnId = board ? board.getAttribute('data-id') : null;
                    event.preventDefault();
                    $this.onItemRightClick(itemId, columnId, el);

                    if ($this.cfg.bindContextMenu) {
                        var menuEvent = $.extend(new $.Event('contextmenu'), {
                            target: el,
                            pageX: event.pageX,
                            pageY: event.pageY,
                            originalEvent: event
                        });
                        PF($this.cfg.bindContextMenu).show(menuEvent);
                    }
                },
                dragBoard: function(el) {
                    var boardId = el.getAttribute('data-id');
                    $this.onDragBoard(boardId);
                },
                dragendBoard: function(el) {
                    var boardId = el.getAttribute('data-id');
                    var kanbanContainer = el.closest('.kanban-container');
                    var boardElements = kanbanContainer ? Array.prototype.slice.call(kanbanContainer.querySelectorAll('.kanban-board')) : [];
                    var newIndex = boardElements.indexOf(el);
                    $this.onDragendBoard(boardId, newIndex);
                }
            };

            this.instance = new jKanban(options);
            this._bindInteractiveItemClicks();

            if (this.cfg.touchDraggable === true) {
                this._bindTouchEvents();
            }

            if ($this.hasBehavior('itemRightClick') || $this.cfg.bindContextMenu) {
                var container = document.getElementById(this.id);
                if (container) {
                    container.addEventListener('contextmenu', function(event) {
                        var item = event.target.closest('.kanban-item');
                        if (item) {
                            event.preventDefault();
                            event.stopPropagation();
                            options.context(item, event);
                        }
                    });
                }
            }
        }

        onDrop(itemId, sourceColumnId, targetColumnId, newPosition) {
            if (this.hasBehavior('drop')) {
                this.callBehavior('drop', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_itemId', value: itemId},
                        {name: this.id + '_sourceColumnId', value: sourceColumnId},
                        {name: this.id + '_targetColumnId', value: targetColumnId},
                        {name: this.id + '_newPosition', value: newPosition}
                    ]
                });
            }
        }

        onAddItem(columnId) {
            if (this.hasBehavior('itemAdd')) {
                this.callBehavior('itemAdd', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_columnId', value: columnId}
                    ]
                });
            }
        }

        onItemClick(itemId, columnId) {
            if (this.hasBehavior('itemClick')) {
                this.callBehavior('itemClick', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_itemId', value: itemId},
                        {name: this.id + '_columnId', value: columnId}
                    ]
                });
            }
        }

        onItemRightClick(itemId, columnId, element) {
            if (this.hasBehavior('itemRightClick')) {
                this.callBehavior('itemRightClick', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_itemId', value: itemId},
                        {name: this.id + '_columnId', value: columnId}
                    ]
                });
            }
        }

        onDragBoard(boardId) {
            if (this.hasBehavior('dragBoard')) {
                this.callBehavior('dragBoard', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_boardId', value: boardId}
                    ]
                });
            }
        }

        onDragendBoard(boardId, newPosition) {
            if (this.hasBehavior('dragendBoard')) {
                this.callBehavior('dragendBoard', {
                    source: this.id,
                    process: this.id,
                    params: [
                        {name: this.id + '_boardId', value: boardId},
                        {name: this.id + '_newPosition', value: newPosition}
                    ]
                });
            }
        }

        addElement(boardId, itemConfig, position) {
            return this.instance.addElement(boardId, itemConfig, position);
        }

        addForm(boardId, formElement) {
            if (typeof formElement === 'string') {
                var temp = document.createElement('div');
                temp.innerHTML = formElement;
                formElement = temp.firstElementChild;
            }
            return this.instance.addForm(boardId, formElement);
        }

        findElement(itemId) {
            return this.instance.findElement(itemId);
        }

        findBoard(boardId) {
            return this.instance.findBoard(boardId);
        }

        getParentBoardID(itemId) {
            var el = this.instance.findElement(itemId);
            return el ? this.instance.getParentBoardID(el) : null;
        }

        getBoardElements(boardId) {
            return this.instance.getBoardElements(boardId);
        }

        replaceElement(itemId, itemConfig) {
            return this.instance.replaceElement(itemId, itemConfig);
        }

        removeBoard(boardId) {
            return this.instance.removeBoard(boardId);
        }

        refresh(cfg) {
            this._cleanup();
            super.refresh(cfg);
        }

        destroy() {
            this._cleanup();
            super.destroy();
        }

        _cleanup() {
            if (this._interactiveObserver) {
                this._interactiveObserver.disconnect();
                this._interactiveObserver = null;
            }
            if (this.instance) {
                if (this.instance.drake && this.instance.drake.destroy) {
                    this.instance.drake.destroy();
                }
                if (this.instance.drakeBoard && this.instance.drakeBoard.destroy) {
                    this.instance.drakeBoard.destroy();
                }
                this.instance = null;
                var container = document.getElementById(this.id);
                if (container) {
                    container.classList.remove('p-kanban-touch');
                    container.innerHTML = '';
                }
                if (this._touchStartHandler) {
                    if (container) {
                        container.removeEventListener('touchstart', this._touchStartHandler);
                    }
                    document.removeEventListener('touchmove', this._touchMoveHandler);
                    document.removeEventListener('touchend', this._touchEndHandler);
                    this._touchStartHandler = null;
                    this._touchMoveHandler = null;
                    this._touchEndHandler = null;
                }
            }
        }

        // jKanban calls preventDefault() for any click that bubbles to an item;
        // stop clicks on interactive elements at the target so they work natively.
        _bindInteractiveItemClicks() {
            var container = document.getElementById(this.id);
            if (!container) return;
            var selector = 'a, button, input, select, textarea, label';
            var bound = new WeakSet();
            var bind = function(node) {
                if (!node || node.nodeType !== 1) return;
                var elements = node.matches && node.matches(selector) ? [node] : [];
                if (node.querySelectorAll) {
                    elements = elements.concat(Array.prototype.slice.call(node.querySelectorAll(selector)));
                }
                for (var i = 0; i < elements.length; i++) {
                    var el = elements[i];
                    if (bound.has(el)) continue;
                    bound.add(el);
                    el.addEventListener('click', function(e) {
                        e.stopPropagation();
                    });
                }
            };
            this._interactiveObserver = new MutationObserver(function(mutations) {
                for (var i = 0; i < mutations.length; i++) {
                    var added = mutations[i].addedNodes;
                    for (var j = 0; j < added.length; j++) {
                        bind(added[j]);
                    }
                }
            });
            this._interactiveObserver.observe(container, { childList: true, subtree: true });
            bind(container);
        }

        _bindTouchEvents() {
            var $this = this;
            var container = document.getElementById(this.id);
            if (!container) return;

            container.classList.add('p-kanban-touch');
            this._touchDragging = false;

            this._touchStartHandler = function(e) {
                var item = e.target.closest('.kanban-item');
                if (!item || e.target.closest('a, button, input, select, textarea, label')) return;
                e.preventDefault();
                $this._touchDragging = true;
                var touch = e.touches[0];
                var mouseEvent = new MouseEvent('mousedown', {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: touch.clientX,
                    clientY: touch.clientY,
                    screenX: touch.screenX,
                    screenY: touch.screenY
                });
                item.dispatchEvent(mouseEvent);
            };

            this._touchMoveHandler = function(e) {
                if (!$this._touchDragging) return;
                e.preventDefault();
                var touch = e.touches[0];
                var mouseEvent = new MouseEvent('mousemove', {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: touch.clientX,
                    clientY: touch.clientY,
                    screenX: touch.screenX,
                    screenY: touch.screenY
                });
                document.dispatchEvent(mouseEvent);
            };

            this._touchEndHandler = function(e) {
                if (!$this._touchDragging) return;
                $this._touchDragging = false;
                var touch = e.changedTouches[0];
                var mouseEvent = new MouseEvent('mouseup', {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: touch.clientX,
                    clientY: touch.clientY,
                    screenX: touch.screenX,
                    screenY: touch.screenY
                });
                document.dispatchEvent(mouseEvent);
            };

            container.addEventListener('touchstart', this._touchStartHandler, { passive: false });
            document.addEventListener('touchmove', this._touchMoveHandler, { passive: false });
            document.addEventListener('touchend', this._touchEndHandler, { passive: false });
        }

        _buildHandleOptions() {
            var opts = {
                enabled: this.cfg.dragHandle === true
            };
            if (this.cfg.itemHandleOptions) {
                for (var k in this.cfg.itemHandleOptions) {
                    if (this.cfg.itemHandleOptions.hasOwnProperty(k)) {
                        opts[k] = this.cfg.itemHandleOptions[k];
                    }
                }
            }
            return opts;
        }
    };
}
