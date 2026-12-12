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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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

import javax.imageio.ImageIO;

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

    private transient FaceAuthenticator authenticator;
    private transient String sampleAliceUri;
    private transient String sampleAliceBrightUri;
    private transient String sampleBobUri;

    private String storeKey;
    private String mode = MODE_ENROLL;
    private String subjectId = "Alice";
    private int thresholdPercent = 65;
    private FaceAuthResult lastResult;
    private int apiCaptureCount;
    private String lastApiSummary;

    @PostConstruct
    public void init() {
        storeKey = "pfeFaceAuthProfiles_" + UUID.randomUUID();
        thresholdPercent = clampThresholdPercent((int) Math.round(getAuthenticator().getRecommendedThreshold() * 100.0d));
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
        try {
            final FaceTemplate template = getAuthenticator().enroll(id, imageBytes);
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
        try {
            final List<FaceTemplate> templates = new ArrayList<>(store.size());
            for (final EnrolledProfile profile : store.values()) {
                templates.add(profile.getTemplate());
            }
            final int effectiveThreshold = clampThresholdPercent(thresholdPercent);
            lastResult = getAuthenticator().identify(imageBytes, templates, effectiveThreshold / 100.0d);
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
        if (authenticator == null) {
            authenticator = new DefaultFaceAuthenticator(VisionEngines.createDefault());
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

    public String getProviderName() {
        return getAuthenticator().getProviderName();
    }

    public boolean isOpenCvActive() {
        return VisionEngines.isOpenCvAvailable();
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
            sampleAliceUri = createSampleDataUri(SampleFace.ALICE, 0, 0, 0);
        }
        return sampleAliceUri;
    }

    public String getSampleAliceBrightUri() {
        if (sampleAliceBrightUri == null) {
            sampleAliceBrightUri = createSampleDataUri(SampleFace.ALICE, 16, 2, -1);
        }
        return sampleAliceBrightUri;
    }

    public String getSampleBobUri() {
        if (sampleBobUri == null) {
            sampleBobUri = createSampleDataUri(SampleFace.BOB, 0, 0, 0);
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

    private enum SampleFace {
        ALICE, BOB
    }

    private static String createSampleDataUri(final SampleFace style, final int brightnessDelta, final int dx, final int dy) {
        final BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(clampColor(36 + brightnessDelta, 44 + brightnessDelta, 58 + brightnessDelta));
        g.fillRect(0, 0, 240, 240);
        g.translate(dx, dy);

        if (style == SampleFace.ALICE) {
            g.setColor(clampColor(62 + brightnessDelta, 38 + brightnessDelta, 28 + brightnessDelta));
            g.fillOval(46, 22, 148, 178);
            g.setColor(clampColor(225 + brightnessDelta, 184 + brightnessDelta, 152 + brightnessDelta));
            g.fillOval(64, 44, 112, 144);
            g.setColor(clampColor(210 + brightnessDelta, 162 + brightnessDelta, 134 + brightnessDelta));
            g.fillOval(76, 120, 20, 14);
            g.fillOval(144, 120, 20, 14);
            g.setColor(clampColor(45 + brightnessDelta, 32 + brightnessDelta, 25 + brightnessDelta));
            g.setStroke(new BasicStroke(3.0f));
            g.drawArc(80, 86, 30, 14, 10, 160);
            g.drawArc(130, 86, 30, 14, 10, 160);
            g.setColor(Color.WHITE);
            g.fillOval(84, 98, 22, 13);
            g.fillOval(134, 98, 22, 13);
            g.setColor(clampColor(35 + brightnessDelta, 55 + brightnessDelta, 90 + brightnessDelta));
            g.fillOval(91, 100, 9, 9);
            g.fillOval(141, 100, 9, 9);
            g.setColor(clampColor(175 + brightnessDelta, 130 + brightnessDelta, 105 + brightnessDelta));
            g.setStroke(new BasicStroke(2.5f));
            g.drawLine(120, 102, 116, 132);
            g.drawLine(116, 132, 125, 134);
            g.setColor(clampColor(175 + brightnessDelta, 68 + brightnessDelta, 75 + brightnessDelta));
            g.setStroke(new BasicStroke(4.0f));
            g.drawArc(96, 138, 48, 24, 200, 140);
        }
        else {
            g.setColor(clampColor(28 + brightnessDelta, 28 + brightnessDelta, 32 + brightnessDelta));
            g.fillRect(62, 26, 116, 46);
            g.setColor(clampColor(198 + brightnessDelta, 154 + brightnessDelta, 124 + brightnessDelta));
            g.fillRoundRect(58, 46, 124, 152, 46, 46);
            g.setColor(clampColor(35 + brightnessDelta, 30 + brightnessDelta, 28 + brightnessDelta));
            g.fillArc(62, 122, 116, 78, 180, 180);
            g.setColor(clampColor(25 + brightnessDelta, 25 + brightnessDelta, 25 + brightnessDelta));
            g.setStroke(new BasicStroke(6.0f));
            g.drawLine(72, 82, 108, 86);
            g.drawLine(132, 86, 168, 82);
            g.setColor(clampColor(20 + brightnessDelta, 20 + brightnessDelta, 24 + brightnessDelta));
            g.setStroke(new BasicStroke(4.0f));
            g.drawRect(74, 92, 38, 24);
            g.drawRect(128, 92, 38, 24);
            g.drawLine(112, 102, 128, 102);
            g.setColor(Color.WHITE);
            g.fillOval(82, 98, 20, 12);
            g.fillOval(138, 98, 20, 12);
            g.setColor(Color.BLACK);
            g.fillOval(89, 100, 7, 7);
            g.fillOval(145, 100, 7, 7);
            g.setColor(clampColor(138 + brightnessDelta, 98 + brightnessDelta, 78 + brightnessDelta));
            g.fillPolygon(new int[] {120, 108, 132}, new int[] {104, 138, 138}, 3);
            g.setColor(clampColor(210 + brightnessDelta, 185 + brightnessDelta, 175 + brightnessDelta));
            g.fillRect(98, 156, 44, 8);
        }
        g.dispose();

        try {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        }
        catch (final IOException e) {
            throw new IllegalStateException("Failed to render showcase sample face", e);
        }
    }

    private static Color clampColor(final int r, final int g, final int b) {
        return new Color(Math.max(0, Math.min(255, r)),
                    Math.max(0, Math.min(255, g)),
                    Math.max(0, Math.min(255, b)));
    }
}
