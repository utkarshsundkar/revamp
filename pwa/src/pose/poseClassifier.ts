import { getPoseEmbedding, maxAbs, multiplyVec, pt, subtract, sumAbs } from './poseEmbedding';
import { ClassificationResult, Point3D } from './types';

const NUM_LANDMARKS = 33;
const NUM_DIMS = 3;

export interface PoseSample {
  name: string;
  className: string;
  embedding: Point3D[];
}

export function parsePoseSample(csvLine: string): PoseSample | null {
  const trimmed = csvLine.trim();
  if (!trimmed) return null;
  const tokens = trimmed.split(',');
  if (tokens.length !== NUM_LANDMARKS * NUM_DIMS + 2) {
    return null;
  }
  const name = tokens[0].trim();
  const className = tokens[1].trim();
  const landmarks: Point3D[] = [];
  for (let i = 2; i < tokens.length; i += NUM_DIMS) {
    const x = parseFloat(tokens[i]);
    const y = parseFloat(tokens[i + 1]);
    const z = parseFloat(tokens[i + 2]);
    if (Number.isNaN(x) || Number.isNaN(y) || Number.isNaN(z)) {
      return null;
    }
    landmarks.push(pt(x, y, z));
  }
  return {
    name,
    className,
    embedding: getPoseEmbedding(landmarks),
  };
}

export class PoseClassifier {
  private static readonly MAX_DISTANCE_TOP_K = 30;
  private static readonly MEAN_DISTANCE_TOP_K = 10;
  private static readonly AXES_WEIGHTS: Point3D = pt(1, 1, 0.2);

  private readonly poseSamples: PoseSample[];
  private readonly maxDistanceTopK: number;
  private readonly meanDistanceTopK: number;
  private readonly axesWeights: Point3D;

  constructor(
    poseSamples: PoseSample[],
    maxDistanceTopK = PoseClassifier.MAX_DISTANCE_TOP_K,
    meanDistanceTopK = PoseClassifier.MEAN_DISTANCE_TOP_K,
    axesWeights = PoseClassifier.AXES_WEIGHTS
  ) {
    this.poseSamples = poseSamples;
    this.maxDistanceTopK = maxDistanceTopK;
    this.meanDistanceTopK = meanDistanceTopK;
    this.axesWeights = axesWeights;
  }

  confidenceRange(): number {
    return Math.min(this.maxDistanceTopK, this.meanDistanceTopK);
  }

  classify(landmarks: Point3D[]): ClassificationResult {
    const result = new ClassificationResult();
    if (!landmarks || landmarks.length < NUM_LANDMARKS || this.poseSamples.length === 0) {
      return result;
    }

    const flippedLandmarks = landmarks.map((lm) => multiplyVec(lm, pt(-1, 1, 1)));
    const embedding = getPoseEmbedding(landmarks);
    const flippedEmbedding = getPoseEmbedding(flippedLandmarks);

    // Stage 1: Keep top-K samples with smallest MAX distance (outlier filtering)
    const maxCandidates: { sample: PoseSample; dist: number }[] = [];
    for (const sample of this.poseSamples) {
      const sampleEmb = sample.embedding;
      let originalMax = 0;
      let flippedMax = 0;
      for (let i = 0; i < embedding.length; i++) {
        const dOrig = maxAbs(multiplyVec(subtract(embedding[i], sampleEmb[i]), this.axesWeights));
        if (dOrig > originalMax) originalMax = dOrig;
        const dFlip = maxAbs(
          multiplyVec(subtract(flippedEmbedding[i], sampleEmb[i]), this.axesWeights)
        );
        if (dFlip > flippedMax) flippedMax = dFlip;
      }
      maxCandidates.push({ sample, dist: Math.min(originalMax, flippedMax) });
    }
    maxCandidates.sort((a, b) => a.dist - b.dist);
    const topMax = maxCandidates.slice(0, this.maxDistanceTopK);

    // Stage 2: From those, pick top-K samples with smallest MEAN distance
    const meanCandidates = topMax.map(({ sample }) => {
      const sampleEmb = sample.embedding;
      let originalSum = 0;
      let flippedSum = 0;
      for (let i = 0; i < embedding.length; i++) {
        originalSum += sumAbs(multiplyVec(subtract(embedding[i], sampleEmb[i]), this.axesWeights));
        flippedSum += sumAbs(
          multiplyVec(subtract(flippedEmbedding[i], sampleEmb[i]), this.axesWeights)
        );
      }
      const meanDistance = Math.min(originalSum, flippedSum) / (embedding.length * 2);
      return { sample, meanDistance };
    });
    meanCandidates.sort((a, b) => a.meanDistance - b.meanDistance);
    const topMean = meanCandidates.slice(0, this.meanDistanceTopK);

    for (const { sample } of topMean) {
      result.incrementClassConfidence(sample.className);
    }

    return result;
  }
}

