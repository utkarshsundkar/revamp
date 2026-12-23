import { ClassificationResult } from './types';

export class RepetitionCounter {
  private static readonly DEFAULT_ENTER_THRESHOLD = 6;
  private static readonly DEFAULT_EXIT_THRESHOLD = 4;

  readonly className: string;
  private readonly enterThreshold: number;
  private readonly exitThreshold: number;
  private readonly isBilateralSequence: boolean;

  private numRepeats = 0;
  private subReps = 0;
  private poseEntered = false;

  constructor(
    className: string,
    enterThreshold = RepetitionCounter.DEFAULT_ENTER_THRESHOLD,
    exitThreshold = RepetitionCounter.DEFAULT_EXIT_THRESHOLD,
    isBilateralSequence = false
  ) {
    this.className = className;
    this.enterThreshold = enterThreshold;
    this.exitThreshold = exitThreshold;
    this.isBilateralSequence = isBilateralSequence;
  }

  addClassificationResult(classificationResult: ClassificationResult): number {
    const poseConfidence = classificationResult.getClassConfidence(this.className);

    if (!this.poseEntered) {
      this.poseEntered = poseConfidence > this.enterThreshold;
      return this.numRepeats;
    }

    if (poseConfidence < this.exitThreshold) {
      if (this.isBilateralSequence) {
        this.subReps++;
        this.numRepeats = Math.floor(this.subReps / 2);
      } else {
        this.numRepeats++;
      }
      this.poseEntered = false;
    }

    return this.numRepeats;
  }

  getNumRepeats(): number {
    return this.numRepeats;
  }
}

