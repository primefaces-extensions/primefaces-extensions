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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfInt;
import org.opencv.core.MatOfRect;
import org.opencv.core.Rect;
import org.opencv.core.Size;
import org.opencv.face.LBPHFaceRecognizer;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.CLAHE;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.opencv.objdetect.FaceDetectorYN;
import org.opencv.objdetect.FaceRecognizerSF;

/**
 * OpenCV-backed {@link VisionEngine} supporting bundled {@link CascadeClassifier} + {@link LBPHFaceRecognizer} and ONNX-backed {@link FaceDetectorYN} +
 * {@link FaceRecognizerSF}.
 *
 * @since 17.0.0
 */
public class OpenCvVisionEngine implements VisionEngine {

    public static final String FACE_MODEL_SFACE = "opencv-sface";
    public static final String FACE_MODEL_LBPH = "opencv-lbph";
    public static final double SFACE_COSINE_THRESHOLD = 0.363d;
    public static final double LBPH_COSINE_THRESHOLD = 0.80d;

    private static final int LBPH_FACE_SIZE = 160;
    private static final double MIN_BRIGHTNESS = 30.0d;
    private static final double MAX_BRIGHTNESS = 235.0d;
    private static final double MIN_CONTRAST = 12.0d;

    private final VisionEngineConfig config;
    private final FaceDetectorYN faceDetector;
    private final FaceRecognizerSF faceRecognizer;
    private final CascadeClassifier cascadeClassifier;
    private final Object modelLock = new Object();

    public OpenCvVisionEngine() {
        this(VisionEngineConfig.defaults());
    }

    public OpenCvVisionEngine(final VisionEngineConfig config) {
        if (!OpenCvRuntime.isAvailable()) {
            throw new MlException(MlException.ErrorCode.ENGINE_UNAVAILABLE,
                        "OpenCV native libraries are not available on the classpath");
        }
        this.config = config != null ? config : VisionEngineConfig.defaults();

        if (this.config.getRecognizerModelPath() != null && this.config.getDetectorModelPath() == null) {
            throw new IllegalArgumentException("recognizerModelPath requires detectorModelPath for facial landmark alignment");
        }

        this.faceDetector = createDetector(this.config);
        this.faceRecognizer = createRecognizer(this.config);
        this.cascadeClassifier = this.faceDetector == null ? createCascade(this.config) : null;
    }

    @Override
    public String getName() {
        final String ver = OpenCvRuntime.getVersion();
        final String pipeline;
        if (faceRecognizer != null) {
            pipeline = "YuNet+SFace";
        }
        else if (faceDetector != null) {
            pipeline = "YuNet+LBPH";
        }
        else {
            pipeline = "Cascade+LBPH";
        }
        return ver != null ? "OpenCV " + ver + " (" + pipeline + ")" : "OpenCV (" + pipeline + ")";
    }

    @Override
    public String getFaceModelId() {
        return faceRecognizer != null ? FACE_MODEL_SFACE : FACE_MODEL_LBPH;
    }

    @Override
    public double getRecommendedFaceThreshold() {
        return faceRecognizer != null ? SFACE_COSINE_THRESHOLD : LBPH_COSINE_THRESHOLD;
    }

    @Override
    public ImageQuality assessQuality(final byte[] imageBytes) {
        final Mat bgr = decodeBgr(imageBytes);
        try {
            return computeQuality(bgr);
        }
        finally {
            bgr.release();
        }
    }

    @Override
    public List<Detection> detectFaces(final byte[] imageBytes) {
        final Mat bgr = decodeBgr(imageBytes);
        try {
            return detectFacesInMat(bgr);
        }
        finally {
            bgr.release();
        }
    }

    @Override
    public FaceAnalysis analyzeFace(final byte[] imageBytes) {
        final Mat bgr = decodeBgr(imageBytes);
        try {
            final ImageQuality quality = computeQuality(bgr);

            if (faceDetector != null && faceRecognizer != null) {
                return analyzeWithSface(bgr, quality);
            }

            final List<Detection> faces = detectFacesInMat(bgr);
            if (faces.isEmpty()) {
                return new FaceAnalysis(quality, faces, null, null);
            }

            final Detection primary = faces.get(0);
            final Embedding embedding = extractLbphEmbedding(bgr, primary.getBounds());
            return new FaceAnalysis(quality, faces, primary, embedding);
        }
        finally {
            bgr.release();
        }
    }

    private FaceAnalysis analyzeWithSface(final Mat bgr, final ImageQuality quality) {
        final Mat rawFaces = new Mat();
        final Mat aligned = new Mat();
        final Mat feature = new Mat();
        try {
            final List<Detection> detections;
            synchronized (modelLock) {
                faceDetector.setInputSize(new Size(bgr.cols(), bgr.rows()));
                faceDetector.detect(bgr, rawFaces);
                detections = parseYuNetDetections(rawFaces, bgr.cols(), bgr.rows());
                if (detections.isEmpty()) {
                    return new FaceAnalysis(quality, detections, null, null);
                }
                final Mat bestRow = rawFaces.row(firstAcceptedYuNetRow(rawFaces, bgr.cols(), bgr.rows()));
                try {
                    faceRecognizer.alignCrop(bgr, bestRow, aligned);
                    faceRecognizer.feature(aligned, feature);
                }
                finally {
                    bestRow.release();
                }
            }
            final float[] vector = new float[(int) feature.total()];
            feature.get(0, 0, vector);
            return new FaceAnalysis(quality, detections, detections.get(0), new Embedding(vector, FACE_MODEL_SFACE));
        }
        finally {
            rawFaces.release();
            aligned.release();
            feature.release();
        }
    }

    private List<Detection> detectFacesInMat(final Mat bgr) {
        if (faceDetector != null) {
            final Mat rawFaces = new Mat();
            try {
                synchronized (modelLock) {
                    faceDetector.setInputSize(new Size(bgr.cols(), bgr.rows()));
                    faceDetector.detect(bgr, rawFaces);
                    return parseYuNetDetections(rawFaces, bgr.cols(), bgr.rows());
                }
            }
            finally {
                rawFaces.release();
            }
        }
        return detectWithCascade(bgr);
    }

    private List<Detection> detectWithCascade(final Mat bgr) {
        final Mat gray = new Mat();
        final Mat equalized = new Mat();
        final MatOfRect rects = new MatOfRect();
        try {
            Imgproc.cvtColor(bgr, gray, Imgproc.COLOR_BGR2GRAY);
            Imgproc.equalizeHist(gray, equalized);

            final int minSize = Math.max(16, config.getMinFaceSize());
            synchronized (modelLock) {
                cascadeClassifier.detectMultiScale(equalized, rects, 1.1d, 4, 0,
                            new Size(minSize, minSize), new Size());
            }

            final Rect[] found = rects.toArray();
            if (found.length == 0) {
                return Collections.emptyList();
            }

            final List<Detection> detections = new ArrayList<>(found.length);
            for (int i = 0; i < found.length; i++) {
                final Rect r = found[i];
                detections.add(new Detection(Detection.LABEL_FACE,
                            new BoundingBox(r.x, r.y, r.width, r.height), 0.90d));
            }
            detections.sort((a, b) -> Integer.compare(b.getBounds().getArea(), a.getBounds().getArea()));
            return detections;
        }
        finally {
            gray.release();
            equalized.release();
            rects.release();
        }
    }

    private List<Detection> parseYuNetDetections(final Mat rawFaces, final int imgWidth, final int imgHeight) {
        if (rawFaces == null || rawFaces.empty() || rawFaces.rows() == 0 || rawFaces.cols() < 15) {
            return Collections.emptyList();
        }

        final int count = rawFaces.rows();
        final List<Detection> detections = new ArrayList<>(count);
        final float[] row = new float[rawFaces.cols()];
        for (int i = 0; i < count; i++) {
            rawFaces.get(i, 0, row);
            final Detection detection = toYuNetDetection(row, imgWidth, imgHeight);
            if (detection != null) {
                detections.add(detection);
            }
        }
        return detections;
    }

    private int firstAcceptedYuNetRow(final Mat rawFaces, final int imgWidth, final int imgHeight) {
        final float[] row = new float[rawFaces.cols()];
        for (int i = 0; i < rawFaces.rows(); i++) {
            rawFaces.get(i, 0, row);
            if (toYuNetDetection(row, imgWidth, imgHeight) != null) {
                return i;
            }
        }
        throw new IllegalStateException("No accepted YuNet detection row");
    }

    private Detection toYuNetDetection(final float[] row, final int imgWidth, final int imgHeight) {
        final int x = clampInt(Math.round(row[0]), 0, imgWidth - 1);
        final int y = clampInt(Math.round(row[1]), 0, imgHeight - 1);
        final int w = clampInt(Math.round(row[2]), 1, imgWidth - x);
        final int h = clampInt(Math.round(row[3]), 1, imgHeight - y);
        if (w < config.getMinFaceSize() || h < config.getMinFaceSize()) {
            return null;
        }
        return new Detection(Detection.LABEL_FACE, new BoundingBox(x, y, w, h), row[14]);
    }

    private Embedding extractLbphEmbedding(final Mat bgr, final BoundingBox bounds) {
        final int x = clampInt(bounds.getX(), 0, bgr.cols() - 1);
        final int y = clampInt(bounds.getY(), 0, bgr.rows() - 1);
        final int w = clampInt(bounds.getWidth(), 1, bgr.cols() - x);
        final int h = clampInt(bounds.getHeight(), 1, bgr.rows() - y);

        final Mat roi = new Mat(bgr, new Rect(x, y, w, h));
        final Mat gray = new Mat();
        final Mat resized = new Mat();
        final Mat normalized = new Mat();
        final MatOfInt labels = new MatOfInt(0);
        try {
            Imgproc.cvtColor(roi, gray, Imgproc.COLOR_BGR2GRAY);
            Imgproc.resize(gray, resized, new Size(LBPH_FACE_SIZE, LBPH_FACE_SIZE), 0.0d, 0.0d, Imgproc.INTER_AREA);
            final CLAHE clahe = Imgproc.createCLAHE(2.0d, new Size(8, 8));
            clahe.apply(resized, normalized);

            final LBPHFaceRecognizer lbph = LBPHFaceRecognizer.create(1, 8, 8, 8);
            lbph.train(Collections.singletonList(normalized), labels);
            final List<Mat> histograms = lbph.getHistograms();
            if (histograms.isEmpty()) {
                throw new MlException(MlException.ErrorCode.NO_DETECTION, "OpenCV LBPH produced no histogram");
            }
            final Mat hist = histograms.get(0);
            try {
                final float[] vector = new float[(int) hist.total()];
                hist.get(0, 0, vector);
                return new Embedding(vector, FACE_MODEL_LBPH);
            }
            finally {
                for (int i = 0; i < histograms.size(); i++) {
                    histograms.get(i).release();
                }
            }
        }
        finally {
            roi.release();
            gray.release();
            resized.release();
            normalized.release();
            labels.release();
        }
    }

    private ImageQuality computeQuality(final Mat bgr) {
        final Mat gray = new Mat();
        final Mat lap = new Mat();
        final MatOfDouble grayMean = new MatOfDouble();
        final MatOfDouble grayStd = new MatOfDouble();
        final MatOfDouble lapMean = new MatOfDouble();
        final MatOfDouble lapStd = new MatOfDouble();
        try {
            Imgproc.cvtColor(bgr, gray, Imgproc.COLOR_BGR2GRAY);
            Core.meanStdDev(gray, grayMean, grayStd);
            Imgproc.Laplacian(gray, lap, CvType.CV_64F);
            Core.meanStdDev(lap, lapMean, lapStd);

            final double brightness = grayMean.get(0, 0)[0];
            final double contrast = grayStd.get(0, 0)[0];
            final double lapSigma = lapStd.get(0, 0)[0];
            final double sharpness = lapSigma * lapSigma;

            final String status;
            final boolean acceptable;
            if (brightness < MIN_BRIGHTNESS) {
                status = ImageQuality.STATUS_TOO_DARK;
                acceptable = false;
            }
            else if (brightness > MAX_BRIGHTNESS) {
                status = ImageQuality.STATUS_TOO_BRIGHT;
                acceptable = false;
            }
            else if (contrast < MIN_CONTRAST) {
                status = ImageQuality.STATUS_LOW_CONTRAST;
                acceptable = false;
            }
            else if (sharpness < config.getMinSharpness()) {
                status = ImageQuality.STATUS_BLURRY;
                acceptable = false;
            }
            else {
                status = ImageQuality.STATUS_OK;
                acceptable = true;
            }
            return new ImageQuality(sharpness, brightness, contrast, acceptable, status);
        }
        finally {
            gray.release();
            lap.release();
            grayMean.release();
            grayStd.release();
            lapMean.release();
            lapStd.release();
        }
    }

    private Mat decodeBgr(final byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "Image data must not be empty");
        }
        validateHeaderDimensions(imageBytes);

        final MatOfByte encoded = new MatOfByte(imageBytes);
        try {
            final Mat bgr = Imgcodecs.imdecode(encoded, Imgcodecs.IMREAD_COLOR);
            if (bgr == null || bgr.empty()) {
                if (bgr != null) {
                    bgr.release();
                }
                throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "OpenCV could not decode image bytes");
            }
            final int width = bgr.cols();
            final int height = bgr.rows();
            if (width > config.getMaxImageDimension() || height > config.getMaxImageDimension()
                        || (long) width * height > config.getMaxImagePixels()) {
                bgr.release();
                throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                            "Image dimensions exceed configured limits: " + width + "x" + height);
            }
            return bgr;
        }
        finally {
            encoded.release();
        }
    }

    private void validateHeaderDimensions(final byte[] imageBytes) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(imageBytes))) {
            if (iis == null) {
                return;
            }
            final Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                return;
            }
            final ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                final int width = reader.getWidth(0);
                final int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                            || width > config.getMaxImageDimension()
                            || height > config.getMaxImageDimension()
                            || (long) width * height > config.getMaxImagePixels()) {
                    throw new MlException(MlException.ErrorCode.INVALID_IMAGE,
                                "Image dimensions exceed configured limits: " + width + "x" + height);
                }
            }
            finally {
                reader.dispose();
            }
        }
        catch (final IOException ignored) {
            return;
        }
    }

    private static FaceDetectorYN createDetector(final VisionEngineConfig cfg) {
        final String path = cfg.getDetectorModelPath();
        if (path == null) {
            return null;
        }
        if (!Files.isRegularFile(Path.of(path))) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "FaceDetectorYN model not found: " + path);
        }
        try {
            return FaceDetectorYN.create(path, "", new Size(320, 320),
                        cfg.getDetectionScoreThreshold(), cfg.getDetectionNmsThreshold(), 5000, 0, 0);
        }
        catch (final RuntimeException | LinkageError e) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "Failed to load FaceDetectorYN model: " + path, e);
        }
    }

    private static FaceRecognizerSF createRecognizer(final VisionEngineConfig cfg) {
        final String path = cfg.getRecognizerModelPath();
        if (path == null) {
            return null;
        }
        if (!Files.isRegularFile(Path.of(path))) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "FaceRecognizerSF model not found: " + path);
        }
        try {
            return FaceRecognizerSF.create(path, "", 0, 0);
        }
        catch (final RuntimeException | LinkageError e) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "Failed to load FaceRecognizerSF model: " + path, e);
        }
    }

    private static CascadeClassifier createCascade(final VisionEngineConfig cfg) {
        final String path = cfg.getCascadeModelPath() != null
                    ? cfg.getCascadeModelPath()
                    : OpenCvRuntime.resolveBundledHaarCascade();
        if (path == null || !Files.isRegularFile(Path.of(path))) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                        "OpenCV Haar cascade classifier not found" + (path != null ? ": " + path : ""));
        }
        try {
            final CascadeClassifier classifier = new CascadeClassifier(path);
            if (classifier.empty()) {
                throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "Failed to load CascadeClassifier: " + path);
            }
            return classifier;
        }
        catch (final MlException e) {
            throw e;
        }
        catch (final RuntimeException | LinkageError e) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR, "Failed to load CascadeClassifier: " + path, e);
        }
    }

    private static int clampInt(final int value, final int min, final int max) {
        return Math.max(min, Math.min(max, value));
    }
}
