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
import java.util.Map;

import jakarta.annotation.PostConstruct;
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

@Named
@ViewScoped
public class FaceAuthController implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private transient FaceAuthenticator authenticator;

    private String mode = "enroll";
    private String subjectId = "alice";
    private final Map<String, FaceTemplate> templates = new LinkedHashMap<>();
    private String lastStatus = "NONE";
    private String lastSubject = "";
    private String lastErrorCode = "";
    private int captureCount;

    private String sampleAlice;
    private String sampleAliceBright;
    private String sampleBob;
    private String sampleBlank;

    @PostConstruct
    public void init() {
        sampleAlice = renderSample(true, 0, 0, 0);
        sampleAliceBright = renderSample(true, 16, 2, -1);
        sampleBob = renderSample(false, 0, 0, 0);
        sampleBlank = renderBlank();
    }

    public void onCapture(final FaceAuthEvent event) {
        captureCount++;
        if ("enroll".equals(event.getMode())) {
            try {
                final FaceTemplate template = getAuthenticator().enroll(subjectId, event.getImage());
                templates.put(template.getSubjectId(), template);
                lastStatus = "ENROLLED";
                lastSubject = template.getSubjectId();
                FacesContext.getCurrentInstance().addMessage(null,
                            new FacesMessage(FacesMessage.SEVERITY_INFO, "Enrolled", template.getSubjectId()));
            }
            catch (final MlException e) {
                lastStatus = e.getErrorCode().name();
                lastSubject = "";
            }
        }
        else {
            final FaceAuthResult result = getAuthenticator().identify(event.getImage(), new ArrayList<>(templates.values()));
            if (!result.isFaceDetected()) {
                lastStatus = "NO_FACE";
                lastSubject = "";
            }
            else if (result.isMatched()) {
                lastStatus = "MATCHED";
                lastSubject = result.getSubjectId();
            }
            else {
                lastStatus = "REJECTED";
                lastSubject = "";
            }
        }
    }

    public void onError(final FaceAuthErrorEvent event) {
        lastErrorCode = event.getCode();
    }

    public void switchToVerify() {
        mode = "verify";
        PrimeFaces.current().executeScript("PF('faceAuthWidget').setMode('verify');");
    }

    private FaceAuthenticator getAuthenticator() {
        if (authenticator == null) {
            authenticator = new DefaultFaceAuthenticator(VisionEngines.createDefault());
        }
        return authenticator;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(final String mode) {
        this.mode = mode;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(final String subjectId) {
        this.subjectId = subjectId;
    }

    public int getEnrolledCount() {
        return templates.size();
    }

    public String getLastStatus() {
        return lastStatus;
    }

    public String getLastSubject() {
        return lastSubject;
    }

    public String getLastErrorCode() {
        return lastErrorCode;
    }

    public int getCaptureCount() {
        return captureCount;
    }

    public String getSampleAlice() {
        return sampleAlice;
    }

    public String getSampleAliceBright() {
        return sampleAliceBright;
    }

    public String getSampleBob() {
        return sampleBob;
    }

    public String getSampleBlank() {
        return sampleBlank;
    }

    private static String renderSample(final boolean alice, final int brightnessDelta, final int dx, final int dy) {
        final BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(clampColor(36 + brightnessDelta, 44 + brightnessDelta, 58 + brightnessDelta));
        g.fillRect(0, 0, 240, 240);
        g.translate(dx, dy);

        if (alice) {
            g.setColor(clampColor(62 + brightnessDelta, 38 + brightnessDelta, 28 + brightnessDelta));
            g.fillOval(46, 22, 148, 178);
            g.setColor(clampColor(225 + brightnessDelta, 184 + brightnessDelta, 152 + brightnessDelta));
            g.fillOval(64, 44, 112, 144);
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
            g.setColor(clampColor(210 + brightnessDelta, 185 + brightnessDelta, 175 + brightnessDelta));
            g.fillRect(98, 156, 44, 8);
        }
        g.dispose();
        return toPngDataUri(img);
    }

    private static String renderBlank() {
        final BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 200, 200);
        g.dispose();
        return toPngDataUri(img);
    }

    private static String toPngDataUri(final BufferedImage img) {
        try {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        }
        catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Color clampColor(final int r, final int g, final int b) {
        return new Color(Math.max(0, Math.min(255, r)),
                    Math.max(0, Math.min(255, g)),
                    Math.max(0, Math.min(255, b)));
    }
}
