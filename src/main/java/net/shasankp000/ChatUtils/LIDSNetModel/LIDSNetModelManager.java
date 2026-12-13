package net.shasankp000.ChatUtils.LIDSNetModel;

import ai.djl.MalformedModelException;
import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.modality.Classifications;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;


public class LIDSNetModelManager {

    private static volatile LIDSNetModelManager instance;
    // Single exclusive lock: DJL Predictor is not thread-safe.
    private final ReentrantLock lock = new ReentrantLock();
    private ZooModel<float[], Classifications> lidsnetModel;
    private Predictor<float[], Classifications> predictor;
    private volatile boolean isModelLoaded = false;
    private volatile boolean isLoadingInProgress = false;
    private static volatile Path modelDir = null;

    private LIDSNetModelManager() {}

    public static LIDSNetModelManager getInstance(Path modelDir) {
        if (instance == null) {
            synchronized (LIDSNetModelManager.class) {
                if (instance == null) {
                    instance = new LIDSNetModelManager();
                }
            }
        }

        LIDSNetModelManager.modelDir = modelDir;

        return instance;
    }

    public static void unloadIfLoaded() {
        LIDSNetModelManager inst = instance;
        if (inst != null && inst.isModelLoaded()) {
            try {
                inst.unloadModel();
            } catch (IOException e) {
                System.err.println("Failed to unload LIDSNet model: " + e.getMessage());
            }
        }
    }

    /**
     * Load the LIDSNet model into memory. Threadsafe and only loads once.
     */
    public void loadModel(List<String> classNames) throws IOException, ModelException, MalformedModelException {
        if (isModelLoaded) return;

        lock.lock();
        try {
            loadModelLocked(classNames);
        } finally {
            lock.unlock();
        }
    }

    private void loadModelLocked(List<String> classNames) throws IOException, ModelException {
        if (isModelLoaded || isLoadingInProgress) return;
        isLoadingInProgress = true;
        ZooModel<float[], Classifications> newModel = null;
        Predictor<float[], Classifications> newPredictor = null;
        try {
            Path torchModelDir = modelDir.resolve("LIDSNet_intent_detect.pt");

            LIDSNetTranslator translator = new LIDSNetTranslator(classNames);

            Criteria<float[], Classifications> criteria = Criteria.builder()
                    .setTypes(float[].class, Classifications.class)
                    .optModelPath(torchModelDir)
                    .optEngine("PyTorch")
                    .optTranslator(translator)
                    .optProgress(new ProgressBar())
                    .build();

            newModel = criteria.loadModel();
            newPredictor = newModel.newPredictor();

            lidsnetModel = newModel;
            predictor = newPredictor;
            isModelLoaded = true;
            System.out.println("LIDSNet model loaded successfully and ready for inference.");

        } catch (IOException | ModelException e) {
            if (newPredictor != null) try { newPredictor.close(); } catch (Exception ignored) {}
            if (newModel != null) try { newModel.close(); } catch (Exception ignored) {}
            throw e;
        } catch (Exception e) {
            if (newPredictor != null) try { newPredictor.close(); } catch (Exception ignored) {}
            if (newModel != null) try { newModel.close(); } catch (Exception ignored) {}
            throw new IOException("Failed to load LIDSNet model", e);
        } finally {
            isLoadingInProgress = false;
        }
    }

    public boolean isModelLoaded() {
        return isModelLoaded;
    }

    public Predictor<float[], Classifications> getPredictor(List<String> classNames) throws IOException, ModelException, MalformedModelException {
        lock.lock();
        try {
            if (!isModelLoaded) {
                loadModelLocked(classNames);
            }
            return predictor;
        } finally {
            lock.unlock();
        }
    }

    public Classifications predict(float[] featureVector, List<String> classNames) throws Exception {
        lock.lock();
        try {
            if (!isModelLoaded) {
                loadModelLocked(classNames);
            }
            return predictor.predict(featureVector);
        } finally {
            lock.unlock();
        }
    }

    // Optional: result wrapper
    public PredictionResult predictWithConfidence(float[] featureVector, List<String> classNames) throws Exception {
        Classifications classifications = predict(featureVector, classNames);
        Classifications.Classification bestResult = classifications.best();
        return new PredictionResult(
                bestResult.getClassName(),
                bestResult.getProbability(),
                classifications
        );
    }

    public void unloadModel() throws IOException {
        lock.lock();
        try {
            if (!isModelLoaded) {
                System.out.println("Model is not loaded.");
                return;
            }
            System.out.println("Unloading LIDSNet model from memory...");
            if (predictor != null) {
                predictor.close();
                predictor = null;
            }
            if (lidsnetModel != null) {
                lidsnetModel.close();
                lidsnetModel = null;
            }
            isModelLoaded = false;
            System.out.println("Model unloaded successfully.");
        } finally {
            lock.unlock();
        }
    }

    // Simple class to hold prediction results with confidence
    public static class PredictionResult {
        private final String className;
        private final double confidence;
        private final Classifications fullClassifications;

        public PredictionResult(String className, double confidence, Classifications fullClassifications) {
            this.className = className;
            this.confidence = confidence;
            this.fullClassifications = fullClassifications;
        }
        public String getClassName() { return className; }
        public double getConfidence() { return confidence; }
        public double getConfidencePercentage() { return confidence * 100.0; }
        public Classifications getFullClassifications() { return fullClassifications; }
        public boolean isHighConfidence(double threshold) { return confidence >= threshold; }
        @Override
        public String toString() {
            return String.format("PredictionResult{class='%s', confidence=%.4f (%.2f%%)}",
                    className, confidence, getConfidencePercentage());
        }
    }
}
