package com.example.multifruitdiseasedetector;

import android.graphics.Bitmap;

import java.util.List;

/** Integration point for a future on-device or remote fruit disease model. */
public interface DiseaseDetector {
    DiseaseResult analyze(Bitmap image) throws Exception;

    final class DiseaseResult {
        public final String diseaseName;
        public final float confidence;
        public final String summary;
        public final List<String> precautions;
        public final List<String> treatments;

        public DiseaseResult(String diseaseName, float confidence, String summary,
                             List<String> precautions, List<String> treatments) {
            this.diseaseName = diseaseName;
            this.confidence = confidence;
            this.summary = summary;
            this.precautions = precautions;
            this.treatments = treatments;
        }
    }
}
