import { Point3D } from './types';

export const PoseLandmarkIndex = {
  NOSE: 0,
  LEFT_EYE_INNER: 1,
  LEFT_EYE: 2,
  LEFT_EYE_OUTER: 3,
  RIGHT_EYE_INNER: 4,
  RIGHT_EYE: 5,
  RIGHT_EYE_OUTER: 6,
  LEFT_EAR: 7,
  RIGHT_EAR: 8,
  LEFT_MOUTH: 9,
  RIGHT_MOUTH: 10,
  LEFT_SHOULDER: 11,
  RIGHT_SHOULDER: 12,
  LEFT_ELBOW: 13,
  RIGHT_ELBOW: 14,
  LEFT_WRIST: 15,
  RIGHT_WRIST: 16,
  LEFT_PINKY: 17,
  RIGHT_PINKY: 18,
  LEFT_INDEX: 19,
  RIGHT_INDEX: 20,
  LEFT_THUMB: 21,
  RIGHT_THUMB: 22,
  LEFT_HIP: 23,
  RIGHT_HIP: 24,
  LEFT_KNEE: 25,
  RIGHT_KNEE: 26,
  LEFT_ANKLE: 27,
  RIGHT_ANKLE: 28,
  LEFT_HEEL: 29,
  RIGHT_HEEL: 30,
  LEFT_FOOT_INDEX: 31,
  RIGHT_FOOT_INDEX: 32,
} as const;

export function pt(x: number, y: number, z: number): Point3D {
  return { x, y, z };
}

/** Matches Java Utils.subtract(b, a) => a - b */
export function subtract(b: Point3D, a: Point3D): Point3D {
  return { x: a.x - b.x, y: a.y - b.y, z: a.z - b.z };
}

export function multiplyScalar(a: Point3D, s: number): Point3D {
  return { x: a.x * s, y: a.y * s, z: a.z * s };
}

export function multiplyVec(a: Point3D, b: Point3D): Point3D {
  return { x: a.x * b.x, y: a.y * b.y, z: a.z * b.z };
}

export function average(a: Point3D, b: Point3D): Point3D {
  return {
    x: (a.x + b.x) * 0.5,
    y: (a.y + b.y) * 0.5,
    z: (a.z + b.z) * 0.5,
  };
}

export function l2Norm2D(p: Point3D): number {
  return Math.hypot(p.x, p.y);
}

export function maxAbs(p: Point3D): number {
  return Math.max(Math.abs(p.x), Math.abs(p.y), Math.abs(p.z));
}

export function sumAbs(p: Point3D): number {
  return Math.abs(p.x) + Math.abs(p.y) + Math.abs(p.z);
}

const TORSO_MULTIPLIER = 2.5;

function getPoseSize(landmarks: Point3D[]): number {
  const hipsCenter = average(
    landmarks[PoseLandmarkIndex.LEFT_HIP],
    landmarks[PoseLandmarkIndex.RIGHT_HIP]
  );
  const shouldersCenter = average(
    landmarks[PoseLandmarkIndex.LEFT_SHOULDER],
    landmarks[PoseLandmarkIndex.RIGHT_SHOULDER]
  );
  const torsoSize = l2Norm2D(subtract(hipsCenter, shouldersCenter));
  let maxDistance = torsoSize * TORSO_MULTIPLIER;

  for (const lm of landmarks) {
    const dist = l2Norm2D(subtract(hipsCenter, lm));
    if (dist > maxDistance) {
      maxDistance = dist;
    }
  }
  return maxDistance || 1;
}

function normalizeLandmarks(landmarks: Point3D[]): Point3D[] {
  const center = average(
    landmarks[PoseLandmarkIndex.LEFT_HIP],
    landmarks[PoseLandmarkIndex.RIGHT_HIP]
  );
  const translated = landmarks.map((lm) => subtract(center, lm));
  const poseSize = getPoseSize(translated);
  const scale = 100 / poseSize;
  return translated.map((lm) => multiplyScalar(lm, scale));
}

function computeEmbedding(lm: Point3D[]): Point3D[] {
  const L = PoseLandmarkIndex;
  return [
    // One joint
    subtract(
      average(lm[L.LEFT_HIP], lm[L.RIGHT_HIP]),
      average(lm[L.LEFT_SHOULDER], lm[L.RIGHT_SHOULDER])
    ),
    subtract(lm[L.LEFT_SHOULDER], lm[L.LEFT_ELBOW]),
    subtract(lm[L.RIGHT_SHOULDER], lm[L.RIGHT_ELBOW]),
    subtract(lm[L.LEFT_ELBOW], lm[L.LEFT_WRIST]),
    subtract(lm[L.RIGHT_ELBOW], lm[L.RIGHT_WRIST]),
    subtract(lm[L.LEFT_HIP], lm[L.LEFT_KNEE]),
    subtract(lm[L.RIGHT_HIP], lm[L.RIGHT_KNEE]),
    subtract(lm[L.LEFT_KNEE], lm[L.LEFT_ANKLE]),
    subtract(lm[L.RIGHT_KNEE], lm[L.RIGHT_ANKLE]),

    // Two joints
    subtract(lm[L.LEFT_SHOULDER], lm[L.LEFT_WRIST]),
    subtract(lm[L.RIGHT_SHOULDER], lm[L.RIGHT_WRIST]),
    subtract(lm[L.LEFT_HIP], lm[L.LEFT_ANKLE]),
    subtract(lm[L.RIGHT_HIP], lm[L.RIGHT_ANKLE]),

    // Four joints
    subtract(lm[L.LEFT_HIP], lm[L.LEFT_WRIST]),
    subtract(lm[L.RIGHT_HIP], lm[L.RIGHT_WRIST]),

    // Five joints
    subtract(lm[L.LEFT_SHOULDER], lm[L.LEFT_ANKLE]),
    subtract(lm[L.RIGHT_SHOULDER], lm[L.RIGHT_ANKLE]),
    subtract(lm[L.LEFT_HIP], lm[L.LEFT_WRIST]),
    subtract(lm[L.RIGHT_HIP], lm[L.RIGHT_WRIST]),

    // Cross body
    subtract(lm[L.LEFT_ELBOW], lm[L.RIGHT_ELBOW]),
    subtract(lm[L.LEFT_KNEE], lm[L.RIGHT_KNEE]),
    subtract(lm[L.LEFT_WRIST], lm[L.RIGHT_WRIST]),
    subtract(lm[L.LEFT_ANKLE], lm[L.RIGHT_ANKLE]),
  ];
}

export function getPoseEmbedding(landmarks: Point3D[]): Point3D[] {
  const normalized = normalizeLandmarks(landmarks);
  return computeEmbedding(normalized);
}

