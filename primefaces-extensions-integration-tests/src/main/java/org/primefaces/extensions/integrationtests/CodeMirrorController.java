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

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.extensions.event.CompleteEvent;

@Named
@ViewScoped
public class CodeMirrorController implements Serializable {

    @Serial
    private static final long serialVersionUID = 6139475621908346121L;

    private String value = "var a = 1;";
    private String ajaxValue = "initial";
    private String mode = "javascript";
    private int changeCount;
    private String lastToken;

    public void submit() {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Submitted", "Value saved"));
    }

    public void onChange() {
        changeCount++;
    }

    public void changeMode() {
        mode = "xml";
    }

    public List<String> complete(final CompleteEvent event) {
        lastToken = event.getToken();
        final List<String> suggestions = new ArrayList<>();
        suggestions.add(lastToken + "Alpha");
        suggestions.add(lastToken + "Beta");
        return suggestions;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getAjaxValue() {
        return ajaxValue;
    }

    public void setAjaxValue(String ajaxValue) {
        this.ajaxValue = ajaxValue;
    }

    public String getMode() {
        return mode;
    }

    public int getChangeCount() {
        return changeCount;
    }

    public String getLastToken() {
        return lastToken;
    }
}
