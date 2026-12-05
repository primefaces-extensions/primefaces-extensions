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
package org.primefaces.extensions.showcase.controller.whiteboard;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.shaded.json.JSONArray;
import org.primefaces.shaded.json.JSONException;
import org.primefaces.shaded.json.JSONObject;

/**
 * Controller for the Whiteboard showcase examples.
 */
@Named
@ViewScoped
public class WhiteboardController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String INITIAL_SCENE = "{"
                + "\"type\":\"excalidraw\","
                + "\"version\":2,"
                + "\"elements\":["
                + "{\"id\":\"rect-pf\",\"type\":\"rectangle\",\"x\":80,\"y\":120,\"width\":210,\"height\":90,\"angle\":0,"
                + "\"strokeColor\":\"#1971c2\",\"backgroundColor\":\"#a5d8ff\",\"fillStyle\":\"hachure\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":{\"type\":3},"
                + "\"seed\":101,\"version\":1,\"versionNonce\":101,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false},"
                + "{\"id\":\"text-pf\",\"type\":\"text\",\"x\":108,\"y\":150,\"width\":154,\"height\":30,\"angle\":0,"
                + "\"strokeColor\":\"#1e1e1e\",\"backgroundColor\":\"transparent\",\"fillStyle\":\"solid\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":null,"
                + "\"seed\":102,\"version\":1,\"versionNonce\":102,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false,\"text\":\"PrimeFaces\",\"fontSize\":24,\"fontFamily\":5,"
                + "\"textAlign\":\"center\",\"verticalAlign\":\"middle\",\"containerId\":null,\"originalText\":\"PrimeFaces\","
                + "\"autoResize\":true,\"lineHeight\":1.25},"
                + "{\"id\":\"arrow-1\",\"type\":\"arrow\",\"x\":305,\"y\":165,\"width\":130,\"height\":0,\"angle\":0,"
                + "\"strokeColor\":\"#1e1e1e\",\"backgroundColor\":\"transparent\",\"fillStyle\":\"solid\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":{\"type\":2},"
                + "\"seed\":103,\"version\":1,\"versionNonce\":103,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false,\"points\":[[0,0],[130,0]],\"startBinding\":null,"
                + "\"endBinding\":null,\"startArrowhead\":null,\"endArrowhead\":\"arrow\"},"
                + "{\"id\":\"rect-wb\",\"type\":\"rectangle\",\"x\":450,\"y\":120,\"width\":210,\"height\":90,\"angle\":0,"
                + "\"strokeColor\":\"#2f9e44\",\"backgroundColor\":\"#b2f2bb\",\"fillStyle\":\"hachure\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":{\"type\":3},"
                + "\"seed\":104,\"version\":1,\"versionNonce\":104,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false},"
                + "{\"id\":\"text-wb\",\"type\":\"text\",\"x\":478,\"y\":150,\"width\":154,\"height\":30,\"angle\":0,"
                + "\"strokeColor\":\"#1e1e1e\",\"backgroundColor\":\"transparent\",\"fillStyle\":\"solid\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":null,"
                + "\"seed\":105,\"version\":1,\"versionNonce\":105,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false,\"text\":\"Whiteboard\",\"fontSize\":24,\"fontFamily\":5,"
                + "\"textAlign\":\"center\",\"verticalAlign\":\"middle\",\"containerId\":null,\"originalText\":\"Whiteboard\","
                + "\"autoResize\":true,\"lineHeight\":1.25}"
                + "],"
                + "\"appState\":{\"viewBackgroundColor\":\"#ffffff\"},"
                + "\"files\":{}"
                + "}";

    private static final String DIALOG_SCENE = "{"
                + "\"type\":\"excalidraw\","
                + "\"version\":2,"
                + "\"elements\":["
                + "{\"id\":\"dlg-ellipse\",\"type\":\"ellipse\",\"x\":160,\"y\":90,\"width\":220,\"height\":110,\"angle\":0,"
                + "\"strokeColor\":\"#9c36b5\",\"backgroundColor\":\"#eebefa\",\"fillStyle\":\"hachure\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":{\"type\":2},"
                + "\"seed\":201,\"version\":1,\"versionNonce\":201,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false},"
                + "{\"id\":\"dlg-text\",\"type\":\"text\",\"x\":205,\"y\":130,\"width\":130,\"height\":30,\"angle\":0,"
                + "\"strokeColor\":\"#1e1e1e\",\"backgroundColor\":\"transparent\",\"fillStyle\":\"solid\",\"strokeWidth\":2,"
                + "\"strokeStyle\":\"solid\",\"roughness\":1,\"opacity\":100,\"roundness\":null,"
                + "\"seed\":202,\"version\":1,\"versionNonce\":202,\"isDeleted\":false,\"groupIds\":[],\"boundElements\":null,"
                + "\"updated\":1,\"link\":null,\"locked\":false,\"text\":\"Dialog Idea\",\"fontSize\":22,\"fontFamily\":5,"
                + "\"textAlign\":\"center\",\"verticalAlign\":\"middle\",\"containerId\":null,\"originalText\":\"Dialog Idea\","
                + "\"autoResize\":true,\"lineHeight\":1.25}"
                + "],"
                + "\"appState\":{\"viewBackgroundColor\":\"#ffffff\"},"
                + "\"files\":{}"
                + "}";

    private String sceneJson;
    private String dialogSceneJson;
    private String extenderSceneJson;
    private String theme;
    private String locale;
    private boolean readonly;
    private boolean zenMode;
    private boolean gridMode;
    private int changeCount;

    private List<String> themes;
    private List<String> locales;

    @PostConstruct
    public void init() {
        sceneJson = INITIAL_SCENE;
        dialogSceneJson = DIALOG_SCENE;
        extenderSceneJson = INITIAL_SCENE;
        theme = "auto";
        locale = "en";
        themes = Arrays.asList("auto", "light", "dark");
        locales = Arrays.asList("en", "de", "fr", "es", "it", "ja", "zh_CN");
    }

    public void onChange() {
        changeCount++;
    }

    public void save() {
        addMessage("Scene Saved", "Active elements: " + getElementCount());
    }

    public void saveDialog() {
        addMessage("Dialog Scene Saved", "Active elements: " + countElements(dialogSceneJson));
    }

    public void reset() {
        sceneJson = INITIAL_SCENE;
        addMessage("Scene Reset", "Restored the initial diagram.");
    }

    public int getElementCount() {
        return countElements(sceneJson);
    }

    private int countElements(final String json) {
        if (json == null || json.isBlank()) {
            return 0;
        }
        try {
            final JSONObject root = new JSONObject(json);
            final JSONArray elements = root.optJSONArray("elements");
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

    private void addMessage(final String summary, final String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, summary, detail));
    }

    public String getSceneJson() {
        return sceneJson;
    }

    public void setSceneJson(final String sceneJson) {
        this.sceneJson = sceneJson;
    }

    public String getDialogSceneJson() {
        return dialogSceneJson;
    }

    public void setDialogSceneJson(final String dialogSceneJson) {
        this.dialogSceneJson = dialogSceneJson;
    }

    public String getExtenderSceneJson() {
        return extenderSceneJson;
    }

    public void setExtenderSceneJson(final String extenderSceneJson) {
        this.extenderSceneJson = extenderSceneJson;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(final String theme) {
        this.theme = theme;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(final String locale) {
        this.locale = locale;
    }

    public boolean isReadonly() {
        return readonly;
    }

    public void setReadonly(final boolean readonly) {
        this.readonly = readonly;
    }

    public boolean isZenMode() {
        return zenMode;
    }

    public void setZenMode(final boolean zenMode) {
        this.zenMode = zenMode;
    }

    public boolean isGridMode() {
        return gridMode;
    }

    public void setGridMode(final boolean gridMode) {
        this.gridMode = gridMode;
    }

    public int getChangeCount() {
        return changeCount;
    }

    public List<String> getThemes() {
        return themes;
    }

    public List<String> getLocales() {
        return locales;
    }
}
