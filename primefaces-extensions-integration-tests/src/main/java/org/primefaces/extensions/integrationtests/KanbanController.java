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

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.extensions.event.KanbanAddEvent;
import org.primefaces.extensions.event.KanbanBoardDragEvent;
import org.primefaces.extensions.event.KanbanDragEvent;
import org.primefaces.extensions.event.KanbanItemClickEvent;
import org.primefaces.extensions.event.KanbanItemRightClickEvent;
import org.primefaces.extensions.model.kanban.KanbanColumn;
import org.primefaces.extensions.model.kanban.KanbanItem;

@Named
@ViewScoped
public class KanbanController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<KanbanColumn> basicColumns;
    private List<KanbanColumn> nonDraggableColumns;
    private List<KanbanColumn> restrictedColumns;
    private List<KanbanColumn> boardDragColumns;
    private List<KanbanColumn> lockedBoardColumns;
    private List<KanbanColumn> handleColumns;
    private List<KanbanColumn> touchColumns;
    private List<KanbanColumn> layoutColumns;
    private List<KanbanColumn> extenderColumns;
    private List<KanbanColumn> apiColumns;
    private List<KanbanColumn> dialogColumns;
    private List<KanbanColumn> linkColumns;

    private String lastDrop;
    private int dropCount;
    private String lastAddedColumn;
    private int addCount;
    private String lastClickedItem;
    private int clickCount;
    private String lastRightClickedItem;
    private int rightClickCount;
    private String selectedRightClickItemId;
    private String lastDraggedBoard;
    private int dragBoardCount;
    private String lastDragendBoard;
    private int dragendBoardCount;

    private String gutter = "20px";
    private String widthBoard = "220px";
    private boolean responsivePercentage;
    private boolean touchDraggable = true;

    @PostConstruct
    public void init() {
        initBasicColumns();
        initNonDraggableColumns();
        initRestrictedColumns();
        initBoardDragColumns();
        initLockedBoardColumns();
        initHandleColumns();
        initTouchColumns();
        initLayoutColumns();
        initExtenderColumns();
        initApiColumns();
        initDialogColumns();
        initLinkColumns();
    }

    private void initBasicColumns() {
        basicColumns = new ArrayList<>();

        final KanbanColumn todo = new KanbanColumn("todo", "To Do");
        todo.setCssClass("col-todo primary-col");
        final KanbanItem item1 = new KanbanItem("item1", "Task 1", "First description");
        item1.setCssClass("card-urgent card-highlight");
        item1.putData("priority", "high");
        item1.putData("points", Integer.valueOf(5));
        todo.addItem(item1);
        todo.addItem(new KanbanItem("item2", "<b>Escaped & \"Quoted\"</b>", "<script>window.xssTriggered=true;</script>"));

        final KanbanColumn inProgress = new KanbanColumn("inprogress", "In Progress");
        inProgress.setCssClass("col-progress");
        inProgress.addItem(new KanbanItem("item3", "Task 3", null));
        inProgress.addItem(new KanbanItem("item4", "Task 4", "Fourth description"));

        final KanbanColumn done = new KanbanColumn("done", "Done");
        done.setCssClass("col-done");
        done.addItem(new KanbanItem("item5", "Task 5", "Done description"));

        basicColumns.add(todo);
        basicColumns.add(inProgress);
        basicColumns.add(done);
    }

    private void initNonDraggableColumns() {
        nonDraggableColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("nd-todo", "ND To Do");
        todo.addItem(new KanbanItem("nd1", "ND Task 1"));
        final KanbanColumn done = new KanbanColumn("nd-done", "ND Done");
        done.addItem(new KanbanItem("nd2", "ND Task 2"));
        nonDraggableColumns.add(todo);
        nonDraggableColumns.add(done);
    }

    private void initRestrictedColumns() {
        restrictedColumns = new ArrayList<>();

        final KanbanColumn backlog = new KanbanColumn("backlog", "Backlog");
        backlog.setDragTo(List.of("inprogress"));
        backlog.addItem(new KanbanItem("r1", "Restricted 1"));

        final KanbanColumn inProgress = new KanbanColumn("inprogress", "In Progress");
        inProgress.setDragTo(List.of("done"));
        inProgress.addItem(new KanbanItem("r2", "Restricted 2"));

        final KanbanColumn done = new KanbanColumn("done", "Done");
        done.setDragTo(List.of("inprogress"));
        done.addItem(new KanbanItem("r3", "Restricted 3"));

        restrictedColumns.add(backlog);
        restrictedColumns.add(inProgress);
        restrictedColumns.add(done);
    }

    private void initBoardDragColumns() {
        boardDragColumns = new ArrayList<>();
        final KanbanColumn b1 = new KanbanColumn("b1", "First");
        b1.addItem(new KanbanItem("bd1", "Board Item 1"));
        final KanbanColumn b2 = new KanbanColumn("b2", "Second");
        b2.addItem(new KanbanItem("bd2", "Board Item 2"));
        final KanbanColumn b3 = new KanbanColumn("b3", "Third");
        b3.addItem(new KanbanItem("bd3", "Board Item 3"));
        boardDragColumns.add(b1);
        boardDragColumns.add(b2);
        boardDragColumns.add(b3);
    }

    private void initLockedBoardColumns() {
        lockedBoardColumns = new ArrayList<>();
        final KanbanColumn lb1 = new KanbanColumn("lb1", "Locked 1");
        lb1.addItem(new KanbanItem("lb-item1", "Locked Item 1"));
        final KanbanColumn lb2 = new KanbanColumn("lb2", "Locked 2");
        lb2.addItem(new KanbanItem("lb-item2", "Locked Item 2"));
        lockedBoardColumns.add(lb1);
        lockedBoardColumns.add(lb2);
    }

    private void initHandleColumns() {
        handleColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("h-todo", "Handle To Do");
        todo.addItem(new KanbanItem("h1", "Handle Task 1"));
        final KanbanColumn done = new KanbanColumn("h-done", "Handle Done");
        done.addItem(new KanbanItem("h2", "Handle Task 2"));
        handleColumns.add(todo);
        handleColumns.add(done);
    }

    private void initTouchColumns() {
        touchColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("t-todo", "Touch To Do");
        todo.addItem(new KanbanItem("t1", "Touch Task 1"));
        final KanbanColumn done = new KanbanColumn("t-done", "Touch Done");
        done.addItem(new KanbanItem("t2", "Touch Task 2"));
        touchColumns.add(todo);
        touchColumns.add(done);
    }

    private void initLayoutColumns() {
        layoutColumns = new ArrayList<>();
        final KanbanColumn l1 = new KanbanColumn("l1", "Layout 1");
        l1.addItem(new KanbanItem("li1", "Layout Item 1"));
        final KanbanColumn l2 = new KanbanColumn("l2", "Layout 2");
        l2.addItem(new KanbanItem("li2", "Layout Item 2"));
        final KanbanColumn l3 = new KanbanColumn("l3", "Layout 3");
        l3.addItem(new KanbanItem("li3", "Layout Item 3"));
        layoutColumns.add(l1);
        layoutColumns.add(l2);
        layoutColumns.add(l3);
    }

    private void initExtenderColumns() {
        extenderColumns = new ArrayList<>();
        final KanbanColumn e1 = new KanbanColumn("e1", "Extender 1");
        final KanbanItem item1 = new KanbanItem("e-item1", "Extended Task 1");
        item1.putData("priority", "high");
        e1.addItem(item1);
        final KanbanColumn e2 = new KanbanColumn("e2", "Extender 2");
        e2.addItem(new KanbanItem("e-item2", "Extended Task 2"));
        extenderColumns.add(e1);
        extenderColumns.add(e2);
    }

    private void initApiColumns() {
        apiColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("todo", "API To Do");
        todo.addItem(new KanbanItem("api1", "API Task 1"));
        final KanbanColumn inProgress = new KanbanColumn("inprogress", "API In Progress");
        inProgress.addItem(new KanbanItem("api2", "API Task 2"));
        final KanbanColumn done = new KanbanColumn("done", "API Done");
        done.addItem(new KanbanItem("api3", "API Task 3"));
        apiColumns.add(todo);
        apiColumns.add(inProgress);
        apiColumns.add(done);
    }

    private void initDialogColumns() {
        dialogColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("d-todo", "Dialog To Do");
        todo.addItem(new KanbanItem("d1", "Dialog Task 1"));
        final KanbanColumn done = new KanbanColumn("d-done", "Dialog Done");
        done.addItem(new KanbanItem("d2", "Dialog Task 2"));
        dialogColumns.add(todo);
        dialogColumns.add(done);
    }

    private void initLinkColumns() {
        linkColumns = new ArrayList<>();
        final KanbanColumn todo = new KanbanColumn("lk-todo", "Links To Do");
        final KanbanItem linkItem = new KanbanItem("link1", "Linked Task");
        linkItem.putData("url", "kanban001.xhtml");
        linkItem.putData("linkText", "#1");
        todo.addItem(linkItem);
        final KanbanItem buttonItem = new KanbanItem("link2", "Button Task");
        buttonItem.putData("actionButton", Boolean.TRUE);
        todo.addItem(buttonItem);
        todo.addItem(new KanbanItem("link3", "Plain Task"));
        linkColumns.add(todo);
    }

    public void onDrop(final KanbanDragEvent event) {
        dropCount++;
        lastDrop = event.getItemId() + ":" + event.getSourceColumnId() + "->" + event.getTargetColumnId() + "@" + event.getNewPosition();
    }

    public void onAddItem(final KanbanAddEvent event) {
        addCount++;
        lastAddedColumn = event.getColumnId();
        for (int i = 0; i < basicColumns.size(); i++) {
            final KanbanColumn col = basicColumns.get(i);
            if (col.getId().equals(event.getColumnId())) {
                col.addItem(new KanbanItem("added-" + addCount, "Added Task " + addCount));
                break;
            }
        }
    }

    public void onItemClick(final KanbanItemClickEvent event) {
        clickCount++;
        lastClickedItem = event.getItemId() + "@" + event.getColumnId();
    }

    public void onItemRightClick(final KanbanItemRightClickEvent event) {
        rightClickCount++;
        selectedRightClickItemId = event.getItemId();
        lastRightClickedItem = event.getItemId() + "@" + event.getColumnId();
    }

    public void deleteRightClickedItem() {
        if (selectedRightClickItemId == null) {
            return;
        }
        for (int i = 0; i < basicColumns.size(); i++) {
            final List<KanbanItem> items = basicColumns.get(i).getItems();
            for (int j = 0; j < items.size(); j++) {
                if (selectedRightClickItemId.equals(items.get(j).getId())) {
                    items.remove(j);
                    selectedRightClickItemId = null;
                    return;
                }
            }
        }
    }

    public void onDragBoard(final KanbanBoardDragEvent event) {
        dragBoardCount++;
        lastDraggedBoard = event.getBoardId();
    }

    public void onDragendBoard(final KanbanBoardDragEvent event) {
        dragendBoardCount++;
        lastDragendBoard = event.getBoardId() + "@" + event.getNewPosition();
    }

    public void enableResponsive() {
        responsivePercentage = true;
    }

    public void toggleTouchDraggable() {
        touchDraggable = !touchDraggable;
    }

    public List<KanbanColumn> getBasicColumns() {
        return basicColumns;
    }

    public List<KanbanColumn> getNonDraggableColumns() {
        return nonDraggableColumns;
    }

    public List<KanbanColumn> getRestrictedColumns() {
        return restrictedColumns;
    }

    public List<KanbanColumn> getBoardDragColumns() {
        return boardDragColumns;
    }

    public List<KanbanColumn> getLockedBoardColumns() {
        return lockedBoardColumns;
    }

    public List<KanbanColumn> getHandleColumns() {
        return handleColumns;
    }

    public List<KanbanColumn> getTouchColumns() {
        return touchColumns;
    }

    public List<KanbanColumn> getLayoutColumns() {
        return layoutColumns;
    }

    public List<KanbanColumn> getExtenderColumns() {
        return extenderColumns;
    }

    public List<KanbanColumn> getApiColumns() {
        return apiColumns;
    }

    public List<KanbanColumn> getDialogColumns() {
        return dialogColumns;
    }

    public List<KanbanColumn> getLinkColumns() {
        return linkColumns;
    }

    public String getLastDrop() {
        return lastDrop;
    }

    public int getDropCount() {
        return dropCount;
    }

    public String getLastAddedColumn() {
        return lastAddedColumn;
    }

    public int getAddCount() {
        return addCount;
    }

    public String getLastClickedItem() {
        return lastClickedItem;
    }

    public int getClickCount() {
        return clickCount;
    }

    public String getLastRightClickedItem() {
        return lastRightClickedItem;
    }

    public int getRightClickCount() {
        return rightClickCount;
    }

    public String getLastDraggedBoard() {
        return lastDraggedBoard;
    }

    public int getDragBoardCount() {
        return dragBoardCount;
    }

    public String getLastDragendBoard() {
        return lastDragendBoard;
    }

    public int getDragendBoardCount() {
        return dragendBoardCount;
    }

    public String getGutter() {
        return gutter;
    }

    public void setGutter(final String gutter) {
        this.gutter = gutter;
    }

    public String getWidthBoard() {
        return widthBoard;
    }

    public void setWidthBoard(final String widthBoard) {
        this.widthBoard = widthBoard;
    }

    public boolean isResponsivePercentage() {
        return responsivePercentage;
    }

    public void setResponsivePercentage(final boolean responsivePercentage) {
        this.responsivePercentage = responsivePercentage;
    }

    public boolean isTouchDraggable() {
        return touchDraggable;
    }

    public void setTouchDraggable(final boolean touchDraggable) {
        this.touchDraggable = touchDraggable;
    }
}
