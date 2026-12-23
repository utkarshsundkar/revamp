import React, { useEffect, useRef, useState } from 'react';
import { FilesetResolver, PoseLandmarker } from '@mediapipe/tasks-vision';
import { FlipCameraIcon } from '../components/Icons';
import { findExerciseByName } from '../data/exercises';
import {
  addExerciseXp,
  addProfileXp,
  addWorkoutResult,
  getUserMetrics,
  updatePlanCompletion,
} from '../data/storage';
import {
  databaseNameToClassification,
  DURATION_POSE_CLASSES,
  exerciseNameToDisplay,
  PoseClassifierProcessor,
} from '../pose/poseClassifierProcessor';
import { drawPoseOverlay } from '../pose/poseOverlay';
import { PostureResult } from '../pose/types';
import { ScreenRoute, UserProfile } from '../types';
import { playRepBeep, speakCue, unlockIosAudio } from '../utils/audio';
import { isSecureOriginForCamera, requestScreenWakeLock } from '../utils/ios';
import { calculateCalories } from '../utils/metUtils';
import { calculateEarnedXp, isDurationExercise } from '../utils/xpManager';

interface WorkoutViewProps {
  user: UserProfile;
  exerciseName?: string;
  targetReps?: number;
  planId?: string;
  onNavigate: (route: ScreenRoute) => void;
}

function formatTimer(totalSec: number): string {
  const hrs = Math.floor(totalSec / 3600);
  const mins = Math.floor((totalSec % 3600) / 60);
  const secs = totalSec % 60;
  if (hrs > 0) {
    return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

function getConfidenceColor(conf: number): string {
  if (conf <= 0.6) return '#FF0909';
  if (conf <= 0.7) return '#F25226';
  if (conf <= 0.8) return '#F9FD2E';
  if (conf <= 0.9) return '#95FD2E';
  return '#00B312';
}

export const WorkoutView: React.FC<WorkoutViewProps> = ({
  user,
  exerciseName = 'Squat',
  targetReps = 10,
  planId,
  onNavigate,
}) => {
  const exInfo = findExerciseByName(exerciseName);
  const targetClassId = databaseNameToClassification(exInfo.name);
  const isHoldExercise = DURATION_POSE_CLASSES.has(targetClassId);

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const landmarkerRef = useRef<PoseLandmarker | null>(null);
  const processorRef = useRef<PoseClassifierProcessor | null>(null);
  const wakeLockRef = useRef<{ release: () => Promise<void> } | null>(null);
  const rafRef = useRef<number | null>(null);
  const isDetectingRef = useRef(false);
  const targetCompletedRef = useRef(false);
  const latestResultsRef = useRef<Map<string, PostureResult>>(new Map());
  const sessionXpRef = useRef(0);

  const [facingMode, setFacingMode] = useState<'user' | 'environment'>('user');
  const [modelReady, setModelReady] = useState(false);
  const [cameraReady, setCameraReady] = useState(false);
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [isRunning, setIsRunning] = useState(false);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [reps, setReps] = useState(0);
  const [confidence, setConfidence] = useState(0);
  const [sessionXp, setSessionXp] = useState(0);
  const [goalReached, setGoalReached] = useState(false);

  // Load MediaPipe PoseLandmarker + CSV PoseClassifierProcessor
  useEffect(() => {
    let cancelled = false;

    async function initPoseEngine() {
      try {
        const vision = await FilesetResolver.forVisionTasks('/mediapipe/wasm');
        let landmarker: PoseLandmarker;
        try {
          landmarker = await PoseLandmarker.createFromOptions(vision, {
            baseOptions: {
              modelAssetPath: '/mediapipe/pose_landmarker_lite.task',
              delegate: 'GPU',
            },
            runningMode: 'VIDEO',
            numPoses: 1,
            minPoseDetectionConfidence: 0.5,
            minPosePresenceConfidence: 0.5,
            minTrackingConfidence: 0.5,
          });
        } catch {
          // Fallback to CPU if WebGL GPU delegate isn't available on older iOS devices
          landmarker = await PoseLandmarker.createFromOptions(vision, {
            baseOptions: {
              modelAssetPath: '/mediapipe/pose_landmarker_lite.task',
              delegate: 'CPU',
            },
            runningMode: 'VIDEO',
            numPoses: 1,
          });
        }

        const processor = await PoseClassifierProcessor.create(
          [exInfo.name],
          (className, newReps) => {
            playRepBeep();
            const repXp = calculateEarnedXp(className, 1);
            addExerciseXp(className, repXp, user.id);
            addProfileXp(repXp, user.id);
            sessionXpRef.current += repXp;
            setSessionXp(sessionXpRef.current);
            setReps(newReps);

            if (!targetCompletedRef.current && targetReps > 0 && newReps >= targetReps) {
              targetCompletedRef.current = true;
              setGoalReached(true);
              speakCue(`${exerciseNameToDisplay(className)} exercise complete`);
              if (planId) {
                updatePlanCompletion(planId, true, Date.now());
              }
            }
          }
        );

        if (cancelled) {
          landmarker.close();
          return;
        }
        landmarkerRef.current = landmarker;
        processorRef.current = processor;
        setModelReady(true);
      } catch (err) {
        if (!cancelled) {
          setCameraError(
            err instanceof Error ? err.message : 'Failed to initialize AI pose model.'
          );
        }
      }
    }

    initPoseEngine();

    return () => {
      cancelled = true;
      landmarkerRef.current?.close();
      landmarkerRef.current = null;
    };
  }, [exInfo.name, planId, targetReps, user.id, user.isGuest]);

  // Start / switch iOS camera stream
  useEffect(() => {
    let cancelled = false;

    async function startCamera() {
      setCameraError(null);
      setCameraReady(false);

      if (!isSecureOriginForCamera() || !navigator.mediaDevices?.getUserMedia) {
        setCameraError(
          'iOS Safari requires HTTPS (or localhost) to access the camera. Open this PWA via an HTTPS URL or installed Home Screen app.'
        );
        return;
      }

      // Crucial for iOS Safari: stop previous tracks before requesting a different camera
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }

      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          audio: false,
          video: {
            facingMode: { ideal: facingMode },
            width: { ideal: 640 },
            height: { ideal: 480 },
          },
        });
        if (cancelled) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        streamRef.current = stream;
        const video = videoRef.current;
        if (video) {
          video.srcObject = stream;
          video.playsInline = true;
          video.muted = true;
          await video.play();
          setCameraReady(true);
        }
      } catch (err) {
        if (!cancelled) {
          setCameraError(
            err instanceof Error
              ? `Camera permission or hardware error: ${err.message}`
              : 'Unable to access camera. Allow Camera permission in iOS Settings -> Safari.'
          );
        }
      }
    }

    startCamera();

    return () => {
      cancelled = true;
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }
    };
  }, [facingMode]);

  // Workout elapsed seconds timer
  useEffect(() => {
    if (!isRunning) return;
    const id = window.setInterval(() => {
      setElapsedSec((prev) => prev + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [isRunning]);

  // Real-time Pose Detection loop
  useEffect(() => {
    isDetectingRef.current = isRunning;
    if (!isRunning || !modelReady || !cameraReady) {
      if (rafRef.current) {
        cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
      return;
    }

    let lastVideoTime = -1;

    const tick = () => {
      if (!isDetectingRef.current) return;
      const video = videoRef.current;
      const canvas = canvasRef.current;
      const landmarker = landmarkerRef.current;
      const processor = processorRef.current;

      if (video && canvas && landmarker && video.readyState >= 2) {
        const vw = video.videoWidth;
        const vh = video.videoHeight;
        const cw = canvas.clientWidth;
        const ch = canvas.clientHeight;
        if (canvas.width !== cw || canvas.height !== ch) {
          canvas.width = cw;
          canvas.height = ch;
        }

        if (video.currentTime !== lastVideoTime && vw > 0 && vh > 0) {
          lastVideoTime = video.currentTime;
          try {
            const res = landmarker.detectForVideo(video, performance.now());
            const landmarks = res.landmarks?.[0] ?? null;
            const ctx = canvas.getContext('2d');
            if (ctx) {
              drawPoseOverlay(
                ctx,
                landmarks,
                canvas.width,
                canvas.height,
                vw,
                vh,
                facingMode === 'user'
              );
            }

            if (landmarks && landmarks.length >= 33 && processor) {
              // Scale normalized [0..1] landmarks to pixel space (matching Android ML Kit aspect ratio)
              const pixelLandmarks = landmarks.map((lm) => ({
                x: lm.x * vw,
                y: lm.y * vh,
                z: lm.z * vw,
              }));
              const processed = processor.process(pixelLandmarks);
              latestResultsRef.current = processed.results;

              const targetRes = processed.results.get(targetClassId);
              if (targetRes) {
                setConfidence(targetRes.confidence);
              } else if (processed.activeClass === targetClassId) {
                setConfidence(processed.activeConfidence);
              }
            } else {
              setConfidence(0);
            }
          } catch {
            // Skip dropped frame
          }
        }
      }

      rafRef.current = requestAnimationFrame(tick);
    };

    rafRef.current = requestAnimationFrame(tick);

    return () => {
      if (rafRef.current) {
        cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
    };
  }, [isRunning, modelReady, cameraReady, facingMode, targetClassId]);

  // Cleanup WakeLock on unmount
  useEffect(() => {
    return () => {
      wakeLockRef.current?.release().catch(() => {});
    };
  }, []);

  const handleStart = async () => {
    unlockIosAudio();
    speakCue('Ready to start');
    setIsRunning(true);
    wakeLockRef.current = await requestScreenWakeLock();
  };

  const handleCancel = () => {
    isDetectingRef.current = false;
    setIsRunning(false);
    speakCue('Workout cancelled');
    wakeLockRef.current?.release().catch(() => {});
    onNavigate({ name: 'workout-cancelled' });
  };

  const handleComplete = () => {
    isDetectingRef.current = false;
    setIsRunning(false);
    speakCue('Workout complete');
    wakeLockRef.current?.release().catch(() => {});

    const durationMin = elapsedSec / 60;
    const metrics = getUserMetrics(user.id);
    const items: {
      exerciseName: string;
      displayName: string;
      reps: number;
      isDuration: boolean;
      calories: number;
      xp: number;
    }[] = [];

    const effectiveCount = isHoldExercise ? Math.max(1, elapsedSec) : reps;
    if (effectiveCount > 0) {
      const cals = calculateCalories(exInfo.name, reps, durationMin, metrics.weightKg);
      const isDur = isDurationExercise(exInfo.name);
      let finalXp = sessionXpRef.current;

      if (isDur) {
        const holdXp = calculateEarnedXp(exInfo.name, effectiveCount);
        addExerciseXp(targetClassId, holdXp, user.id);
        addProfileXp(holdXp, user.id);
        finalXp += holdXp;
      }

      addWorkoutResult(
        {
          exerciseName: targetClassId,
          repeatedCount: isDur ? effectiveCount : reps,
          confidence,
          timestamp: Date.now(),
          calorie: cals,
          workoutTimeInMin: Math.max(0.05, durationMin),
        },
        user.id
      );

      if (planId && (isDur || reps >= targetReps)) {
        updatePlanCompletion(planId, true, Date.now());
      }

      items.push({
        exerciseName: targetClassId,
        displayName: exInfo.name,
        reps: isDur ? effectiveCount : reps,
        isDuration: isDur,
        calories: cals,
        xp: finalXp,
      });
    }

    onNavigate({
      name: 'workout-completed',
      summary: {
        timer: formatTimer(elapsedSec),
        durationMin,
        items,
        totalCalories: items.reduce((s, i) => s + i.calories, 0),
        totalXp: items.reduce((s, i) => s + i.xp, 0),
      },
    });
  };

  return (
    <div className="workout-screen">
      {/* Video feed (mirrored cleanly in front-camera mode) */}
      <video
        ref={videoRef}
        playsInline
        muted
        autoPlay
        style={{
          position: 'absolute',
          inset: 0,
          width: '100%',
          height: '100%',
          objectFit: 'cover',
          transform: facingMode === 'user' ? 'scaleX(-1)' : 'none',
        }}
      />

      {/* Skeleton Overlay Canvas */}
      <canvas
        ref={canvasRef}
        style={{
          position: 'absolute',
          inset: 0,
          width: '100%',
          height: '100%',
          pointerEvents: 'none',
        }}
      />

      {/* Top HUD */}
      <div
        style={{
          position: 'relative',
          zIndex: 10,
          padding: `calc(12px + env(safe-area-inset-top)) 14px 12px`,
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-start',
          gap: 10,
        }}
      >
        <div
          className="brutalist-card"
          style={{
            padding: '8px 12px',
            background: 'rgba(234, 228, 217, 0.94)',
            boxShadow: 'var(--shadow-sm)',
          }}
        >
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--orange)' }}>
            {goalReached ? 'GOAL REACHED ✓' : 'TARGET EXERCISE'}
          </div>
          <div style={{ fontSize: 16, fontWeight: 700 }}>{exInfo.name.toUpperCase()}</div>
          <div style={{ fontSize: 11, color: '#444' }}>
            {isHoldExercise
              ? `Goal: ${targetReps}s hold`
              : `Goal: ${reps} / ${targetReps} reps`}
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 8 }}>
          <div
            className="brutalist-card"
            style={{
              padding: '8px 12px',
              background: '#111',
              color: '#fff',
              display: 'flex',
              alignItems: 'center',
              gap: 8,
              boxShadow: 'var(--shadow-sm)',
            }}
          >
            <span
              style={{
                width: 9,
                height: 9,
                borderRadius: '50%',
                background: isRunning ? '#FF0909' : '#888',
              }}
            />
            <span style={{ fontSize: 16, fontWeight: 700 }}>{formatTimer(elapsedSec)}</span>
          </div>

          {!isRunning && (
            <button
              type="button"
              onClick={() => setFacingMode((m) => (m === 'user' ? 'environment' : 'user'))}
              className="brutalist-btn brutalist-btn-white"
              style={{ padding: '8px 10px', fontSize: 11 }}
              aria-label="Flip camera"
            >
              <FlipCameraIcon />
              <span>{facingMode === 'user' ? 'FRONT' : 'BACK'}</span>
            </button>
          )}
        </div>
      </div>

      {/* Center Status / Camera Error */}
      <div
        style={{
          flex: 1,
          position: 'relative',
          zIndex: 10,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          padding: 20,
          pointerEvents: 'none',
        }}
      >
        {cameraError ? (
          <div
            className="brutalist-card"
            style={{ padding: 18, maxWidth: 340, textAlign: 'center', pointerEvents: 'auto' }}
          >
            <div style={{ fontSize: 15, fontWeight: 700, color: '#d92d20', marginBottom: 8 }}>
              CAMERA UNAVAILABLE
            </div>
            <p style={{ fontSize: 12, lineHeight: 1.5, margin: '0 0 14px' }}>{cameraError}</p>
            <button
              type="button"
              onClick={() => onNavigate({ name: 'home' })}
              className="brutalist-btn brutalist-btn-black"
            >
              GO HOME
            </button>
          </div>
        ) : !modelReady || !cameraReady ? (
          <div
            className="brutalist-card"
            style={{ padding: '14px 18px', background: 'rgba(255,255,255,0.94)' }}
          >
            <div style={{ fontSize: 13, fontWeight: 700 }}>
              {!cameraReady ? 'STARTING CAMERA...' : 'LOADING AI POSE MODEL...'}
            </div>
          </div>
        ) : null}
      </div>

      {/* Bottom Live Rep / Confidence HUD & Controls */}
      <div
        style={{
          position: 'relative',
          zIndex: 10,
          padding: `12px 14px calc(16px + env(safe-area-inset-bottom))`,
          background: 'linear-gradient(to top, rgba(17,17,17,0.9) 0%, rgba(17,17,17,0) 100%)',
        }}
      >
        {isRunning && (
          <div
            className="brutalist-card"
            style={{
              padding: '12px 14px',
              marginBottom: 12,
              background: 'rgba(234, 228, 217, 0.96)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: 12,
            }}
          >
            <div>
              <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>
                {isHoldExercise ? 'HOLD CONFIDENCE' : 'REPETITIONS'}
              </div>
              <div style={{ fontSize: 30, fontWeight: 700, lineHeight: 1.05 }}>
                {isHoldExercise ? `${Math.round(confidence * 100)}%` : reps}
              </div>
            </div>

            {isHoldExercise && (
              <div
                style={{
                  width: 34,
                  height: 34,
                  border: '2px solid #111',
                  background: getConfidenceColor(confidence),
                }}
              />
            )}

            <div style={{ textAlign: 'right' }}>
              <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>LIVE XP</div>
              <div style={{ fontSize: 20, fontWeight: 700, color: 'var(--orange)' }}>
                +{sessionXp} XP
              </div>
            </div>
          </div>
        )}

        {!isRunning ? (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 2fr', gap: 10 }}>
            <button
              type="button"
              onClick={() => onNavigate({ name: 'home' })}
              className="brutalist-btn brutalist-btn-white"
            >
              EXIT
            </button>
            <button
              type="button"
              disabled={!modelReady || !cameraReady}
              onClick={handleStart}
              className="brutalist-btn brutalist-btn-orange"
              style={{ opacity: !modelReady || !cameraReady ? 0.6 : 1 }}
            >
              {modelReady && cameraReady ? 'START WORKOUT' : 'LOADING AI...'}
            </button>
          </div>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.5fr', gap: 10 }}>
            <button
              type="button"
              onClick={handleCancel}
              className="brutalist-btn brutalist-btn-red"
            >
              CANCEL
            </button>
            <button
              type="button"
              onClick={handleComplete}
              className="brutalist-btn brutalist-btn-orange"
            >
              COMPLETE
            </button>
          </div>
        )}
      </div>
    </div>
  );
};

