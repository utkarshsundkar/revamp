import { PoseLandmarkIndex } from './poseEmbedding';
import { PoseLandmarkPoint } from './types';

const L = PoseLandmarkIndex;

const WHITE_SEGMENTS: [number, number][] = [
  [L.NOSE, L.LEFT_EYE_INNER],
  [L.LEFT_EYE_INNER, L.LEFT_EYE],
  [L.LEFT_EYE, L.LEFT_EYE_OUTER],
  [L.LEFT_EYE_OUTER, L.LEFT_EAR],
  [L.NOSE, L.RIGHT_EYE_INNER],
  [L.RIGHT_EYE_INNER, L.RIGHT_EYE],
  [L.RIGHT_EYE, L.RIGHT_EYE_OUTER],
  [L.RIGHT_EYE_OUTER, L.RIGHT_EAR],
  [L.LEFT_MOUTH, L.RIGHT_MOUTH],
  [L.LEFT_SHOULDER, L.RIGHT_SHOULDER],
  [L.LEFT_HIP, L.RIGHT_HIP],
];

const LEFT_SEGMENTS: [number, number][] = [
  [L.LEFT_SHOULDER, L.LEFT_ELBOW],
  [L.LEFT_ELBOW, L.LEFT_WRIST],
  [L.LEFT_SHOULDER, L.LEFT_HIP],
  [L.LEFT_HIP, L.LEFT_KNEE],
  [L.LEFT_KNEE, L.LEFT_ANKLE],
  [L.LEFT_WRIST, L.LEFT_THUMB],
  [L.LEFT_WRIST, L.LEFT_PINKY],
  [L.LEFT_WRIST, L.LEFT_INDEX],
  [L.LEFT_INDEX, L.LEFT_PINKY],
  [L.LEFT_ANKLE, L.LEFT_HEEL],
  [L.LEFT_HEEL, L.LEFT_FOOT_INDEX],
];

const RIGHT_SEGMENTS: [number, number][] = [
  [L.RIGHT_SHOULDER, L.RIGHT_ELBOW],
  [L.RIGHT_ELBOW, L.RIGHT_WRIST],
  [L.RIGHT_SHOULDER, L.RIGHT_HIP],
  [L.RIGHT_HIP, L.RIGHT_KNEE],
  [L.RIGHT_KNEE, L.RIGHT_ANKLE],
  [L.RIGHT_WRIST, L.RIGHT_THUMB],
  [L.RIGHT_WRIST, L.RIGHT_PINKY],
  [L.RIGHT_WRIST, L.RIGHT_INDEX],
  [L.RIGHT_INDEX, L.RIGHT_PINKY],
  [L.RIGHT_ANKLE, L.RIGHT_HEEL],
  [L.RIGHT_HEEL, L.RIGHT_FOOT_INDEX],
];

interface CoverTransform {
  offsetX: number;
  offsetY: number;
  drawnW: number;
  drawnH: number;
}

function drawSegments(
  ctx: CanvasRenderingContext2D,
  landmarks: PoseLandmarkPoint[],
  segments: [number, number][],
  color: string,
  t: CoverTransform,
  mirrored: boolean
) {
  ctx.strokeStyle = color;
  ctx.lineWidth = 3.5;
  ctx.lineCap = 'round';
  ctx.beginPath();
  for (const [i, j] of segments) {
    const a = landmarks[i];
    const b = landmarks[j];
    if (!a || !b) continue;
    if ((a.visibility !== undefined && a.visibility < 0.25) || (b.visibility !== undefined && b.visibility < 0.25)) {
      continue;
    }
    const ax = t.offsetX + (mirrored ? 1 - a.x : a.x) * t.drawnW;
    const ay = t.offsetY + a.y * t.drawnH;
    const bx = t.offsetX + (mirrored ? 1 - b.x : b.x) * t.drawnW;
    const by = t.offsetY + b.y * t.drawnH;
    ctx.moveTo(ax, ay);
    ctx.lineTo(bx, by);
  }
  ctx.stroke();
}

export function drawPoseOverlay(
  ctx: CanvasRenderingContext2D,
  landmarks: PoseLandmarkPoint[] | null,
  canvasWidth: number,
  canvasHeight: number,
  videoWidth: number,
  videoHeight: number,
  mirrored: boolean
): void {
  ctx.clearRect(0, 0, canvasWidth, canvasHeight);
  if (!landmarks || landmarks.length < 33 || !videoWidth || !videoHeight) return;

  const scale = Math.max(canvasWidth / videoWidth, canvasHeight / videoHeight);
  const drawnW = videoWidth * scale;
  const drawnH = videoHeight * scale;
  const t: CoverTransform = {
    offsetX: (canvasWidth - drawnW) / 2,
    offsetY: (canvasHeight - drawnH) / 2,
    drawnW,
    drawnH,
  };

  drawSegments(ctx, landmarks, WHITE_SEGMENTS, '#FFFFFF', t, mirrored);
  drawSegments(ctx, landmarks, LEFT_SEGMENTS, '#00E676', t, mirrored);
  drawSegments(ctx, landmarks, RIGHT_SEGMENTS, '#FFEA00', t, mirrored);

  for (const lm of landmarks) {
    if (lm.visibility !== undefined && lm.visibility < 0.25) continue;
    const x = t.offsetX + (mirrored ? 1 - lm.x : lm.x) * t.drawnW;
    const y = t.offsetY + lm.y * t.drawnH;
    ctx.fillStyle = '#F25226';
    ctx.beginPath();
    ctx.arc(x, y, 4.5, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#FFFFFF';
    ctx.lineWidth = 1.5;
    ctx.stroke();
  }
}
