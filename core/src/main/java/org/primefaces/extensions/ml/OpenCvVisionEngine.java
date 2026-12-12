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

import static org.bytedeco.opencv.global.opencv_core.CV_64F;
import static org.bytedeco.opencv.global.opencv_core.meanStdDev;
import static org.bytedeco.opencv.global.opencv_imgcodecs.IMREAD_COLOR;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imdecode;
import static org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY;
import static org.bytedeco.opencv.global.opencv_imgproc.GaussianBlur;
import static org.bytedeco.opencv.global.opencv_imgproc.INTER_AREA;
import static org.bytedeco.opencv.global.opencv_imgproc.Laplacian;
import static org.bytedeco.opencv.global.opencv_imgproc.createCLAHE;
import static org.bytedeco.opencv.global.opencv_imgproc.cvtColor;
import static org.bytedeco.opencv.global.opencv_imgproc.equalizeHist;
import static org.bytedeco.opencv.global.opencv_imgproc.resize;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.bytedeco.javacpp.PointerScope;
import org.bytedeco.javacpp.indexer.DoubleIndexer;
import org.bytedeco.javacpp.indexer.FloatIndexer;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_core.RectVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_imgproc.CLAHE;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;
import org.bytedeco.opencv.opencv_objdetect.FaceDetectorYN;
import org.bytedeco.opencv.opencv_objdetect.FaceRecognizerSF;

/**
 * Optional Bytedeco OpenCV {@link VisionEngine} supporting zero-model CLAHE/LBPH matching, {@link CascadeClassifier} detection, and ONNX-backed
 * {@link FaceDetectorYN} + {@link FaceRecognizerSF}.
 *
 * @since 17.0.0
 */
public class OpenCvVisionEngine implements VisionEngine {

    public static final String FACE_MODEL_SFACE = "opencv-sface";
    public static final String FACE_MODEL_LBPH = "opencv-lbph";
    public static final double SFACE_COSINE_THRESHOLD = 0.363d;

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
        this.cascadeClassifier = createCascade(this.config);
    }

    @Override
    public String getName() {
        final String ver = OpenCvRuntime.getVersion();
        final String mode = faceRecognizer != null ? "SFace" : (cascadeClassifier != null ? "Cascade+LBPH" : "LBPH");
        return ver != null ? "OpenCV " + ver + " (" + mode + ")" : "OpenCV (" + mode + ")";
    }

    @Override
    public String getFaceModelId() {
        return faceRecognizer != null ? FACE_MODEL_SFACE : FACE_MODEL_LBPH;
    }

    @Override
    public double getRecommendedFaceThreshold() {
        return faceRecognizer != null ? SFACE_COSINE_THRESHOLD : VisionMath.DEFAULT_LBPH_THRESHOLD;
    }

    @Override
    public ImageQuality assessQuality(final byte[] imageBytes) {
        try (PointerScope scope = new PointerScope()) {
            final Mat bgr = decodeBgr(imageBytes);
            return computeQuality(bgr);
        }
    }

    @Override
    public List<Detection> detectFaces(final byte[] imageBytes) {
        try (PointerScope scope = new PointerScope()) {
            final Mat bgr = decodeBgr(imageBytes);
            return detectFacesInternal(bgr);
        }
    }

    @Override
    public FaceAnalysis analyzeFace(final byte[] imageBytes) {
        try (PointerScope scope = new PointerScope()) {
            final Mat bgr = decodeBgr(imageBytes);
            final ImageQuality quality = computeQuality(bgr);

            if (faceDetector != null && faceRecognizer != null) {
                return analyzeWithSface(bgr, quality);
            }

            final List<Detection> faces = detectFacesInternal(bgr);
            if (faces.isEmpty()) {
                return new FaceAnalysis(quality, faces, null, null);
            }

            final Detection primary = faces.get(0);
            final float[] vector = extractLbphDescriptor(bgr, primary.getBounds());
            return new FaceAnalysis(quality, faces, primary, new Embedding(vector, FACE_MODEL_LBPH));
        }
    }

    private ImageQuality computeQuality(final Mat bgr) {
        final Mat gray = new Mat();
        cvtColor(bgr, gray, COLOR_BGR2GRAY);

        final Mat meanMat = new Mat();
        final Mat stdMat = new Mat();
        meanStdDev(gray, meanMat, stdMat);

        final DoubleIndexer meanIdx = meanMat.createIndexer();
        final DoubleIndexer stdIdx = stdMat.createIndexer();
        final double brightness = meanIdx.get(0);
        final double contrast = stdIdx.get(0);
        meanIdx.release();
        stdIdx.release();

        final Mat lap = new Mat();
        Laplacian(gray, lap, CV_64F);
        final Mat lapMean = new Mat();
        final Mat lapStd = new Mat();
        meanStdDev(lap, lapMean, lapStd);

        final DoubleIndexer lapStdIdx = lapStd.createIndexer();
        final double stdVal = lapStdIdx.get(0);
        lapStdIdx.release();

        return VisionMath.buildQuality(stdVal * stdVal, brightness, contrast, config.getMinSharpness());
    }

    private FaceAnalysis analyzeWithSface(final Mat bgr, final ImageQuality quality) {
        final Mat detected = new Mat();
        final Mat aligned = new Mat();
        final Mat feature = new Mat();
        final List<Detection> faces;
        final int bestIdx;

        synchronized (modelLock) {
            faceDetector.setInputSize(new Size(bgr.cols(), bgr.rows()));
            faceDetector.detect(bgr, detected);
            if (detected.empty() || detected.rows() == 0) {
                return new FaceAnalysis(quality, Collections.emptyList(), null, null);
            }
            faces = readYuNetDetections(detected, bgr.cols(), bgr.rows());
            bestIdx = selectBestYuNetRow(detected, bgr.cols(), bgr.rows());
            final Mat bestRow = detected.row(bestIdx);
            faceRecognizer.alignCrop(bgr, bestRow, aligned);
            faceRecognizer.feature(aligned, feature);
        }

        final Detection primary = readYuNetDetection(detected, bestIdx, bgr.cols(), bgr.rows());
        final int dims = (int) feature.total();
        final float[] descriptor = new float[dims];
        final FloatIndexer featIdx = feature.createIndexer();
        for (int i = 0; i < dims; i++) {
            descriptor[i] = featIdx.get(0, i);
        }
        featIdx.release();
        VisionMath.l2Normalize(descriptor);

        sortByAreaDescending(faces);
        return new FaceAnalysis(quality, faces, primary, new Embedding(descriptor, FACE_MODEL_SFACE));
    }

    private List<Detection> detectFacesInternal(final Mat bgr) {
        if (faceDetector != null) {
            return detectWithYuNet(bgr);
        }
        if (cascadeClassifier != null) {
            return detectWithCascade(bgr);
        }
        return detectHeuristic(bgr);
    }

    private List<Detection> detectWithYuNet(final Mat bgr) {
        final Mat detected = new Mat();
        synchronized (modelLock) {
            faceDetector.setInputSize(new Size(bgr.cols(), bgr.rows()));
            faceDetector.detect(bgr, detected);
        }
        if (detected.empty() || detected.rows() == 0) {
            return Collections.emptyList();
        }
        final List<Detection> detections = readYuNetDetections(detected, bgr.cols(), bgr.rows());
        sortByAreaDescending(detections);
        return detections;
    }

    private List<Detection> detectWithCascade(final Mat bgr) {
        final Mat gray = new Mat();
        cvtColor(bgr, gray, COLOR_BGR2GRAY);
        equalizeHist(gray, gray);

        final RectVector rects = new RectVector();
        final Size minSize = new Size(config.getMinFaceSize(), config.getMinFaceSize());
        synchronized (modelLock) {
            cascadeClassifier.detectMultiScale(gray, rects, 1.1d, 4, 0, minSize, new Size());
        }

        final long count = rects.size();
        if (count == 0) {
            return Collections.emptyList();
        }
        final List<Detection> detections = new ArrayList<>((int) count);
        for (long i = 0; i < count; i++) {
            final Rect r = rects.get(i);
            if (r.width() > 0 && r.height() > 0) {
                detections.add(new Detection(Detection.LABEL_FACE,
                            new BoundingBox(r.x(), r.y(), r.width(), r.height()), 0.90d));
            }
        }
        sortByAreaDescending(detections);
        return detections;
    }

    private List<Detection> detectHeuristic(final Mat bgr) {
        final Mat contiguous = bgr.isContinuous() ? bgr : bgr.clone();
        final int width = contiguous.cols();
        final int height = contiguous.rows();
        final byte[] raw = new byte[width * height * 3];
        contiguous.data().get(raw);

        final int[] argb = new int[width * height];
        for (int i = 0, p = 0; i < argb.length; i++, p += 3) {
            final int b = raw[p] & 0xFF;
            final int g = raw[p + 1] & 0xFF;
            final int r = raw[p + 2] & 0xFF;
            argb[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        return VisionMath.locateHeuristicFace(argb, width, height, config.getMinFaceSize());
    }

    private float[] extractLbphDescriptor(final Mat bgr, final BoundingBox box) {
        final int x = Math.max(0, Math.min(bgr.cols() - 1, box.getX()));
        final int y = Math.max(0, Math.min(bgr.rows() - 1, box.getY()));
        final int w = Math.max(1, Math.min(bgr.cols() - x, box.getWidth()));
        final int h = Math.max(1, Math.min(bgr.rows() - y, box.getHeight()));

        final Mat roi = new Mat(bgr, new Rect(x, y, w, h));
        final Mat gray = new Mat();
        final Mat resized = new Mat();
        final Mat equalized = new Mat();
        final Mat blurred = new Mat();

        cvtColor(roi, gray, COLOR_BGR2GRAY);
        resize(gray, resized, new Size(VisionMath.PATCH_SIZE, VisionMath.PATCH_SIZE), 0.0d, 0.0d, INTER_AREA);
        final CLAHE clahe = createCLAHE(2.0d, new Size(4, 4));
        clahe.apply(resized, equalized);
        GaussianBlur(equalized, blurred, new Size(3, 3), 0.0d);

        final Mat contiguous = blurred.isContinuous() ? blurred : blurred.clone();
        final byte[] patch = new byte[VisionMath.PATCH_SIZE * VisionMath.PATCH_SIZE];
        contiguous.data().get(patch);
        return VisionMath.extractDescriptor(patch);
    }

    private Mat decodeBgr(final byte[] imageBytes) {
        VisionImage.readAndValidateDimensions(imageBytes, config.getMaxImageDimension(), config.getMaxImagePixels());
        final Mat buf = new Mat(imageBytes);
        final Mat decoded = imdecode(buf, IMREAD_COLOR);
        if (decoded == null || decoded.empty()) {
            throw new MlException(MlException.ErrorCode.INVALID_IMAGE, "OpenCV could not decode image");
        }
        VisionImage.checkDimensionBounds(decoded.cols(), decoded.rows(),
                    config.getMaxImageDimension(), config.getMaxImagePixels());
        return decoded;
    }

    private static FaceDetectorYN createDetector(final VisionEngineConfig config) {
        final String path = config.getDetectorModelPath();
        if (path == null) {
            return null;
        }
        validateModelFile(path, "FaceDetectorYN");
        try {
            return FaceDetectorYN.create(path, "", new Size(320, 320),
                        config.getDetectionScoreThreshold(), config.getDetectionNmsThreshold(), 5000, 0, 0);
        }
        catch (final RuntimeException | LinkageError e) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                        "Failed to initialize FaceDetectorYN model: " + path, e);
        }
    }

    private static FaceRecognizerSF createRecognizer(final VisionEngineConfig config) {
        final String path = config.getRecognizerModelPath();
        if (path == null) {
            return null;
        }
        validateModelFile(path, "FaceRecognizerSF");
        try {
            return FaceRecognizerSF.create(path, "");
        }
        catch (final RuntimeException | LinkageError e) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                        "Failed to initialize FaceRecognizerSF model: " + path, e);
        }
    }

    private static CascadeClassifier createCascade(final VisionEngineConfig config) {
        final String path = config.getCascadeModelPath();
        if (path == null) {
            return null;
        }
        validateModelFile(path, "CascadeClassifier");
        try {
            final CascadeClassifier classifier = new CascadeClassifier(path);
            if (classifier.empty()) {
                throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                            "Failed to load OpenCV cascade classifier: " + path);
            }
            return classifier;
        }
        catch (final RuntimeException | LinkageError e) {
            if (e instanceof MlException ml) {
                throw ml;
            }
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                        "Failed to load OpenCV cascade classifier: " + path, e);
        }
    }

    private static void validateModelFile(final String path, final String modelType) {
        if (!Files.isRegularFile(Path.of(path))) {
            throw new MlException(MlException.ErrorCode.MODEL_LOAD_ERROR,
                        modelType + " model file does not exist: " + path);
        }
    }

    private static List<Detection> readYuNetDetections(final Mat detected, final int imgW, final int imgH) {
        final List<Detection> list = new ArrayList<>(detected.rows());
        final FloatIndexer idx = detected.createIndexer();
        try {
            for (int row = 0; row < detected.rows(); row++) {
                final Detection d = readYuNetRow(idx, detected.cols(), row, imgW, imgH);
                if (d != null) {
                    list.add(d);
                }
            }
        }
        finally {
            idx.release();
        }
        return list;
    }

    private static Detection readYuNetDetection(final Mat detected, final int row, final int imgW, final int imgH) {
        final FloatIndexer idx = detected.createIndexer();
        try {
            return readYuNetRow(idx, detected.cols(), row, imgW, imgH);
        }
        finally {
            idx.release();
        }
    }

    private static Detection readYuNetRow(final FloatIndexer idx, final int cols, final int row, final int imgW, final int imgH) {
        final int x = Math.max(0, Math.round(idx.get(row, 0)));
        final int y = Math.max(0, Math.round(idx.get(row, 1)));
        final int w = Math.min(imgW - x, Math.round(idx.get(row, 2)));
        final int h = Math.min(imgH - y, Math.round(idx.get(row, 3)));
        if (w <= 0 || h <= 0) {
            return null;
        }
        final double conf = cols > 14 ? idx.get(row, 14) : 0.90d;
        return new Detection(Detection.LABEL_FACE, new BoundingBox(x, y, w, h), conf);
    }

    private static int selectBestYuNetRow(final Mat detected, final int imgW, final int imgH) {
        int bestIdx = 0;
        double bestMetric = -1.0d;
        final FloatIndexer idx = detected.createIndexer();
        try {
            for (int row = 0; row < detected.rows(); row++) {
                final Detection d = readYuNetRow(idx, detected.cols(), row, imgW, imgH);
                if (d != null) {
                    final double metric = d.getConfidence() * Math.sqrt(d.getBounds().getArea());
                    if (metric > bestMetric) {
                        bestMetric = metric;
                        bestIdx = row;
                    }
                }
            }
        }
        finally {
            idx.release();
        }
        return bestIdx;
    }

    private static void sortByAreaDescending(final List<Detection> detections) {
        detections.sort((a, b) -> Integer.compare(b.getBounds().getArea(), a.getBounds().getArea()));
    }
}
