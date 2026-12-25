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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.extensions.component.gantt.GanttTask;
import org.primefaces.extensions.event.GanttDateChangeEvent;
import org.primefaces.extensions.event.GanttProgressChangeEvent;
import org.primefaces.extensions.event.GanttSelectEvent;
import org.primefaces.extensions.event.GanttViewChangeEvent;

@Named
@ViewScoped
public class GanttController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<GanttTask> basicTasks;
    private List<GanttTask> configTasks;

    private String lastClickedTaskId;
    private int clickCount;

    private String lastDateChangeTaskId;
    private String lastDateChangeStart;
    private String lastDateChangeEnd;
    private String dateChangedTaskIds;
    private int dateChangeCount;

    private String lastProgressTaskId;
    private int lastProgressValue;
    private int progressChangeCount;

    private String lastViewMode;
    private int viewChangeCount;

    @PostConstruct
    public void init() {
        basicTasks = new ArrayList<>();
        basicTasks.add(new GanttTask("t1", "Design", "2026-06-01", "2026-06-05",
                    Integer.valueOf(100), "", "#ff5e57", null, "task-design", null, null, false));
        basicTasks.add(new GanttTask("t2", "Development", "2026-06-06", "2026-06-12",
                    Integer.valueOf(50), "t1", "#54a0ff", null, "task-dev", null, null, false));
        basicTasks.add(new GanttTask("t3", "Testing", "2026-06-13", "2026-06-16",
                    Integer.valueOf(0), "t2", "#00d2d3"));
        basicTasks.add(new GanttTask("t4", "Release", "2026-06-17", "2026-06-19",
                    Integer.valueOf(25), "t2, t3", "#10ac84"));
        basicTasks.add(new GanttTask("t5", "Unscheduled", "", "",
                    null, null, null, null, null, null, null, true));

        configTasks = new ArrayList<>();
        configTasks.add(new GanttTask("c1", "Phase 1", "2026-03-05", "2026-03-10",
                    Integer.valueOf(60), "", "#54a0ff"));
        configTasks.add(new GanttTask("c2", "Phase 2", "2026-03-11", "2026-03-16",
                    Integer.valueOf(30), "c1", "#10ac84"));
    }

    public void onTaskClick(final GanttSelectEvent event) {
        clickCount++;
        lastClickedTaskId = event.getTaskId();
    }

    public void onDateChange(final GanttDateChangeEvent event) {
        dateChangeCount++;
        lastDateChangeTaskId = event.getTaskId();
        lastDateChangeStart = formatDate(event.getStart());
        lastDateChangeEnd = formatDate(event.getEnd());
        if (dateChangedTaskIds == null || dateChangedTaskIds.isEmpty()) {
            dateChangedTaskIds = lastDateChangeTaskId;
        }
        else {
            dateChangedTaskIds = dateChangedTaskIds + "," + lastDateChangeTaskId;
        }
        final GanttTask task = findTask(basicTasks, lastDateChangeTaskId);
        if (task != null && event.getStart() != null && event.getEnd() != null) {
            task.setStart(lastDateChangeStart);
            task.setEnd(lastDateChangeEnd);
        }
    }

    public void onProgressChange(final GanttProgressChangeEvent event) {
        progressChangeCount++;
        lastProgressTaskId = event.getTaskId();
        lastProgressValue = event.getProgress();
        final GanttTask task = findTask(basicTasks, lastProgressTaskId);
        if (task != null) {
            task.setProgress(Integer.valueOf(lastProgressValue));
        }
    }

    public void onViewChange(final GanttViewChangeEvent event) {
        viewChangeCount++;
        lastViewMode = event.getViewMode();
    }

    private GanttTask findTask(final List<GanttTask> tasks, final String taskId) {
        if (taskId == null) {
            return null;
        }
        for (int i = 0; i < tasks.size(); i++) {
            final GanttTask task = tasks.get(i);
            if (taskId.equals(task.getId())) {
                return task;
            }
        }
        return null;
    }

    private String formatDate(final Date date) {
        if (date == null) {
            return "";
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public List<GanttTask> getBasicTasks() {
        return basicTasks;
    }

    public List<GanttTask> getConfigTasks() {
        return configTasks;
    }

    public String getLastClickedTaskId() {
        return lastClickedTaskId;
    }

    public int getClickCount() {
        return clickCount;
    }

    public String getLastDateChangeTaskId() {
        return lastDateChangeTaskId;
    }

    public String getLastDateChangeStart() {
        return lastDateChangeStart;
    }

    public String getLastDateChangeEnd() {
        return lastDateChangeEnd;
    }

    public String getDateChangedTaskIds() {
        return dateChangedTaskIds;
    }

    public int getDateChangeCount() {
        return dateChangeCount;
    }

    public String getLastProgressTaskId() {
        return lastProgressTaskId;
    }

    public int getLastProgressValue() {
        return lastProgressValue;
    }

    public int getProgressChangeCount() {
        return progressChangeCount;
    }

    public String getLastViewMode() {
        return lastViewMode;
    }

    public int getViewChangeCount() {
        return viewChangeCount;
    }
}
