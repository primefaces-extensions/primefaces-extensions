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

import org.primefaces.extensions.event.KeynoteEvent;
import org.primefaces.extensions.model.keynote.KeynoteItem;

@Named
@ViewScoped
public class KeynoteController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<KeynoteItem> items;
    private int slideChangedCount;
    private boolean slideChangedCompleted;
    private boolean slideChangedLastSlide;
    private int slideTransitionEndCount;
    private boolean slideTransitionEndCompleted;
    private boolean slideTransitionEndLastSlide;
    private boolean submitDisabled = true;

    @PostConstruct
    public void init() {
        items = new ArrayList<>();
        items.add(new KeynoteItem(new SlideContent("Dynamic 1", "Content 1")));
        items.add(new KeynoteItem(new SlideContent("Dynamic 2", "Content 2"), "highlight"));
        items.add(new KeynoteItem(new SlideContent("Dynamic 3", "Content 3")));
    }

    public void onSlideChanged(final KeynoteEvent event) {
        slideChangedCount++;
        slideChangedCompleted = event.isCompleted();
        slideChangedLastSlide = event.isLastSlide();
        submitDisabled = !event.isLastSlide();
    }

    public void onSlideTransitionEnd(final KeynoteEvent event) {
        slideTransitionEndCount++;
        slideTransitionEndCompleted = event.isCompleted();
        slideTransitionEndLastSlide = event.isLastSlide();
        submitDisabled = !event.isLastSlide();
    }

    public List<KeynoteItem> getItems() {
        return items;
    }

    public int getSlideChangedCount() {
        return slideChangedCount;
    }

    public boolean isSlideChangedCompleted() {
        return slideChangedCompleted;
    }

    public boolean isSlideChangedLastSlide() {
        return slideChangedLastSlide;
    }

    public int getSlideTransitionEndCount() {
        return slideTransitionEndCount;
    }

    public boolean isSlideTransitionEndCompleted() {
        return slideTransitionEndCompleted;
    }

    public boolean isSlideTransitionEndLastSlide() {
        return slideTransitionEndLastSlide;
    }

    public boolean isSubmitDisabled() {
        return submitDisabled;
    }

    public static class SlideContent implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private String headline;
        private String content;

        public SlideContent(final String headline, final String content) {
            this.headline = headline;
            this.content = content;
        }

        public String getHeadline() {
            return headline;
        }

        public void setHeadline(final String headline) {
            this.headline = headline;
        }

        public String getContent() {
            return content;
        }

        public void setContent(final String content) {
            this.content = content;
        }
    }
}
