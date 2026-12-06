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

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.shaded.json.JSONArray;
import org.primefaces.shaded.json.JSONException;
import org.primefaces.shaded.json.JSONObject;

@Named
@ViewScoped
public class WhiteboardController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String INITIAL_SCENE = "{"
                + "\"type\":\"excalidraw\","
                + "\"version\":2,"
                + "\"elements\":["
                + "{\"id\":\"rect-initial\",\"type\":\"rectangle\",\"x\":50,\"y\":50,\"width\":160,\"height\":80,\"angle\":0,"
                + "\"strokeColor\":\"#1971c2\",\"backgroundColor\":\"#a5d8ff\",\"fillStyle\":\"hachure\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":{\"type\":3},"
                + "\"seed\":11,\"version\":1,\"versionNonce\":11,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false}"
                + "],"
                + "\"appState\":{\"viewBackgroundColor\":\"#ffffff\"},"
                + "\"files\":{}"
                + "}";

    private String value;
    private String ajaxValue;
    private String readonlyValue;
    private String disabledValue;
    private String configuredValue;
    private String dialogValue;
    private int changeCount;
    private int initializeCount;

    public WhiteboardController() {
        value = INITIAL_SCENE;
        ajaxValue = INITIAL_SCENE;
        readonlyValue = INITIAL_SCENE;
        disabledValue = INITIAL_SCENE;
        configuredValue = INITIAL_SCENE;
        dialogValue = INITIAL_SCENE;
    }

    public void submit() {
        FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Submitted", "Elements: " + getElementCount()));
    }

    public void onChange() {
        changeCount++;
    }

    public void onInitialize() {
        initializeCount++;
    }

    public int getElementCount() {
        return countElements(value);
    }

    public int getAjaxElementCount() {
        return countElements(ajaxValue);
    }

    private int countElements(final String json) {
        if (json == null || json.isBlank()) {
            return 0;
        }
        try {
            final JSONObject obj = new JSONObject(json);
            final JSONArray elements = obj.optJSONArray("elements");
            if (elements == null) {
                return 0;
            }
            int active = 0;
            for (int i = 0; i < elements.length(); i++) {
                final JSONObject el = elements.optJSONObject(i);
                if (el != null && !el.optBoolean("isDeleted", false)) {
                    active++;
                }
            }
            return active;
        }
        catch (final JSONException e) {
            return 0;
        }
    }

    public String getValue() {
        return value;
    }

    public void setValue(final String value) {
        this.value = value;
    }

    public String getAjaxValue() {
        return ajaxValue;
    }

    public void setAjaxValue(final String ajaxValue) {
        this.ajaxValue = ajaxValue;
    }

    public String getReadonlyValue() {
        return readonlyValue;
    }

    public void setReadonlyValue(final String readonlyValue) {
        this.readonlyValue = readonlyValue;
    }

    public String getDisabledValue() {
        return disabledValue;
    }

    public void setDisabledValue(final String disabledValue) {
        this.disabledValue = disabledValue;
    }

    public String getConfiguredValue() {
        return configuredValue;
    }

    public void setConfiguredValue(final String configuredValue) {
        this.configuredValue = configuredValue;
    }

    public String getDialogValue() {
        return dialogValue;
    }

    public void setDialogValue(final String dialogValue) {
        this.dialogValue = dialogValue;
    }

    public int getChangeCount() {
        return changeCount;
    }

    public int getInitializeCount() {
        return initializeCount;
    }
}
