/*
 * Copyright 2020 Google LLC. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.poseexercise.posedetector.classification;

/**
 * Counts reps for the give class.
 */
public class RepetitionCounter {
    // These thresholds can be tuned in conjunction with the Top K values in {@link PoseClassifier}.
    // The default Top K value is 10 so the range here is [0-10].
    private static final float DEFAULT_ENTER_THRESHOLD = 6f;
    private static final float DEFAULT_EXIT_THRESHOLD = 4f;

    private final String className;
    private final float enterThreshold;
    private final float exitThreshold;
    private final boolean isBilateralSequence;

    private int numRepeats;
    private int subReps;
    private boolean poseEntered;

    public RepetitionCounter(String className) {
        this(className, DEFAULT_ENTER_THRESHOLD, DEFAULT_EXIT_THRESHOLD, false);
    }

    public RepetitionCounter(String className, float enterThreshold, float exitThreshold) {
        this(className, enterThreshold, exitThreshold, false);
    }

    public RepetitionCounter(String className, float enterThreshold, float exitThreshold, boolean isBilateralSequence) {
        this.className = className;
        this.enterThreshold = enterThreshold;
        this.exitThreshold = exitThreshold;
        this.isBilateralSequence = isBilateralSequence;
        this.numRepeats = 0;
        this.subReps = 0;
        this.poseEntered = false;
    }

    /**
     * Adds a new Pose classification result and updates reps for given class.
     *
     * @param classificationResult {link ClassificationResult} of class to confidence values.
     * @return number of reps.
     */
    public int addClassificationResult(ClassificationResult classificationResult) {
        float poseConfidence = classificationResult.getClassConfidence(className);

        if (!poseEntered) {
            poseEntered = poseConfidence > enterThreshold;
            return numRepeats;
        }

        if (poseConfidence < exitThreshold) {
            if (isBilateralSequence) {
                // Bidirectional Sequence Tracking: Accepts any starting leg (Left-to-Right or Right-to-Left).
                // Each completed knee drive (ascent & descent) increments subReps.
                // 1 full repetition is strictly recorded when subReps reaches multiples of 2.
                subReps++;
                numRepeats = subReps / 2;
            } else {
                numRepeats++;
            }
            poseEntered = false;
        }

        return numRepeats;
    }

    public String getClassName() {
        return className;
    }

    public int getNumRepeats() {
        return numRepeats;
    }
}
