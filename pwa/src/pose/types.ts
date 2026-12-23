export interface Point3D {
  x: number;
  y: number;
  z: number;
}

export interface PoseLandmarkPoint extends Point3D {
  visibility?: number;
}

export interface PostureResult {
  repetition: number;
  confidence: number;
  postureType: string;
}

export class ClassificationResult {
  private classConfidences = new Map<string, number>();

  getAllClasses(): string[] {
    return Array.from(this.classConfidences.keys());
  }

  getClassConfidence(className: string): number {
    return this.classConfidences.get(className) ?? 0;
  }

  putClassConfidence(className: string, confidence: number): void {
    this.classConfidences.set(className, confidence);
  }

  incrementClassConfidence(className: string): void {
    const current = this.classConfidences.get(className) ?? 0;
    this.classConfidences.set(className, current + 1);
  }

  getMaxConfidenceClass(): string {
    let maxClass = '';
    let maxConf = -Infinity;
    for (const [cls, conf] of this.classConfidences.entries()) {
      if (conf > maxConf) {
        maxConf = conf;
        maxClass = cls;
      }
    }
    return maxClass;
  }
}

