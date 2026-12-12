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
package org.primefaces.extensions.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.primefaces.extensions.ml.faceauth.DefaultFaceAuthenticator;
import org.primefaces.extensions.ml.faceauth.FaceAuthResult;
import org.primefaces.extensions.ml.faceauth.FaceAuthenticator;
import org.primefaces.extensions.ml.faceauth.FaceTemplate;

class VisionEngineAndFaceAuthTest {

    @Test
    void defaultJavaEngineAndFaceAuthenticatorWorkEndToEnd() throws IOException {
        final VisionEngine engine = new DefaultVisionEngine();
        assertEngineAndAuthenticator(engine);
    }

    @Test
    void factoryAlwaysProvidesWorkingEngine() throws IOException {
        final VisionEngine engine = VisionEngines.createDefault();
        assertNotNull(engine);
        assertEngineAndAuthenticator(engine);
    }

    @Test
    void defaultEngineRejectsOversizedDimensionsAndWebpWithoutPlugin() throws IOException {
        final byte[] alice = renderPortrait(PortraitStyle.ALICE, 0, 0, 0);
        final VisionEngine restricted = new DefaultVisionEngine(
                    VisionEngineConfig.builder().maxImageDimension(128).build());
        final MlException dimEx = assertThrows(MlException.class, () -> restricted.detectFaces(alice));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, dimEx.getErrorCode());

        final byte[] fakeWebp = new byte[] {'R', 'I', 'F', 'F', 0x10, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
        final MlException webpEx = assertThrows(MlException.class, () -> new DefaultVisionEngine().detectFaces(fakeWebp));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, webpEx.getErrorCode());
        assertTrue(webpEx.getMessage().contains("WebP"));
    }

    @Test
    void openCvOptionalEngineLoadsAndOperates() throws IOException {
        Assumptions.assumeTrue(OpenCvRuntime.isAvailable(), "Optional OpenCV native libraries not available on this platform");
        assertNotNull(OpenCvRuntime.getVersion());

        final VisionEngine openCvEngine = VisionEngines.createOpenCv();
        assertTrue(openCvEngine instanceof OpenCvVisionEngine);
        assertEngineAndAuthenticator(openCvEngine);

        final byte[] alice = renderPortrait(PortraitStyle.ALICE, 0, 0, 0);
        final VisionEngine restricted = new OpenCvVisionEngine(
                    VisionEngineConfig.builder().maxImageDimension(128).build());
        final MlException dimEx = assertThrows(MlException.class, () -> restricted.detectFaces(alice));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, dimEx.getErrorCode());
    }

    @Test
    void openCvConfigValidationFailsFast() {
        Assumptions.assumeTrue(OpenCvRuntime.isAvailable(), "Optional OpenCV native libraries not available on this platform");

        final VisionEngineConfig missingDetector = VisionEngineConfig.builder()
                    .recognizerModelPath("/nonexistent/sface.onnx")
                    .build();
        assertThrows(IllegalArgumentException.class, () -> new OpenCvVisionEngine(missingDetector));

        final VisionEngineConfig missingCascade = VisionEngineConfig.builder()
                    .cascadeModelPath("/nonexistent/haarcascade.xml")
                    .build();
        final MlException cascadeEx = assertThrows(MlException.class, () -> new OpenCvVisionEngine(missingCascade));
        assertEquals(MlException.ErrorCode.MODEL_LOAD_ERROR, cascadeEx.getErrorCode());

        final VisionEngineConfig missingYunet = VisionEngineConfig.builder()
                    .detectorModelPath("/nonexistent/yunet.onnx")
                    .build();
        final MlException yunetEx = assertThrows(MlException.class, () -> new OpenCvVisionEngine(missingYunet));
        assertEquals(MlException.ErrorCode.MODEL_LOAD_ERROR, yunetEx.getErrorCode());
    }

    private static void assertEngineAndAuthenticator(final VisionEngine engine) throws IOException {
        final byte[] alice = renderPortrait(PortraitStyle.ALICE, 0, 0, 0);
        final byte[] aliceShifted = renderPortrait(PortraitStyle.ALICE, 18, 2, -1);
        final byte[] bob = renderPortrait(PortraitStyle.BOB, 0, 0, 0);
        final byte[] blank = renderBlankImage();
        final byte[] nonFaceCheckerboard = renderNonFaceCheckerboard();
        final byte[] nonFaceNoise = renderNonFaceNoise();

        final ImageQuality aliceQuality = engine.assessQuality(alice);
        assertTrue(aliceQuality.isAcceptable(), engine.getName() + " should accept sharp portrait");
        assertEquals(ImageQuality.STATUS_OK, aliceQuality.getStatus());

        final ImageQuality blankQuality = engine.assessQuality(blank);
        assertFalse(blankQuality.isAcceptable());

        final List<Detection> detections = engine.detectFaces(alice);
        assertFalse(detections.isEmpty(), engine.getName() + " should detect face");
        assertEquals(Detection.LABEL_FACE, detections.get(0).getLabel());

        assertTrue(engine.detectFaces(nonFaceCheckerboard).isEmpty(),
                    engine.getName() + " should not classify non-face checkerboard as face");
        assertTrue(engine.detectFaces(nonFaceNoise).isEmpty(),
                    engine.getName() + " should not classify random noise as face");

        final FaceAuthenticator auth = new DefaultFaceAuthenticator(engine);
        final FaceTemplate aliceTemplate = auth.enroll("alice", alice);
        final FaceTemplate bobTemplate = auth.enroll("bob", bob);
        assertEquals("alice", aliceTemplate.getSubjectId());
        assertEquals(engine.getFaceModelId(), aliceTemplate.getModelId());
        assertTrue(aliceTemplate.getDimensions() > 0);
        assertNotNull(aliceTemplate.getBounds());

        final FaceAuthResult selfMatch = auth.verify(alice, aliceTemplate);
        assertTrue(selfMatch.isMatched(), engine.getName() + " self-match score=" + selfMatch.getScore());
        assertTrue(selfMatch.getScore() > 0.99d);
        assertNotNull(selfMatch.getQuality());

        final FaceAuthResult perturbedMatch = auth.verify(aliceShifted, aliceTemplate);
        assertTrue(perturbedMatch.isMatched(),
                    engine.getName() + " perturbed match failed: score=" + perturbedMatch.getScore()
                                + " threshold=" + perturbedMatch.getThreshold());

        final FaceAuthResult impostor = auth.verify(bob, aliceTemplate);
        assertFalse(impostor.isMatched(),
                    engine.getName() + " wrongly matched impostor: score=" + impostor.getScore()
                                + " threshold=" + impostor.getThreshold());
        assertTrue(perturbedMatch.getScore() > impostor.getScore() + 0.10d,
                    engine.getName() + " weak separation: same=" + perturbedMatch.getScore()
                                + " diff=" + impostor.getScore());

        final FaceAuthResult identified = auth.identify(aliceShifted, List.of(bobTemplate, aliceTemplate));
        assertTrue(identified.isMatched());
        assertEquals("alice", identified.getSubjectId());

        final FaceAuthResult rejectedIdentify = auth.identify(bob, List.of(aliceTemplate));
        assertFalse(rejectedIdentify.isMatched());
        assertNull(rejectedIdentify.getSubjectId(), "Rejected 1:N identify must not expose nearest enrolled subject");

        final FaceAuthResult noFaceResult = auth.verify(blank, aliceTemplate);
        assertFalse(noFaceResult.isFaceDetected());
        assertFalse(noFaceResult.isMatched());

        final MlException noFaceEnroll = assertThrows(MlException.class, () -> auth.enroll("blank", blank));
        assertEquals(MlException.ErrorCode.NO_DETECTION, noFaceEnroll.getErrorCode());

        final MlException nonFaceEnroll = assertThrows(MlException.class, () -> auth.enroll("checker", nonFaceCheckerboard));
        assertEquals(MlException.ErrorCode.NO_DETECTION, nonFaceEnroll.getErrorCode());

        final MlException corruptEx = assertThrows(MlException.class, () -> engine.detectFaces(new byte[] {1, 2, 3, 4}));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, corruptEx.getErrorCode());

        final FaceTemplate foreign = new FaceTemplate("alice", new Embedding(new float[] {1.0f, 0.0f}, "foreign-model"), null, 0L);
        final FaceAuthResult incompatible = auth.verify(alice, foreign);
        assertFalse(incompatible.isMatched());

        assertThrows(IllegalArgumentException.class, () -> auth.verify(alice, aliceTemplate, 0.0d));
        assertThrows(IllegalArgumentException.class, () -> auth.verify(alice, aliceTemplate, -0.5d));
        assertThrows(IllegalArgumentException.class, () -> auth.verify(alice, aliceTemplate, 1.5d));
        assertThrows(IllegalArgumentException.class, () -> auth.identify(alice, List.of(aliceTemplate), 0.0d));
    }

    private enum PortraitStyle {
        ALICE, BOB
    }

    private static byte[] renderPortrait(final PortraitStyle style, final int brightnessDelta, final int dx, final int dy)
                throws IOException {
        final BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(clampColor(36 + brightnessDelta, 44 + brightnessDelta, 58 + brightnessDelta));
        g.fillRect(0, 0, 240, 240);

        g.translate(dx, dy);
        if (style == PortraitStyle.ALICE) {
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

        return toPng(img);
    }

    private static byte[] renderBlankImage() throws IOException {
        final BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 200, 200);
        g.dispose();
        return toPng(img);
    }

    private static byte[] renderNonFaceCheckerboard() throws IOException {
        final BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        for (int y = 0; y < 200; y += 20) {
            for (int x = 0; x < 200; x += 20) {
                g.setColor(((x / 20 + y / 20) % 2 == 0) ? new Color(20, 90, 180) : new Color(210, 230, 250));
                g.fillRect(x, y, 20, 20);
            }
        }
        g.dispose();
        return toPng(img);
    }

    private static byte[] renderNonFaceNoise() throws IOException {
        final BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        final Random rng = new Random(42L);
        for (int y = 0; y < 200; y++) {
            for (int x = 0; x < 200; x++) {
                final int v = rng.nextInt(256);
                img.setRGB(x, y, (v << 16) | (v << 8) | v);
            }
        }
        return toPng(img);
    }

    private static byte[] toPng(final BufferedImage img) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static Color clampColor(final int r, final int g, final int b) {
        return new Color(Math.max(0, Math.min(255, r)),
                    Math.max(0, Math.min(255, g)),
                    Math.max(0, Math.min(255, b)));
    }
}
