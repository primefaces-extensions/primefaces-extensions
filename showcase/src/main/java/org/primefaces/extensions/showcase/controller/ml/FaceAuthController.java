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
package org.primefaces.extensions.showcase.controller.ml;

import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import org.primefaces.PrimeFaces;
import org.primefaces.extensions.event.FaceAuthErrorEvent;
import org.primefaces.extensions.event.FaceAuthEvent;
import org.primefaces.extensions.ml.MlException;
import org.primefaces.extensions.ml.VisionEngines;
import org.primefaces.extensions.ml.faceauth.DefaultFaceAuthenticator;
import org.primefaces.extensions.ml.faceauth.FaceAuthResult;
import org.primefaces.extensions.ml.faceauth.FaceAuthenticator;
import org.primefaces.extensions.ml.faceauth.FaceTemplate;

/**
 * Controller for the FaceAuth showcase examples.
 */
@Named
@ViewScoped
public class FaceAuthController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String MODE_ENROLL = "enroll";
    private static final String MODE_VERIFY = "verify";
    private static final int MIN_THRESHOLD_PERCENT = 30;
    private static final int MAX_THRESHOLD_PERCENT = 98;
    private static final int MAX_PROFILES = 20;
    private static final String SAMPLE_BASE_PATH = "/resources/images/faceauth/";

    private transient FaceAuthenticator authenticator;
    private transient boolean authenticatorInitialized;
    private transient String sampleAliceUri;
    private transient String sampleAliceBrightUri;
    private transient String sampleBobUri;

    private String storeKey;
    private String mode = MODE_ENROLL;
    private String subjectId = "Alice";
    private int thresholdPercent = 80;
    private FaceAuthResult lastResult;
    private int apiCaptureCount;
    private String lastApiSummary;

    @PostConstruct
    public void init() {
        storeKey = "pfeFaceAuthProfiles_" + UUID.randomUUID();
        final FaceAuthenticator auth = getAuthenticator();
        if (auth != null) {
            thresholdPercent = clampThresholdPercent((int) Math.round(auth.getRecommendedThreshold() * 100.0d));
        }
    }

    @PreDestroy
    public void destroy() {
        final FacesContext context = FacesContext.getCurrentInstance();
        if (context != null && storeKey != null) {
            context.getExternalContext().getSessionMap().remove(storeKey);
        }
    }

    public void onCapture(final FaceAuthEvent event) {
        if (MODE_ENROLL.equals(event.getMode())) {
            enrollCapture(event.getImage(), event.getDataUri());
        }
        else {
            verifyCapture(event.getImage());
        }
    }

    public void onModeChange() {
        final String safeMode = sanitizeMode(mode);
        mode = safeMode;
        PrimeFaces.current().executeScript("PF('faceAuthBasic').setMode('" + safeMode + "');");
    }

    public void onError(final FaceAuthErrorEvent event) {
        addMessage(FacesMessage.SEVERITY_WARN, "Camera / Capture Error (" + event.getCode() + ")", event.getMessage());
    }

    public void onApiCapture(final FaceAuthEvent event) {
        apiCaptureCount++;
        lastApiSummary = event.getWidth() + "x" + event.getHeight() + " " + event.getContentType()
                    + " (" + event.getImage().length + " bytes, mode=" + event.getMode() + ", source=" + event.getCaptureSource() + ")";
        addMessage(FacesMessage.SEVERITY_INFO, "Captured Frame #" + apiCaptureCount, lastApiSummary);
    }

    public void removeProfile(final String id) {
        getProfileStore().remove(id);
        addMessage(FacesMessage.SEVERITY_INFO, "Removed", "Removed enrolled template for " + id);
    }

    public void clearProfiles() {
        getProfileStore().clear();
        lastResult = null;
        addMessage(FacesMessage.SEVERITY_INFO, "Cleared", "All enrolled templates cleared.");
    }

    private void enrollCapture(final byte[] imageBytes, final String dataUri) {
        final String id = subjectId != null ? subjectId.trim() : "";
        if (id.isEmpty()) {
            addMessage(FacesMessage.SEVERITY_WARN, "Name Required", "Enter a subject name before enrolling.");
            return;
        }
        final Map<String, EnrolledProfile> store = getProfileStore();
        if (!store.containsKey(id) && store.size() >= MAX_PROFILES) {
            addMessage(FacesMessage.SEVERITY_WARN, "Limit Reached", "Clear enrolled templates before adding more.");
            return;
        }
        final FaceAuthenticator auth = getAuthenticator();
        if (auth == null) {
            addMessage(FacesMessage.SEVERITY_WARN, "OpenCV Unavailable",
                        "OpenCV native libraries are not available on this platform.");
            return;
        }
        try {
            final FaceTemplate template = auth.enroll(id, imageBytes);
            store.put(id, new EnrolledProfile(template, dataUri));
            lastResult = null;
            mode = MODE_VERIFY;
            PrimeFaces.current().executeScript("PF('faceAuthBasic').setMode('" + MODE_VERIFY + "');");
            addMessage(FacesMessage.SEVERITY_INFO, "Enrolled " + id,
                        "Template created (" + template.getDimensions() + " dims, model=" + template.getModelId() + ").");
        }
        catch (final MlException e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Enrollment Failed", e.getMessage());
        }
    }

    private void verifyCapture(final byte[] imageBytes) {
        final Map<String, EnrolledProfile> store = getProfileStore();
        if (store.isEmpty()) {
            addMessage(FacesMessage.SEVERITY_WARN, "No Enrolled Users", "Enroll at least one face first.");
            return;
        }
        final FaceAuthenticator auth = getAuthenticator();
        if (auth == null) {
            addMessage(FacesMessage.SEVERITY_WARN, "OpenCV Unavailable",
                        "OpenCV native libraries are not available on this platform.");
            return;
        }
        try {
            final List<FaceTemplate> templates = new ArrayList<>(store.size());
            for (final EnrolledProfile profile : store.values()) {
                templates.add(profile.getTemplate());
            }
            final int effectiveThreshold = clampThresholdPercent(thresholdPercent);
            lastResult = auth.identify(imageBytes, templates, effectiveThreshold / 100.0d);
            if (lastResult.isMatched()) {
                addMessage(FacesMessage.SEVERITY_INFO, "Authenticated: " + lastResult.getSubjectId(),
                            "Similarity " + lastResult.getScorePercent() + "% (threshold " + effectiveThreshold + "%).");
            }
            else {
                addMessage(FacesMessage.SEVERITY_WARN, "Authentication Rejected",
                            lastResult.getMessage() + " (" + lastResult.getScorePercent() + "%).");
            }
        }
        catch (final MlException e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Verification Error", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, EnrolledProfile> getProfileStore() {
        final FacesContext context = FacesContext.getCurrentInstance();
        if (context == null) {
            return new LinkedHashMap<>();
        }
        final Map<String, Object> sessionMap = context.getExternalContext().getSessionMap();
        return (Map<String, EnrolledProfile>) sessionMap.computeIfAbsent(storeKey, k -> new LinkedHashMap<>());
    }

    private FaceAuthenticator getAuthenticator() {
        if (!authenticatorInitialized) {
            authenticatorInitialized = true;
            if (VisionEngines.isOpenCvAvailable()) {
                try {
                    authenticator = new DefaultFaceAuthenticator(VisionEngines.createOpenCv());
                }
                catch (final MlException e) {
                    authenticator = null;
                }
            }
        }
        return authenticator;
    }

    private static String sanitizeMode(final String value) {
        return MODE_ENROLL.equals(value) ? MODE_ENROLL : MODE_VERIFY;
    }

    private static int clampThresholdPercent(final int value) {
        return Math.max(MIN_THRESHOLD_PERCENT, Math.min(MAX_THRESHOLD_PERCENT, value));
    }

    private static void addMessage(final FacesMessage.Severity severity, final String summary, final String detail) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, summary, detail));
    }

    private static String loadSampleDataUri(final String fileName) {
        final FacesContext context = FacesContext.getCurrentInstance();
        if (context == null) {
            return "";
        }
        try (InputStream in = context.getExternalContext().getResourceAsStream(SAMPLE_BASE_PATH + fileName)) {
            if (in == null) {
                throw new IllegalStateException("Missing showcase sample face: " + fileName);
            }
            return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(in.readAllBytes());
        }
        catch (final IOException e) {
            throw new IllegalStateException("Failed to load showcase sample face: " + fileName, e);
        }
    }

    public String getProviderName() {
        final FaceAuthenticator auth = getAuthenticator();
        return auth != null ? auth.getProviderName() : "Unavailable (OpenCV missing)";
    }

    public boolean isOpenCvActive() {
        return getAuthenticator() != null;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(final String mode) {
        this.mode = sanitizeMode(mode);
    }

    public String getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(final String subjectId) {
        this.subjectId = subjectId;
    }

    public int getThresholdPercent() {
        return thresholdPercent;
    }

    public void setThresholdPercent(final int thresholdPercent) {
        this.thresholdPercent = clampThresholdPercent(thresholdPercent);
    }

    public List<EnrolledProfile> getEnrolledProfiles() {
        return new ArrayList<>(getProfileStore().values());
    }

    public FaceAuthResult getLastResult() {
        return lastResult;
    }

    public int getApiCaptureCount() {
        return apiCaptureCount;
    }

    public String getLastApiSummary() {
        return lastApiSummary;
    }

    public String getSampleAliceUri() {
        if (sampleAliceUri == null) {
            sampleAliceUri = loadSampleDataUri("sample-alice.jpg");
        }
        return sampleAliceUri;
    }

    public String getSampleAliceBrightUri() {
        if (sampleAliceBrightUri == null) {
            sampleAliceBrightUri = loadSampleDataUri("sample-alice-bright.jpg");
        }
        return sampleAliceBrightUri;
    }

    public String getSampleBobUri() {
        if (sampleBobUri == null) {
            sampleBobUri = loadSampleDataUri("sample-bob.jpg");
        }
        return sampleBobUri;
    }

    public static final class EnrolledProfile implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private final FaceTemplate template;
        private final String thumbnailUri;

        public EnrolledProfile(final FaceTemplate template, final String thumbnailUri) {
            this.template = template;
            this.thumbnailUri = thumbnailUri;
        }

        public FaceTemplate getTemplate() {
            return template;
        }

        public String getSubjectId() {
            return template.getSubjectId();
        }

        public String getModelId() {
            return template.getModelId();
        }

        public String getThumbnailUri() {
            return thumbnailUri;
        }
    }
}
