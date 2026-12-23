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

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.WorkerThread;

import com.example.poseexercise.data.PostureResult;
import com.google.common.base.Preconditions;
import com.google.mlkit.vision.pose.Pose;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Accepts a stream of {@link Pose} for classification and Rep counting.
 */
public class PoseClassifierProcessor {
    private static final String TAG = "PoseClassifierProcessor";

    // File names of all exercise
    private static final String SQUAT_FILE = "pose/squats.csv";
    private static final String PUSH_UP_FILE = "pose/pushups.csv";
    private static final String LUNGE_FILE = "pose/lunges.csv";
    private static final String NEUTRAL_STANDING_FILE = "pose/neutral_standing.csv";
    private static final String SIT_UP_FILE = "pose/situps.csv";
    private static final String JUMPING_JACKS_FILE = "pose/jumpingjacks.csv";
    private static final String GLUTE_BRIDGE_FILE = "pose/glutebridge.csv";
    private static final String MOUNTAIN_CLIMBERS_FILE = "pose/mountainclimbers.csv";
    private static final String HIGH_KNEES_FILE = "pose/highknees.csv";
    private static final String FROGGERS_FILE = "pose/froggers.csv";
    private static final String PLANK_FILE = "pose/plank.csv";
    private static final String CAT_COW_FILE = "pose/cat_cow.csv";
    private static final String SHOULDER_PRESS_FILE = "pose/shoulderpress.csv";
    private static final String TREE_YOGA_FILE = "pose/treeyoga.csv";


    // The class name for all the exercise
    public static final String PUSHUPS_CLASS = "pushups_down";
    public static final String SQUATS_CLASS = "squats";
    public static final String LUNGES_CLASS = "lunges";
    public static final String SITUP_UP_CLASS = "situp_up";
    public static final String JUMPING_JACKS_CLASS = "jumping_jacks_up";
    public static final String GLUTE_BRIDGE_CLASS = "glute_bridge_up";
    public static final String MOUNTAIN_CLIMBERS_CLASS = "mountain_climbers_up";
    public static final String HIGH_KNEES_CLASS = "high_knees_up";
    public static final String FROGGERS_CLASS = "froggers_up";
    public static final String PLANK_CLASS = "plank_pose";
    public static final String CAT_COW_CLASS = "cat_cow";
    public static final String SHOULDER_PRESS_CLASS = "shoulderpress_down";
    public static final String TREE_YOGA_CLASS = "tree_pose";
    public static final String[] POSE_CLASSES = {
            PUSHUPS_CLASS, SQUATS_CLASS, LUNGES_CLASS, SITUP_UP_CLASS, JUMPING_JACKS_CLASS, GLUTE_BRIDGE_CLASS, MOUNTAIN_CLIMBERS_CLASS, HIGH_KNEES_CLASS, FROGGERS_CLASS, PLANK_CLASS, CAT_COW_CLASS, SHOULDER_PRESS_CLASS, TREE_YOGA_CLASS
    };

    private final boolean isStreamMode;
    private EMASmoothing emaSmoothing;
    private List<RepetitionCounter> repCounters;
    private PoseClassifier poseClassifier;
    private final Map<String, PostureResult> postureResults = new HashMap<>();
    private final Set<String> targetClasses = new HashSet<>();


    @WorkerThread
    public PoseClassifierProcessor(Context context, boolean isStreamMode, List<String> plan) {

        Preconditions.checkState(Looper.myLooper() != Looper.getMainLooper());
        this.isStreamMode = isStreamMode;
        if (isStreamMode) {
            emaSmoothing = new EMASmoothing();
            repCounters = new ArrayList<>();
        }

        if (plan != null) {
            Log.d("pose_classifier_processor: ", plan.toString());
            Log.d("pose_classifier_processor: ", mapExercisesToFiles(plan).toString());
        }

        //loadPoseSamples(context);
        combineAndLoadPoseSamples(context, mapExercisesToFiles(plan));
    }

    private void combineAndLoadPoseSamples(Context context, List<String> mappedPlan) {
        // Ensure the combined file exists in internal storage
        String combinedFilePath = context.getFilesDir().getPath() + File.separator + "combined_poses.csv";

        createNewFileReplacingPrevious(combinedFilePath);

        // Combine separate CSV files into a new combined file
        combineCSVFiles(context, combinedFilePath, mappedPlan);

        // Now, load pose samples from the combined file
        loadPoseSamples(context, combinedFilePath, mappedPlan);
    }

    private void createNewFileReplacingPrevious(String filePath) {
        try {
            File file = new File(filePath);
            if (file.exists() && !file.isDirectory()) {
                file.delete();
            }
            file.createNewFile();
        } catch (IOException e) {
            Log.e(TAG, "Error creating file: " + filePath + "\n" + e);
        }
    }

    private void combineCSVFiles(Context context, String outputPath, List<String> inputFiles) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(outputPath))) {
            for (String inputFile : inputFiles) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open(inputFile)));
                String csvLine = reader.readLine();
                while (csvLine != null) {
                    writer.println(csvLine);
                    csvLine = reader.readLine();
                }
                // Add an empty line between files
                writer.println();

                reader.close();
            }
        } catch (IOException e) {
            Log.e(TAG, "Error when combining CSV files.\n" + e);
        }
    }


    private static List<String> mapExercisesToFiles(List<String> exercises) {
        List<String> files = new ArrayList<>();
        Set<String> uniqueFileNames = new HashSet<>();

        if (exercises != null && !exercises.isEmpty()) {
            for (String exercise : exercises) {
                if (exercise == null) continue;
                String ex = exercise.trim();
                switch (ex) {
                    case "Squat", "squats", "Squats", "squat" -> {
                        addUniqueFile(files, uniqueFileNames, SQUAT_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Push up", "pushups_down", "Pushups", "pushups", "push up", "Push Up" -> {
                        addUniqueFile(files, uniqueFileNames, PUSH_UP_FILE);
                    }
                    case "Crunches", "crunches", "Crunch", "crunch", "Sit up", "situp_up", "Situps", "situps", "sit up", "Sit Up" -> {
                        addUniqueFile(files, uniqueFileNames, SIT_UP_FILE);
                    }
                    case "Lunge", "lunges", "Lunges", "lunge" -> {
                        addUniqueFile(files, uniqueFileNames, LUNGE_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Jumping Jacks", "Jumping jacks", "jumping_jacks_up", "jumping jacks", "Jumping Jacks " -> {
                        addUniqueFile(files, uniqueFileNames, JUMPING_JACKS_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Glute Bridge", "Glute bridge", "glute_bridge_up", "glute bridge", "Dead lift", "deadlift_down" -> {
                        addUniqueFile(files, uniqueFileNames, GLUTE_BRIDGE_FILE);
                    }
                    case "Mountain Climbers", "Mountain climbers", "mountain_climbers_up", "mountain climbers" -> {
                        addUniqueFile(files, uniqueFileNames, MOUNTAIN_CLIMBERS_FILE);
                    }
                    case "Shoulder Press", "Shoulder press", "shoulder press", "shoulderpress_down", "shoulderpress", "ShoulderPress" -> {
                        addUniqueFile(files, uniqueFileNames, SHOULDER_PRESS_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "High Knees", "High knees", "high_knees_up", "high knees", "Warrior Yoga", "Warrior yoga", "warrior" -> {
                        addUniqueFile(files, uniqueFileNames, HIGH_KNEES_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Froggers", "froggers", "froggers_up", "frogger", "Froggers " -> {
                        addUniqueFile(files, uniqueFileNames, FROGGERS_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Tree Yoga", "Tree yoga", "tree yoga", "tree_pose", "TreeYoga", "tree yoga pose" -> {
                        addUniqueFile(files, uniqueFileNames, TREE_YOGA_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Plank", "plank", "plank_pose", "Plank Hold", "plank hold" -> {
                        addUniqueFile(files, uniqueFileNames, PLANK_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    case "Cat-Cow", "cat_cow", "Cat-cow", "Cat Cow", "cat cow" -> {
                        addUniqueFile(files, uniqueFileNames, CAT_COW_FILE);
                        addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                    }
                    default -> {
                        String classId = com.example.poseexercise.util.MyUtils.Companion.databaseNameToClassification(ex);
                        if (PUSHUPS_CLASS.equals(classId)) addUniqueFile(files, uniqueFileNames, PUSH_UP_FILE);
                        else if (SQUATS_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, SQUAT_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (LUNGES_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, LUNGE_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (SITUP_UP_CLASS.equals(classId)) addUniqueFile(files, uniqueFileNames, SIT_UP_FILE);
                        else if (JUMPING_JACKS_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, JUMPING_JACKS_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (GLUTE_BRIDGE_CLASS.equals(classId)) addUniqueFile(files, uniqueFileNames, GLUTE_BRIDGE_FILE);
                        else if (MOUNTAIN_CLIMBERS_CLASS.equals(classId)) addUniqueFile(files, uniqueFileNames, MOUNTAIN_CLIMBERS_FILE);
                        else if (HIGH_KNEES_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, HIGH_KNEES_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (FROGGERS_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, FROGGERS_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (PLANK_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, PLANK_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (CAT_COW_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, CAT_COW_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (SHOULDER_PRESS_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, SHOULDER_PRESS_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                        else if (TREE_YOGA_CLASS.equals(classId)) {
                            addUniqueFile(files, uniqueFileNames, TREE_YOGA_FILE);
                            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
                        }
                    }
                }
            }
        }

        if (files.isEmpty()) {
            // Exercise by Default (only when exercises list is empty or unrecognized)
            addUniqueFile(files, uniqueFileNames, SQUAT_FILE);
            addUniqueFile(files, uniqueFileNames, NEUTRAL_STANDING_FILE);
        }

        return files;
    }

    private static void addUniqueFile(List<String> files, Set<String> uniqueFileNames, String fileName) {
        if (uniqueFileNames.add(fileName)) {
            // If the file name is unique, add it to the list
            files.add(fileName);
        }
    }


    private void loadPoseSamples(Context context, String filePath, List<String> mappedPlan) {
        List<PoseSample> poseSamples = new ArrayList<>();
        try {

            BufferedReader reader = new BufferedReader(new FileReader(filePath));

            String csvLine = reader.readLine();
            while (csvLine != null) {
                // If line is not a valid {@link PoseSample}, we'll get null and skip adding to the list.
                PoseSample poseSample = PoseSample.getPoseSample(csvLine, ",");
                if (poseSample != null) {
                    poseSamples.add(poseSample);
                }
                csvLine = reader.readLine();
            }
        } catch (IOException e) {
            Log.e(TAG, "Error when loading pose samples.\n" + e);
        }
        poseClassifier = new PoseClassifier(poseSamples);
        if (isStreamMode) {
            repCounters = new ArrayList<>();
            targetClasses.clear();
            if (mappedPlan != null && !mappedPlan.isEmpty()) {
                for (String item : mappedPlan) {
                    if (item == null) continue;
                    if (PUSH_UP_FILE.equals(item)) targetClasses.add(PUSHUPS_CLASS);
                    else if (SQUAT_FILE.equals(item)) targetClasses.add(SQUATS_CLASS);
                    else if (LUNGE_FILE.equals(item)) targetClasses.add(LUNGES_CLASS);
                    else if (SIT_UP_FILE.equals(item)) targetClasses.add(SITUP_UP_CLASS);
                    else if (JUMPING_JACKS_FILE.equals(item)) targetClasses.add(JUMPING_JACKS_CLASS);
                    else if (GLUTE_BRIDGE_FILE.equals(item)) targetClasses.add(GLUTE_BRIDGE_CLASS);
                    else if (MOUNTAIN_CLIMBERS_FILE.equals(item)) targetClasses.add(MOUNTAIN_CLIMBERS_CLASS);
                    else if (HIGH_KNEES_FILE.equals(item)) targetClasses.add(HIGH_KNEES_CLASS);
                    else if (FROGGERS_FILE.equals(item)) targetClasses.add(FROGGERS_CLASS);
                    else if (PLANK_FILE.equals(item)) targetClasses.add(PLANK_CLASS);
                    else if (CAT_COW_FILE.equals(item)) targetClasses.add(CAT_COW_CLASS);
                    else if (SHOULDER_PRESS_FILE.equals(item)) targetClasses.add(SHOULDER_PRESS_CLASS);
                    else if (TREE_YOGA_FILE.equals(item)) targetClasses.add(TREE_YOGA_CLASS);
                    else {
                        String classId = com.example.poseexercise.util.MyUtils.Companion.databaseNameToClassification(item);
                        if (java.util.Arrays.asList(POSE_CLASSES).contains(classId)) {
                            targetClasses.add(classId);
                        }
                    }
                }
            }

            if (targetClasses.isEmpty()) {
                targetClasses.add(SQUATS_CLASS);
            }

            for (String className : POSE_CLASSES) {
                if (!targetClasses.contains(className)) {
                    continue;
                }
                repCounters.add(createRepetitionCounter(className));
            }
        }
    }

    /**
     * Helper to instantiate a RepetitionCounter with simplified, intuitive sensitivity tuning
     * tailored specifically for standing vs. floor-based and cardio exercises.
     */
    private static RepetitionCounter createRepetitionCounter(String className) {
        if (HIGH_KNEES_CLASS.equals(className)) {
            // High Knees: Calibrated for rapid bilateral sequence (Left Up->Down AND Right Up->Down = 1 full rep)
            return new RepetitionCounter(className, 2.8f, 1.5f, true);
        } else if (MOUNTAIN_CLIMBERS_CLASS.equals(className)) {
            // Mountain Climbers: Calibrated for rapid floor bilateral sequence (Left Up->Down AND Right Up->Down = 1 full rep)
            return new RepetitionCounter(className, 3.0f, 1.6f, true);
        } else if (GLUTE_BRIDGE_CLASS.equals(className)) {
            // Glute Bridge: Calibrated for horizontal floor perspective (pelvis lift & lower)
            return new RepetitionCounter(className, 3.6f, 2.0f, false);
        } else if (CAT_COW_CLASS.equals(className)) {
            // Cat-Cow: Calibrated for spine flexion/extension transitions on floor
            return new RepetitionCounter(className, 3.5f, 1.8f, false);
        } else if (FROGGERS_CLASS.equals(className)) {
            // Froggers: Calibrated for fast plank-to-squat explosive movements
            return new RepetitionCounter(className, 3.2f, 1.8f, false);
        } else if (JUMPING_JACKS_CLASS.equals(className)) {
            // Jumping Jacks: Calibrated for fast cardio abductions
            return new RepetitionCounter(className, 3.8f, 2.2f, false);
        } else {
            // Standard precision exercises (Pushups, Squats, Lunges, Situps, Plank)
            return new RepetitionCounter(className);
        }
    }

    /**
     * Given a new {@link Pose} input, returns a list of formatted {@link String}s with Pose
     * classification results.
     *
     * <p>Currently it returns up to 2 strings as following:
     * 0: PoseClass : X reps
     * 1: PoseClass : [0.0-1.0] confidence
     */
    @WorkerThread
    public Map<String, PostureResult> getPoseResult(Pose pose) {
        Preconditions.checkState(Looper.myLooper() != Looper.getMainLooper());

        ClassificationResult classification = poseClassifier.classify(pose);

        // Update {@link RepetitionCounter}s if {@code isStreamMode}.
        if (isStreamMode) {
            // Feed pose to smoothing even if no pose found.
            classification = emaSmoothing.getSmoothedResult(classification);

            // Return early without updating repCounter if no pose found.
            if (pose.getAllPoseLandmarks().isEmpty()) {
                return postureResults;
            }

            for (RepetitionCounter repCounter : repCounters) {
                if (PLANK_CLASS.equals(repCounter.getClassName()) || CAT_COW_CLASS.equals(repCounter.getClassName()) || TREE_YOGA_CLASS.equals(repCounter.getClassName())) {
                    // Isometric duration holds track time elapsed instead of repetitions
                    continue;
                }
                int repsBefore = repCounter.getNumRepeats();
                int repsAfter = repCounter.addClassificationResult(classification);
                if (repsAfter > repsBefore) {
                    // Play a fun beep when rep counter updates.
                    ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100);
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP);

                    // Add result to map
                    postureResults.put(repCounter.getClassName(), new PostureResult(repsAfter, 0, repCounter.getClassName()));
                    break;
                }
            }
        }

        // Add maxConfidence class of current frame to result if pose is found.
        if (!pose.getAllPoseLandmarks().isEmpty()) {
            String maxConfidenceClass = classification.getMaxConfidenceClass();

            if (targetClasses.isEmpty() || targetClasses.contains(maxConfidenceClass)) {
                float confidence = classification.getClassConfidence(maxConfidenceClass) / (float) poseClassifier.confidenceRange();
                // find the key from the map -> if it exists, update the confidence value, otherwise add a new entry
                if (postureResults.containsKey(maxConfidenceClass)) {
                    Objects.requireNonNull(postureResults.get(maxConfidenceClass)).setConfidence(confidence);
                } else {
                    postureResults.put(maxConfidenceClass, new PostureResult(0, confidence, maxConfidenceClass));
                }
            }
        }

        return postureResults;
    }
}
