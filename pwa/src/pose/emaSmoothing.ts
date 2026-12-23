import { ClassificationResult } from './types';

export class EMASmoothing {
  private static readonly DEFAULT_WINDOW_SIZE = 10;
  private static readonly DEFAULT_ALPHA = 0.2;
  // Slightly more forgiving than Android's 100ms for Web/iOS Safari camera frame intervals (30fps = 33ms, 15fps = 66ms)
  private static readonly RESET_THRESHOLD_MS = 250;

  private readonly windowSize: number;
  private readonly alpha: number;
  private window: ClassificationResult[] = [];
  private lastInputMs = 0;

  constructor(
    windowSize = EMASmoothing.DEFAULT_WINDOW_SIZE,
    alpha = EMASmoothing.DEFAULT_ALPHA
  ) {
    this.windowSize = windowSize;
    this.alpha = alpha;
  }

  getSmoothedResult(classificationResult: ClassificationResult): ClassificationResult {
    const nowMs = performance.now();
    if (nowMs - this.lastInputMs > EMASmoothing.RESET_THRESHOLD_MS) {
      this.window = [];
    }
    this.lastInputMs = nowMs;

    if (this.window.length >= this.windowSize) {
      this.window.pop();
    }
    this.window.unshift(classificationResult);

    const allClasses = new Set<string>();
    for (const r of this.window) {
      for (const cls of r.getAllClasses()) {
        allClasses.add(cls);
      }
    }

    const smoothed = new ClassificationResult();
    for (const cls of allClasses) {
      let factor = 1;
      let topSum = 0;
      let bottomSum = 0;
      for (const r of this.window) {
        const value = r.getClassConfidence(cls);
        topSum += factor * value;
        bottomSum += factor;
        factor *= 1 - this.alpha;
      }
      smoothed.putClassConfidence(cls, bottomSum > 0 ? topSum / bottomSum : 0);
    }
    return smoothed;
  }
}

