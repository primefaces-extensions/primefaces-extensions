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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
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
    void openCvEngineAndFaceAuthenticatorOperateEndToEnd() throws IOException {
        Assumptions.assumeTrue(OpenCvRuntime.isAvailable(), "Optional OpenCV native libraries not available on this platform");
        assertNotNull(OpenCvRuntime.getVersion());
        // The bytedeco natives for Windows do not bundle the Haar cascades; CI (Linux) runs this test
        Assumptions.assumeTrue(OpenCvRuntime.resolveBundledHaarCascade() != null,
                    "OpenCV Haar cascade not bundled in the natives for this platform");

        final VisionEngine engine = VisionEngines.createOpenCv();
        assertTrue(engine instanceof OpenCvVisionEngine);

        final byte[] alice = loadSample("sample-alice.jpg");
        final byte[] aliceBright = loadSample("sample-alice-bright.jpg");
        final byte[] bob = loadSample("sample-bob.jpg");
        final byte[] blank = renderBlankImage();
        final byte[] nonFaceCheckerboard = renderNonFaceCheckerboard();
        final byte[] nonFaceNoise = renderNonFaceNoise();

        final ImageQuality aliceQuality = engine.assessQuality(alice);
        assertTrue(aliceQuality.isAcceptable(), engine.getName() + " should accept sharp portrait");
        assertEquals(ImageQuality.STATUS_OK, aliceQuality.getStatus());

        final ImageQuality blankQuality = engine.assessQuality(blank);
        assertFalse(blankQuality.isAcceptable());
        assertEquals(64.0d, blankQuality.getBrightness(), 1.0d);
        assertEquals(0.0d, blankQuality.getContrast(), 1.0d);
        assertEquals(0.0d, blankQuality.getSharpness(), 1.0d);
        assertEquals(ImageQuality.STATUS_LOW_CONTRAST, blankQuality.getStatus());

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

        final FaceAuthResult perturbedMatch = auth.verify(aliceBright, aliceTemplate);
        assertTrue(perturbedMatch.isMatched(),
                    engine.getName() + " perturbed match failed: score=" + perturbedMatch.getScore()
                                + " threshold=" + perturbedMatch.getThreshold());

        final FaceAuthResult impostor = auth.verify(bob, aliceTemplate);
        assertFalse(impostor.isMatched(),
                    engine.getName() + " wrongly matched impostor: score=" + impostor.getScore()
                                + " threshold=" + impostor.getThreshold());
        assertTrue(perturbedMatch.getScore() > impostor.getScore() + 0.15d,
                    engine.getName() + " weak separation: same=" + perturbedMatch.getScore()
                                + " diff=" + impostor.getScore());

        final FaceAuthResult identified = auth.identify(aliceBright, List.of(bobTemplate, aliceTemplate));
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

        final VisionEngine restricted = new OpenCvVisionEngine(
                    VisionEngineConfig.builder().maxImageDimension(128).build());
        final MlException dimEx = assertThrows(MlException.class, () -> restricted.detectFaces(alice));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, dimEx.getErrorCode());

        final byte[] oversizedWebp = new byte[] {
                    'R', 'I', 'F', 'F', 22, 0, 0, 0, 'W', 'E', 'B', 'P',
                    'V', 'P', '8', 'X', 10, 0, 0, 0, 0, 0, 0, 0,
                    (byte) 0xFF, 0x01, 0x00, (byte) 0xFF, 0x01, 0x00
        };
        final MlException webpDimEx = assertThrows(MlException.class, () -> restricted.detectFaces(oversizedWebp));
        assertEquals(MlException.ErrorCode.INVALID_IMAGE, webpDimEx.getErrorCode());
        assertTrue(webpDimEx.getMessage().contains("exceed"));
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

    private static byte[] loadSample(final String fileName) throws IOException {
        try (InputStream in = VisionEngineAndFaceAuthTest.class.getResourceAsStream(fileName)) {
            assertNotNull(in, "Missing sample test fixture: " + fileName);
            return in.readAllBytes();
        }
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
        final BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        final Graphics2D g = img.createGraphics();
        final int tile = 24;
        for (int y = 0; y < 240; y += tile) {
            for (int x = 0; x < 240; x += tile) {
                g.setColor(((x / tile) + (y / tile)) % 2 == 0 ? new Color(20, 60, 140) : new Color(230, 235, 240));
                g.fillRect(x, y, tile, tile);
            }
        }
        g.dispose();
        return toPng(img);
    }

    private static byte[] renderNonFaceNoise() throws IOException {
        final BufferedImage img = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        final Random rng = new Random(42L);
        for (int y = 0; y < 240; y++) {
            for (int x = 0; x < 240; x++) {
                final int r = rng.nextInt(120);
                final int g = 100 + rng.nextInt(155);
                final int b = 120 + rng.nextInt(135);
                img.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return toPng(img);
    }

    private static byte[] toPng(final BufferedImage img) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
