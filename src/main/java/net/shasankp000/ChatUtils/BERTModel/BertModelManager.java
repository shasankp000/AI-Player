package net.shasankp000.ChatUtils.BERTModel;

import ai.djl.MalformedModelException;
import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.modality.Classifications;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class BertModelManager {

    private static BertModelManager instance;

    // Single exclusive lock: DJL Predictor is not thread-safe, so load/predict/unload must not overlap.
    private final ReentrantLock lock = new ReentrantLock();

    private ZooModel<String, Classifications> bertModel;
    private Predictor<String, Classifications> predictor;
    private BertTranslator translator;
    private volatile boolean isModelLoaded = false;
    private volatile boolean isLoadingInProgress = false;

    private BertModelManager() {}

    public static BertModelManager getInstance() {
        if (instance == null) {
            synchronized (BertModelManager.class) {
                if (instance == null) {
                    instance = new BertModelManager();
                }
            }
        }
        return instance;
    }

    /**
     * Load the model into memory. This method is thread-safe and will only load once.
     * The model stays in memory until explicitly unloaded.
     */
    public void loadModel() throws IOException, ModelException, MalformedModelException {
        if (isModelLoaded) {
            return;
        }

        lock.lock();
        try {
            loadModelLocked();
        } finally {
            lock.unlock();
        }
    }

    private void loadModelLocked() throws IOException, ModelException {
        if (isModelLoaded || isLoadingInProgress) {
            return;
        }

        isLoadingInProgress = true;
        BertTranslator newTranslator = null;
        ZooModel<String, Classifications> newModel = null;
        Predictor<String, Classifications> newPredictor = null;
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            Path modelDir = configDir.resolve("ai-player/NLPModels");
            Path torchModelDir = modelDir.resolve("distilbert-finetuned-intent-torchscript/");

            newTranslator = new BertTranslator(
                    List.of("ASK_INFORMATION", "GENERAL_CONVERSATION", "REQUEST_ACTION")
            );

            Criteria<String, Classifications> criteria = Criteria.builder()
                    .setTypes(String.class, Classifications.class)
                    .optModelPath(torchModelDir)
                    .optEngine("PyTorch")
                    .optTranslator(newTranslator)
                    .optProgress(new ProgressBar())
                    .build();

            newModel = criteria.loadModel();
            newPredictor = newModel.newPredictor();
            newTranslator.prepare(newModel.getNDManager(), newModel);

            this.translator = newTranslator;
            this.bertModel = newModel;
            this.predictor = newPredictor;
            this.isModelLoaded = true;
            System.out.println("Model loaded successfully and ready for inference.");
        } catch (IOException | ModelException e) {
            closeQuietly(newPredictor, newModel, newTranslator);
            throw e;
        } catch (Exception e) {
            closeQuietly(newPredictor, newModel, newTranslator);
            throw new IOException("Failed to load BERT model", e);
        } finally {
            isLoadingInProgress = false;
        }
    }

    private static void closeQuietly(Predictor<String, Classifications> p,
                                     ZooModel<String, Classifications> m,
                                     BertTranslator t) {
        try { if (p != null) p.close(); } catch (Exception ignored) {}
        try { if (m != null) m.close(); } catch (Exception ignored) {}
        try { if (t != null) t.close(); } catch (Exception ignored) {}
    }

    /**
     * Check if the model is currently loaded in memory
     */
    public boolean isModelLoaded() {
        return isModelLoaded;
    }

    /**
     * Check if model is currently being loaded
     */
    public boolean isLoadingInProgress() {
        return isLoadingInProgress;
    }

    /**
     * Get the predictor for making predictions.
     * Automatically loads the model if not already loaded.
     */
    public Predictor<String, Classifications> getPredictor() throws IOException, ModelException, MalformedModelException {
        lock.lock();
        try {
            if (!isModelLoaded) {
                loadModelLocked();
            }
            return predictor;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Make a prediction using the loaded model
     */
    public Classifications predict(String text) throws Exception {
        lock.lock();
        try {
            if (!isModelLoaded) {
                loadModelLocked();
            }
            return predictor.predict(text);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Make a prediction and return a simple result with class name and confidence
     */
    public PredictionResult predictWithConfidence(String text) throws Exception {
        Classifications classifications = predict(text);
        Classifications.Classification bestResult = classifications.best();

        return new PredictionResult(
                bestResult.getClassName(),
                bestResult.getProbability(),
                classifications
        );
    }

    /**
     * Get top N predictions with their confidence scores
     */
    public List<PredictionResult> getTopPredictions(String text, int topN) throws Exception {
        Classifications classifications = predict(text);
        List<Classifications.Classification> topResults = classifications.topK(topN);

        return topResults.stream()
                .map(result -> new PredictionResult(
                        result.getClassName(),
                        result.getProbability(),
                        classifications
                ))
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Unload the model from memory to free up resources.
     * Call this when you're completely done with all NLP tasks.
     */
    public void unloadModel() throws IOException {
        lock.lock();
        try {
            if (!isModelLoaded) {
                System.out.println("Model is not loaded.");
                return;
            }

            System.out.println("Unloading model from memory...");

            if (predictor != null) {
                predictor.close();
                predictor = null;
            }

            if (translator != null) {
                translator.close();
                translator = null;
            }

            if (bertModel != null) {
                bertModel.close();
                bertModel = null;
            }

            isModelLoaded = false;
            System.out.println("Model unloaded successfully.");

        } finally {
            lock.unlock();
        }
    }

    /**
     * Legacy method for backward compatibility
     */
    @Deprecated
    public void closeModel() throws IOException {
        unloadModel();
    }

    /**
     * Simple class to hold prediction results with confidence
     */
    public static class PredictionResult {
        private final String className;
        private final double confidence;
        private final Classifications fullClassifications;

        public PredictionResult(String className, double confidence, Classifications fullClassifications) {
            this.className = className;
            this.confidence = confidence;
            this.fullClassifications = fullClassifications;
        }

        public String getClassName() {
            return className;
        }

        public double getConfidence() {
            return confidence;
        }

        public double getConfidencePercentage() {
            return confidence * 100.0;
        }

        public Classifications getFullClassifications() {
            return fullClassifications;
        }

        public boolean isHighConfidence(double threshold) {
            return confidence >= threshold;
        }

        @Override
        public String toString() {
            return String.format("PredictionResult{class='%s', confidence=%.4f (%.2f%%)}",
                    className, confidence, getConfidencePercentage());
        }
    }
}