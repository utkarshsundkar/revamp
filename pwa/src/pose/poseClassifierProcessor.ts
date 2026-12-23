import { EMASmoothing } from './emaSmoothing';
import { parsePoseSample, PoseClassifier, PoseSample } from './poseClassifier';
import { RepetitionCounter } from './repetitionCounter';
import { Point3D, PostureResult } from './types';

export const PUSHUPS_CLASS = 'pushups_down';
export const SQUATS_CLASS = 'squats';
export const LUNGES_CLASS = 'lunges';
export const SITUP_UP_CLASS = 'situp_up';
export const JUMPING_JACKS_CLASS = 'jumping_jacks_up';
export const GLUTE_BRIDGE_CLASS = 'glute_bridge_up';
export const MOUNTAIN_CLIMBERS_CLASS = 'mountain_climbers_up';
export const HIGH_KNEES_CLASS = 'high_knees_up';
export const FROGGERS_CLASS = 'froggers_up';
export const PLANK_CLASS = 'plank_pose';
export const CAT_COW_CLASS = 'cat_cow';
export const SHOULDER_PRESS_CLASS = 'shoulderpress_down';
export const TREE_YOGA_CLASS = 'tree_pose';

export const POSE_CLASSES = [
  PUSHUPS_CLASS,
  SQUATS_CLASS,
  LUNGES_CLASS,
  SITUP_UP_CLASS,
  JUMPING_JACKS_CLASS,
  GLUTE_BRIDGE_CLASS,
  MOUNTAIN_CLIMBERS_CLASS,
  HIGH_KNEES_CLASS,
  FROGGERS_CLASS,
  PLANK_CLASS,
  CAT_COW_CLASS,
  SHOULDER_PRESS_CLASS,
  TREE_YOGA_CLASS,
] as const;

export const DURATION_POSE_CLASSES = new Set<string>([PLANK_CLASS, CAT_COW_CLASS, TREE_YOGA_CLASS]);

const FILES = {
  SQUAT: '/pose/squats.csv',
  PUSHUP: '/pose/pushups.csv',
  LUNGE: '/pose/lunges.csv',
  NEUTRAL: '/pose/neutral_standing.csv',
  SITUP: '/pose/situps.csv',
  JUMPING_JACKS: '/pose/jumpingjacks.csv',
  GLUTE_BRIDGE: '/pose/glutebridge.csv',
  MOUNTAIN_CLIMBERS: '/pose/mountainclimbers.csv',
  HIGH_KNEES: '/pose/highknees.csv',
  FROGGERS: '/pose/froggers.csv',
  PLANK: '/pose/plank.csv',
  CAT_COW: '/pose/cat_cow.csv',
  SHOULDER_PRESS: '/pose/shoulderpress.csv',
  TREE_YOGA: '/pose/treeyoga.csv',
} as const;

export function databaseNameToClassification(rawName: string): string {
  const name = rawName.trim();
  if (!name) return '';
  const lower = name.toLowerCase();
  if (['push up', 'pushups_down', 'pushups', 'pushup'].includes(lower)) return PUSHUPS_CLASS;
  if (['lunge', 'lunges'].includes(lower)) return LUNGES_CLASS;
  if (['squat', 'squats'].includes(lower)) return SQUATS_CLASS;
  if (['crunches', 'crunch', 'sit up', 'situp_up', 'situps', 'situp'].includes(lower))
    return SITUP_UP_CLASS;
  if (['jumping jacks', 'jumping_jacks_up', 'jumpingjacks'].includes(lower))
    return JUMPING_JACKS_CLASS;
  if (['glute bridge', 'glute_bridge_up', 'glutebridge', 'dead lift', 'deadlift_down'].includes(lower))
    return GLUTE_BRIDGE_CLASS;
  if (['mountain climbers', 'mountain_climbers_up', 'mountainclimbers'].includes(lower))
    return MOUNTAIN_CLIMBERS_CLASS;
  if (['shoulder press', 'shoulderpress_down', 'shoulderpress', 'shoulderpressdown'].includes(lower))
    return SHOULDER_PRESS_CLASS;
  if (['high knees', 'high_knees_up', 'highknees', 'warrior yoga', 'warrior'].includes(lower))
    return HIGH_KNEES_CLASS;
  if (['froggers', 'froggers_up', 'frogger'].includes(lower))
    return FROGGERS_CLASS;
  if (['tree yoga', 'tree_pose', 'treeyoga', 'tree yoga pose'].includes(lower))
    return TREE_YOGA_CLASS;
  if (['cat-cow', 'cat_cow', 'cat cow', 'catcow'].includes(lower)) return CAT_COW_CLASS;
  if (['plank', 'plank_pose', 'plank hold'].includes(lower)) return PLANK_CLASS;
  return name;
}

export function exerciseNameToDisplay(classOrName: string): string {
  switch (classOrName) {
    case SQUATS_CLASS:
      return 'Squat';
    case PUSHUPS_CLASS:
      return 'Push up';
    case LUNGES_CLASS:
      return 'Lunge';
    case SITUP_UP_CLASS:
      return 'Crunches';
    case JUMPING_JACKS_CLASS:
      return 'Jumping Jacks';
    case GLUTE_BRIDGE_CLASS:
    case 'deadlift_down':
      return 'Glute Bridge';
    case MOUNTAIN_CLIMBERS_CLASS:
      return 'Mountain Climbers';
    case SHOULDER_PRESS_CLASS:
      return 'Shoulder Press';
    case HIGH_KNEES_CLASS:
    case 'warrior':
      return 'High Knees';
    case FROGGERS_CLASS:
      return 'Froggers';
    case TREE_YOGA_CLASS:
      return 'Tree Yoga';
    case CAT_COW_CLASS:
      return 'Cat-Cow';
    case PLANK_CLASS:
      return 'Plank';
    default:
      return classOrName;
  }
}

function mapExercisesToFiles(exercises: string[]): { files: string[]; targetClasses: Set<string> } {
  const files: string[] = [];
  const targetClasses = new Set<string>();
  const addUnique = (file: string) => {
    if (!files.includes(file)) files.push(file);
  };

  for (const raw of exercises) {
    const cls = databaseNameToClassification(raw);
    if (!cls) continue;
    targetClasses.add(cls);
    switch (cls) {
      case SQUATS_CLASS:
        addUnique(FILES.SQUAT);
        addUnique(FILES.NEUTRAL);
        break;
      case PUSHUPS_CLASS:
        addUnique(FILES.PUSHUP);
        break;
      case LUNGES_CLASS:
        addUnique(FILES.LUNGE);
        addUnique(FILES.NEUTRAL);
        break;
      case SITUP_UP_CLASS:
        addUnique(FILES.SITUP);
        break;
      case JUMPING_JACKS_CLASS:
        addUnique(FILES.JUMPING_JACKS);
        addUnique(FILES.NEUTRAL);
        break;
      case GLUTE_BRIDGE_CLASS:
        addUnique(FILES.GLUTE_BRIDGE);
        break;
      case MOUNTAIN_CLIMBERS_CLASS:
        addUnique(FILES.MOUNTAIN_CLIMBERS);
        break;
      case HIGH_KNEES_CLASS:
        addUnique(FILES.HIGH_KNEES);
        addUnique(FILES.NEUTRAL);
        break;
      case FROGGERS_CLASS:
        addUnique(FILES.FROGGERS);
        addUnique(FILES.NEUTRAL);
        break;
      case PLANK_CLASS:
        addUnique(FILES.PLANK);
        addUnique(FILES.NEUTRAL);
        break;
      case CAT_COW_CLASS:
        addUnique(FILES.CAT_COW);
        addUnique(FILES.NEUTRAL);
        break;
      case SHOULDER_PRESS_CLASS:
        addUnique(FILES.SHOULDER_PRESS);
        addUnique(FILES.NEUTRAL);
        break;
      case TREE_YOGA_CLASS:
        addUnique(FILES.TREE_YOGA);
        addUnique(FILES.NEUTRAL);
        break;
    }
  }

  if (files.length === 0) {
    addUnique(FILES.SQUAT);
    addUnique(FILES.NEUTRAL);
    targetClasses.add(SQUATS_CLASS);
  }

  return { files, targetClasses };
}

function createRepetitionCounter(className: string): RepetitionCounter {
  if (className === HIGH_KNEES_CLASS) {
    return new RepetitionCounter(className, 2.8, 1.5, true);
  }
  if (className === MOUNTAIN_CLIMBERS_CLASS) {
    return new RepetitionCounter(className, 3.0, 1.6, true);
  }
  if (className === GLUTE_BRIDGE_CLASS) {
    return new RepetitionCounter(className, 3.6, 2.0, false);
  }
  if (className === CAT_COW_CLASS) {
    return new RepetitionCounter(className, 3.5, 1.8, false);
  }
  if (className === FROGGERS_CLASS) {
    return new RepetitionCounter(className, 3.2, 1.8, false);
  }
  if (className === JUMPING_JACKS_CLASS) {
    return new RepetitionCounter(className, 3.8, 2.2, false);
  }
  return new RepetitionCounter(className);
}

const sampleFileCache = new Map<string, PoseSample[]>();

async function loadCsvSamples(fileUrl: string): Promise<PoseSample[]> {
  const cached = sampleFileCache.get(fileUrl);
  if (cached) return cached;

  const res = await fetch(fileUrl);
  if (!res.ok) {
    throw new Error(`Failed to fetch pose samples: ${fileUrl}`);
  }
  const text = await res.text();
  const samples: PoseSample[] = [];
  const lines = text.split(/\r?\n/);
  for (const line of lines) {
    const sample = parsePoseSample(line);
    if (sample) samples.push(sample);
  }
  sampleFileCache.set(fileUrl, samples);
  return samples;
}

export class PoseClassifierProcessor {
  private readonly emaSmoothing = new EMASmoothing();
  private readonly repCounters: RepetitionCounter[] = [];
  private readonly poseClassifier: PoseClassifier;
  private readonly targetClasses: Set<string>;
  private readonly postureResults = new Map<string, PostureResult>();
  private onRepIncrement?: (className: string, reps: number) => void;

  private constructor(
    poseClassifier: PoseClassifier,
    targetClasses: Set<string>,
    onRepIncrement?: (className: string, reps: number) => void
  ) {
    this.poseClassifier = poseClassifier;
    this.targetClasses = targetClasses;
    this.onRepIncrement = onRepIncrement;

    for (const className of POSE_CLASSES) {
      if (targetClasses.has(className)) {
        this.repCounters.push(createRepetitionCounter(className));
      }
    }
  }

  static async create(
    exercises: string[],
    onRepIncrement?: (className: string, reps: number) => void
  ): Promise<PoseClassifierProcessor> {
    const { files, targetClasses } = mapExercisesToFiles(exercises);
    const sampleArrays = await Promise.all(files.map((f) => loadCsvSamples(f)));
    const combinedSamples = sampleArrays.flat();
    const classifier = new PoseClassifier(combinedSamples);
    return new PoseClassifierProcessor(classifier, targetClasses, onRepIncrement);
  }

  getTargetClasses(): Set<string> {
    return this.targetClasses;
  }

  process(landmarks: Point3D[]): {
    results: Map<string, PostureResult>;
    activeClass: string;
    activeConfidence: number;
  } {
    let classification = this.poseClassifier.classify(landmarks);
    classification = this.emaSmoothing.getSmoothedResult(classification);

    if (!landmarks || landmarks.length === 0) {
      return {
        results: new Map(this.postureResults),
        activeClass: '',
        activeConfidence: 0,
      };
    }

    for (const repCounter of this.repCounters) {
      if (DURATION_POSE_CLASSES.has(repCounter.className)) {
        continue;
      }
      const repsBefore = repCounter.getNumRepeats();
      const repsAfter = repCounter.addClassificationResult(classification);
      if (repsAfter > repsBefore) {
        const existing = this.postureResults.get(repCounter.className);
        this.postureResults.set(repCounter.className, {
          repetition: repsAfter,
          confidence: existing?.confidence ?? 0,
          postureType: repCounter.className,
        });
        this.onRepIncrement?.(repCounter.className, repsAfter);
        break;
      }
    }

    const maxClass = classification.getMaxConfidenceClass();
    let activeConfidence = 0;
    if (maxClass && (this.targetClasses.size === 0 || this.targetClasses.has(maxClass))) {
      activeConfidence =
        classification.getClassConfidence(maxClass) / this.poseClassifier.confidenceRange();
      const existing = this.postureResults.get(maxClass);
      if (existing) {
        existing.confidence = activeConfidence;
      } else {
        this.postureResults.set(maxClass, {
          repetition: 0,
          confidence: activeConfidence,
          postureType: maxClass,
        });
      }
    }

    return {
      results: new Map(this.postureResults),
      activeClass: maxClass,
      activeConfidence,
    };
  }
}

