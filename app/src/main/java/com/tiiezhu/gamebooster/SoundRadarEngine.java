package com.tiiezhu.gamebooster;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Sound Radar Langkah Kaki:
 * Tangkap audio internal game via MediaProjection + AudioPlaybackCapture (Android 10+, tanpa mic, tanpa baca memori game).
 * Analisis stereo di thread latar: FFT 1024-titik Hann terpisah L/R pada 8 sub-pita 150-1800 Hz + pita referensi tinggi 2200-6000 Hz,
 * noise floor adaptif per pita + integrasi ambang kalibrasi per pita, keseimbangan L/R berbobot + cross-correlation ITD dengan histeresis,
 * perkiraan jarak (Dekat/Sedang/Jauh) dari energi + rolloff frekuensi tinggi, serta penolakan ledakan broadband (tembakan) & suara stabil (>280ms).
 */
public class SoundRadarEngine {

    public interface Listener {
        void onUpdate(Snapshot snapshot);
        void onStopped(String reason);
    }

    public static final int DIR_NONE = 0;
    public static final int DIR_LEFT = 1;
    public static final int DIR_CENTER = 2;
    public static final int DIR_RIGHT = 3;

    public static final int DIST_NONE = 0;
    public static final int DIST_NEAR = 1;
    public static final int DIST_MID = 2;
    public static final int DIST_FAR = 3;

    public static final class Snapshot {
        public final int direction;
        public final int distance;      // DIST_NONE / DIST_NEAR / DIST_MID / DIST_FAR
        public final float distanceScore; // 0.0 (jauh) .. 1.0 (dekat)
        public final float pan;         // -1.0 (kiri) .. 0.0 (tengah) .. +1.0 (kanan)
        public final float intensity;   // 0.0 .. 1.0
        public final float leftBar;     // 0.0 .. 1.0
        public final float centerBar;   // 0.0 .. 1.0
        public final float rightBar;    // 0.0 .. 1.0
        public final boolean onset;
        public final int sampleRate;
        public final String status;
        public final float liveLevel;   // 0.0 .. 1.0 meter level audio real-time
        public final boolean sustainedSuppressed;
        public final boolean broadbandRejected;

        public Snapshot(int direction, float pan, float intensity,
                        float leftBar, float centerBar, float rightBar,
                        boolean onset, int sampleRate, String status) {
            this(direction, DIST_NONE, 0f, pan, intensity, leftBar, centerBar, rightBar,
                onset, sampleRate, status, 0f, false, false);
        }

        public Snapshot(int direction, int distance, float distanceScore,
                        float pan, float intensity,
                        float leftBar, float centerBar, float rightBar,
                        boolean onset, int sampleRate, String status,
                        float liveLevel, boolean sustainedSuppressed, boolean broadbandRejected) {
            this.direction = direction;
            this.distance = distance;
            this.distanceScore = distanceScore;
            this.pan = pan;
            this.intensity = intensity;
            this.leftBar = leftBar;
            this.centerBar = centerBar;
            this.rightBar = rightBar;
            this.onset = onset;
            this.sampleRate = sampleRate;
            this.status = status;
            this.liveLevel = liveLevel;
            this.sustainedSuppressed = sustainedSuppressed;
            this.broadbandRejected = broadbandRejected;
        }
    }

    /** Spesifikasi murni Java (dapat diverifikasi SelfCheck tanpa android.jar). */
    public static final class Spec {
        public static final String TITLE = "Sound Radar Langkah Kaki";
        public static final String HONEST_PROTOTYPE_NOTE =
            "Prototipe — tidak bisa membedakan langkah kakimu sendiri, tembakan/kendaraan bisa salah baca, "
            + "delay ~0,1-0,2 detik; bila game melarang tangkap audio, radar hanya mendengar hening.";
        public static final String CAPTURE_TECH_NOTE =
            "Audio internal via MediaProjection + AudioPlaybackCapture (Android 10+, tanpa mic, tanpa baca memori game).";
        public static final String DISTANCE_HONEST_LABEL = "Perkiraan jarak";
        public static final String BTN_START = "Mulai Radar";
        public static final String BTN_STOP = "Berhenti Radar";

        public static final String PREF_SENSITIVITY = "sound_radar_sens";
        public static final float MIN_SENSITIVITY = 0.20f;
        public static final float MAX_SENSITIVITY = 1.00f;
        public static final float DEFAULT_SENSITIVITY = 0.60f;

        public static final float BAND_LOW_HZ = 150f;
        public static final float BAND_HIGH_HZ = 1800f;
        public static final float HIGH_REF_LOW_HZ = 2200f;
        public static final float HIGH_REF_HIGH_HZ = 6000f;
        public static final int BAND_COUNT = 8;
        public static final float PAN_ENTER_DEADZONE = 0.16f;
        public static final float PAN_EXIT_DEADZONE = 0.09f;
        public static final int DEFAULT_SAMPLE_RATE = 44100;
        public static final int CHUNK_FRAMES = 1024; // ~23ms per chunk @ 44.1 kHz
        public static final int MAX_STEP_EVENTS = 8;
        public static final long STEP_LOG_COOLDOWN_MS = 180L;

        public static float clampSensitivity(float v) {
            if (Float.isNaN(v)) return DEFAULT_SENSITIVITY;
            if (v < MIN_SENSITIVITY) return MIN_SENSITIVITY;
            if (v > MAX_SENSITIVITY) return MAX_SENSITIVITY;
            return v;
        }

        public static int sensitivityToProgress(float sens) {
            float s = clampSensitivity(sens);
            return Math.round((s - MIN_SENSITIVITY) * 100f);
        }

        public static float progressToSensitivity(int progress) {
            int p = progress < 0 ? 0 : (progress > 80 ? 80 : progress);
            return clampSensitivity(MIN_SENSITIVITY + p / 100f);
        }

        public static String directionLabel(int dir) {
            switch (dir) {
                case DIR_LEFT: return "Kiri";
                case DIR_CENTER: return "Tengah";
                case DIR_RIGHT: return "Kanan";
                default: return "Hening";
            }
        }

        public static String distanceLabel(int dist) {
            switch (dist) {
                case DIST_NEAR: return "Dekat";
                case DIST_MID: return "Sedang";
                case DIST_FAR: return "Jauh";
                default: return "-";
            }
        }

        public static int classifyDistance(float score) {
            if (score <= 0f) return DIST_NONE;
            if (score >= 0.56f) return DIST_NEAR;
            if (score >= 0.27f) return DIST_MID;
            return DIST_FAR;
        }

        public static String formatStepEvent(int dir, long epochMs) {
            return formatStepEvent(dir, DIST_NONE, epochMs);
        }

        public static String formatStepEvent(int dir, int dist, long epochMs) {
            if (dir == DIR_NONE) return "";
            String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(epochMs));
            String distPart = dist != DIST_NONE ? (" (" + distanceLabel(dist) + ")") : "";
            return "Langkah " + directionLabel(dir) + distPart + " " + ts;
        }
    }

    /** Ring buffer in-memory untuk log event langkah kaki terakhir (tidak ditulis ke disk). */
    public static final class StepEventLog {
        private final List<String> entries = new ArrayList<String>(Spec.MAX_STEP_EVENTS);
        private long lastEventMs = 0L;

        public synchronized boolean record(int dir, long epochMs) {
            return record(dir, DIST_NONE, epochMs);
        }

        public synchronized boolean record(int dir, int dist, long epochMs) {
            if (dir == DIR_NONE) return false;
            if (lastEventMs > 0L && (epochMs - lastEventMs) < Spec.STEP_LOG_COOLDOWN_MS) {
                return false;
            }
            lastEventMs = epochMs;
            String line = Spec.formatStepEvent(dir, dist, epochMs);
            if (line.isEmpty()) return false;
            entries.add(0, line);
            while (entries.size() > Spec.MAX_STEP_EVENTS) {
                entries.remove(entries.size() - 1);
            }
            return true;
        }

        public synchronized List<String> snapshot() {
            if (entries.isEmpty()) return Collections.emptyList();
            return new ArrayList<String>(entries);
        }

        public synchronized void clear() {
            entries.clear();
            lastEventMs = 0L;
        }
    }

    /**
     * Penganalisis stereo pita langkah kaki (murni Java, tanpa alokasi per frame):
     * - FFT 1024-titik berjendela Hann terpisah L & R, 8 sub-pita 150-1800 Hz + pita referensi tinggi 2200-6000 Hz.
     * - Noise floor adaptif per pita + integrasi ambang per pita dari Kalibrasi No. 10.
     * - Arah L/Tengah/R dari keseimbangan energi per pita berbobot + cross-correlation ITD + histeresis stabil.
     * - Perkiraan jarak (Dekat/Sedang/Jauh) dari energi relatif + rolloff frekuensi tinggi.
     * - Penolakan ledakan broadband (tembakan/ledakan) + penahanan suara stabil (>280ms).
     * shortcut: analisis spektral + durasi tanpa model ML audio, akurasi bergantung pada mixing stereo tiap game.
     */
    public static final class Analyzer {
        private static final int FFT_SIZE = Spec.CHUNK_FRAMES;
        private static final float[] BAND_EDGES_HZ = {
            150f, 250f, 380f, 540f, 720f, 940f, 1180f, 1480f, 1800f
        };
        private static final float[] BAND_WEIGHTS = {
            0.75f, 1.05f, 1.25f, 1.30f, 1.25f, 1.10f, 0.95f, 0.80f
        };
        private static final int BAND_COUNT = Spec.BAND_COUNT;
        private static final float SUSTAINED_SUPPRESS_MS = 280f;
        private static final float TRANSIENT_MAX_MS = 190f;
        private static final int XCORR_MAX_LAG = 24; // ~0.54ms @ 44.1 kHz
        private static final int XCORR_STEP = 3;

        private final int sampleRate;
        private final float alphaHp;
        private final float alphaLp;
        private final float[] hann = new float[FFT_SIZE];
        private final int[] bitRev = new int[FFT_SIZE];
        private final float[] fftReL = new float[FFT_SIZE];
        private final float[] fftImL = new float[FFT_SIZE];
        private final float[] fftReR = new float[FFT_SIZE];
        private final float[] fftImR = new float[FFT_SIZE];
        private final float[] bpBufL = new float[FFT_SIZE];
        private final float[] bpBufR = new float[FFT_SIZE];
        private final int[] bandStartBin = new int[BAND_COUNT];
        private final int[] bandEndBin = new int[BAND_COUNT];
        private final int highRefStartBin;
        private final int highRefEndBin;
        private final float[] prevBandMag = new float[BAND_COUNT];
        private final float[] bandNoiseFloor = new float[BAND_COUNT];
        private final float[] calibBandFloor = new float[BAND_COUNT];

        private float prevInL = 0f, prevHpL = 0f, prevLpL = 0f;
        private float prevInR = 0f, prevHpR = 0f, prevLpR = 0f;

        private float noiseFloor = 0.0022f;
        private float fluxBaseline = 0.0022f;
        private float sustainedMs = 0f;
        private float transientRunMs = 0f;
        private float broadbandMs = 0f;
        private float holdLeft = 0f;
        private float holdCenter = 0f;
        private float holdRight = 0f;
        private float holdIntensity = 0f;
        private float holdPan = 0f;
        private float holdDistScore = 0f;
        private int holdDir = DIR_NONE;
        private int holdDist = DIST_NONE;

        public Analyzer(int sampleRate) {
            this.sampleRate = sampleRate > 8000 ? sampleRate : Spec.DEFAULT_SAMPLE_RATE;
            float dt = 1.0f / this.sampleRate;
            float rcHp = 1.0f / (float) (2.0 * Math.PI * Spec.BAND_LOW_HZ);
            float rcLp = 1.0f / (float) (2.0 * Math.PI * Spec.BAND_HIGH_HZ);
            this.alphaHp = rcHp / (rcHp + dt);
            this.alphaLp = dt / (rcLp + dt);

            int logN = Integer.numberOfTrailingZeros(FFT_SIZE);
            for (int i = 0; i < FFT_SIZE; i++) {
                hann[i] = (float) (0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / (FFT_SIZE - 1)));
                int rev = 0;
                int v = i;
                for (int b = 0; b < logN; b++) {
                    rev = (rev << 1) | (v & 1);
                    v >>>= 1;
                }
                bitRev[i] = rev;
            }

            float binHz = (float) this.sampleRate / (float) FFT_SIZE;
            int maxBin = (FFT_SIZE / 2) - 1;
            for (int b = 0; b < BAND_COUNT; b++) {
                int lo = Math.max(1, Math.round(BAND_EDGES_HZ[b] / binHz));
                int hi = Math.min(maxBin, Math.max(lo, Math.round(BAND_EDGES_HZ[b + 1] / binHz)));
                bandStartBin[b] = lo;
                bandEndBin[b] = hi;
                bandNoiseFloor[b] = 0.0018f;
                calibBandFloor[b] = 0f;
            }
            this.highRefStartBin = Math.max(1, Math.min(maxBin, Math.round(Spec.HIGH_REF_LOW_HZ / binHz)));
            this.highRefEndBin = Math.max(this.highRefStartBin, Math.min(maxBin, Math.round(Spec.HIGH_REF_HIGH_HZ / binHz)));
        }

        /** Terapkan lantai kebisingan per pita hasil Kalibrasi No. 10 (8 elemen, 0 bila belum dikalibrasi). */
        public void setCalibratedBandFloors(float[] floors) {
            for (int b = 0; b < BAND_COUNT; b++) {
                float v = (floors != null && b < floors.length && !Float.isNaN(floors[b]) && floors[b] > 0f)
                    ? Math.min(0.25f, floors[b]) : 0f;
                calibBandFloor[b] = v;
                if (v > bandNoiseFloor[b]) {
                    bandNoiseFloor[b] = v;
                }
            }
        }

        public void reset() {
            prevInL = prevHpL = prevLpL = 0f;
            prevInR = prevHpR = prevLpR = 0f;
            noiseFloor = 0.0022f;
            fluxBaseline = 0.0022f;
            sustainedMs = 0f;
            transientRunMs = 0f;
            broadbandMs = 0f;
            holdLeft = holdCenter = holdRight = holdIntensity = holdPan = holdDistScore = 0f;
            holdDir = DIR_NONE;
            holdDist = DIST_NONE;
            for (int b = 0; b < BAND_COUNT; b++) {
                prevBandMag[b] = 0f;
                bandNoiseFloor[b] = Math.max(0.0018f, calibBandFloor[b]);
            }
        }

        /** Hitung magnitudo 8 sub-pita langkah untuk satu chunk (dipakai juga oleh Kalibrasi No. 10). */
        public void measureBands(short[] interleaved, int sampleCount, float[] outBands) {
            if (outBands == null || outBands.length < BAND_COUNT) return;
            for (int b = 0; b < BAND_COUNT; b++) outBands[b] = 0f;
            int frames = (interleaved != null && sampleCount >= 2)
                ? Math.min(interleaved.length, sampleCount) / 2
                : 0;
            if (frames <= 0) return;

            for (int i = 0; i < FFT_SIZE; i++) {
                fftReL[i] = 0f;
                fftImL[i] = 0f;
            }
            int limit = Math.min(frames, FFT_SIZE);
            for (int i = 0; i < limit; i++) {
                float mono = 0.5f * ((interleaved[i * 2] / 32768f) + (interleaved[i * 2 + 1] / 32768f));
                fftReL[bitRev[i]] = mono * hann[i];
            }
            runFftInPlace(fftReL, fftImL);
            float norm = 1.0f / (FFT_SIZE * 0.25f);
            for (int b = 0; b < BAND_COUNT; b++) {
                outBands[b] = bandMagnitude(fftReL, fftImL, bandStartBin[b], bandEndBin[b], norm);
            }
        }

        /** Proses buffer PCM 16-bit stereo interleaved (L, R, L, R, ...). */
        public Snapshot analyzeStereo(short[] interleaved, int sampleCount, float sensitivity) {
            int frames = (interleaved != null && sampleCount >= 2)
                ? Math.min(interleaved.length, sampleCount) / 2
                : 0;
            if (frames <= 0) {
                return new Snapshot(DIR_NONE, DIST_NONE, 0f, 0f, 0f, 0f, 0f, 0f, false, sampleRate, "Aktif", 0f, false, false);
            }

            float sens = Spec.clampSensitivity(sensitivity);
            double sumSqL = 0.0;
            double sumSqR = 0.0;

            for (int i = 0; i < FFT_SIZE; i++) {
                fftReL[i] = 0f;
                fftImL[i] = 0f;
                fftReR[i] = 0f;
                fftImR[i] = 0f;
            }

            int bpLen = Math.min(frames, FFT_SIZE);
            for (int i = 0; i < frames; i++) {
                float xL = interleaved[i * 2] / 32768f;
                float xR = interleaved[i * 2 + 1] / 32768f;

                float hpL = alphaHp * (prevHpL + xL - prevInL);
                prevInL = xL;
                prevHpL = hpL;
                float bpL = prevLpL + alphaLp * (hpL - prevLpL);
                prevLpL = bpL;

                float hpR = alphaHp * (prevHpR + xR - prevInR);
                prevInR = xR;
                prevHpR = hpR;
                float bpR = prevLpR + alphaLp * (hpR - prevLpR);
                prevLpR = bpR;

                sumSqL += (double) bpL * (double) bpL;
                sumSqR += (double) bpR * (double) bpR;

                if (i < FFT_SIZE) {
                    bpBufL[i] = bpL;
                    bpBufR[i] = bpR;
                    int rev = bitRev[i];
                    float w = hann[i];
                    fftReL[rev] = xL * w;
                    fftReR[rev] = xR * w;
                }
            }

            float rmsL = (float) Math.sqrt(sumSqL / frames);
            float rmsR = (float) Math.sqrt(sumSqR / frames);
            float energy = 0.5f * (rmsL + rmsR);
            float liveLevel = clamp01(energy * 6.5f);

            runFftInPlace(fftReL, fftImL);
            runFftInPlace(fftReR, fftImR);

            float norm = 1.0f / (FFT_SIZE * 0.25f);
            float bandFloorMult = 1.48f - (sens * 0.28f); // 1.42 @ 20% -> 1.31 @ 60% -> 1.20 @ 100%

            float flux = 0f;
            float weightedSpec = 0f;
            float footstepBandMag = 0f;
            float lowFootMag = 0f;
            float highFootMag = 0f;
            float stereoWeightL = 0f;
            float stereoWeightR = 0f;
            int activeBandsAboveFloor = 0;

            for (int b = 0; b < BAND_COUNT; b++) {
                int lo = bandStartBin[b];
                int hi = bandEndBin[b];
                float magL = bandMagnitude(fftReL, fftImL, lo, hi, norm);
                float magR = bandMagnitude(fftReR, fftImR, lo, hi, norm);
                float magM = 0.5f * (magL + magR);
                float w = BAND_WEIGHTS[b];
                float effFloor = Math.max(bandNoiseFloor[b], calibBandFloor[b]);

                footstepBandMag += magM;
                weightedSpec += magM * w;
                if (b < 4) lowFootMag += magM;
                else highFootMag += magM;

                float posDiff = magM - prevBandMag[b];
                boolean bandAbove = magM >= effFloor * bandFloorMult;
                if (bandAbove) activeBandsAboveFloor++;

                if (posDiff > 0f && magM >= effFloor * 1.10f) {
                    flux += posDiff * w;
                    float excess = Math.max(0f, magM - effFloor);
                    float bw = w * (posDiff + 0.35f * excess);
                    stereoWeightL += magL * bw;
                    stereoWeightR += magR * bw;
                } else if (bandAbove) {
                    float excess = Math.max(0f, magM - effFloor);
                    stereoWeightL += magL * w * excess * 0.20f;
                    stereoWeightR += magR * w * excess * 0.20f;
                }
                prevBandMag[b] = magM;
            }

            float highRefL = bandMagnitude(fftReL, fftImL, highRefStartBin, highRefEndBin, norm);
            float highRefR = bandMagnitude(fftReR, fftImR, highRefStartBin, highRefEndBin, norm);
            float highRefMag = 0.5f * (highRefL + highRefR);

            float minEnergy = 0.0135f - (sens * 0.0105f); // 0.0114 @ 20% -> 0.0072 @ 60% -> 0.0030 @ 100%
            float minFlux = 0.0120f - (sens * 0.0085f);   // 0.0103 @ 20% -> 0.0069 @ 60% -> 0.0035 @ 100%
            float floorMult = 1.50f - (sens * 0.25f);
            float fluxRatioReq = 1.95f - (sens * 0.65f);

            float chunkMs = (frames * 1000f) / (float) sampleRate;
            float activeGate = Math.max(minEnergy * 0.78f, noiseFloor * 1.28f);
            boolean loudNow = energy >= activeGate;
            if (loudNow) {
                sustainedMs = Math.min(2000f, sustainedMs + chunkMs);
                transientRunMs = Math.min(2000f, transientRunMs + chunkMs);
            } else {
                sustainedMs = Math.max(0f, sustainedMs - chunkMs * 3.0f);
                transientRunMs = Math.max(0f, transientRunMs - chunkMs * 3.5f);
            }
            boolean isSustained = sustainedMs > SUSTAINED_SUPPRESS_MS;

            // Penolakan ledakan broadband / tembakan: energi pita tinggi (2200-6000 Hz) signifikan relatif terhadap pita langkah.
            float hfToFootRatio = highRefMag / (footstepBandMag + 1e-6f);
            boolean broadbandSpikeNow = highRefMag >= 0.010f && hfToFootRatio >= 0.34f;
            if (broadbandSpikeNow) {
                broadbandMs = Math.min(1000f, broadbandMs + chunkMs);
            } else {
                broadbandMs = Math.max(0f, broadbandMs - chunkMs * 1.6f);
            }
            boolean isBroadbandRejected = broadbandSpikeNow || broadbandMs > 18f;

            boolean energyOk = energy >= Math.max(minEnergy, noiseFloor * floorMult);
            boolean fluxOk = flux >= Math.max(minFlux, fluxBaseline * fluxRatioReq);
            boolean bandOk = activeBandsAboveFloor >= 1;
            boolean sharpTransient = weightedSpec > 1e-5f && (flux / weightedSpec) >= 0.32f;
            boolean durationOk = transientRunMs <= TRANSIENT_MAX_MS;

            boolean isOnset = !isSustained && !isBroadbandRejected && durationOk
                && energyOk && fluxOk && bandOk && sharpTransient;

            // Adaptasi noise floor per pita dan global (cepat turun saat sunyi, naik lambat saat non-onset).
            for (int b = 0; b < BAND_COUNT; b++) {
                float mag = prevBandMag[b];
                if (mag < bandNoiseFloor[b]) {
                    bandNoiseFloor[b] = bandNoiseFloor[b] * 0.86f + mag * 0.14f;
                } else if (!isOnset && !broadbandSpikeNow) {
                    float rise = isSustained ? 0.07f : 0.025f;
                    bandNoiseFloor[b] = bandNoiseFloor[b] * (1f - rise)
                        + Math.min(mag, bandNoiseFloor[b] * 1.75f) * rise;
                }
                float minBand = Math.max(0.0012f, calibBandFloor[b]);
                if (bandNoiseFloor[b] < minBand) bandNoiseFloor[b] = minBand;
            }

            if (energy < noiseFloor) {
                noiseFloor = noiseFloor * 0.86f + energy * 0.14f;
            } else if (!isOnset && !broadbandSpikeNow) {
                float rise = isSustained ? 0.08f : 0.03f;
                noiseFloor = noiseFloor * (1f - rise) + Math.min(energy, noiseFloor * 1.8f) * rise;
            }
            if (noiseFloor < 0.0015f) noiseFloor = 0.0015f;

            if (flux < fluxBaseline) {
                fluxBaseline = fluxBaseline * 0.85f + flux * 0.15f;
            } else if (!isOnset && !broadbandSpikeNow) {
                fluxBaseline = fluxBaseline * 0.95f + Math.min(flux, fluxBaseline * 1.6f) * 0.05f;
            }
            if (fluxBaseline < 0.0015f) fluxBaseline = 0.0015f;

            // Peluruhan cepat saat suara stabil atau ledakan tembakan ditolak agar indikator tidak bertahan palsu.
            float decay = (isSustained || isBroadbandRejected) ? 0.42f : 0.78f;
            holdLeft *= decay;
            holdCenter *= decay;
            holdRight *= decay;
            holdIntensity *= decay;

            if (isOnset) {
                float ildPan = (stereoWeightL + stereoWeightR > 1e-6f)
                    ? ((stereoWeightR - stereoWeightL) / (stereoWeightL + stereoWeightR + 1e-6f))
                    : ((rmsR - rmsL) / (rmsL + rmsR + 1e-6f));
                float itdPan = estimateItdPan(bpBufL, bpBufR, bpLen);
                float rawPan = Math.abs(ildPan) >= 0.35f
                    ? clampNeg1To1(0.90f * ildPan + 0.10f * itdPan)
                    : clampNeg1To1(0.75f * ildPan + 0.25f * itdPan);

                // Stabilisasi arah: lompat langsung dari hening, haluskan saat hold masih aktif.
                float smoothedPan = (holdDir == DIR_NONE || holdIntensity < 0.10f)
                    ? rawPan
                    : clampNeg1To1(holdPan * 0.40f + rawPan * 0.60f);

                int dir = classifyDirectionWithHysteresis(smoothedPan, holdDir);

                float gain = 3.2f + sens * 6.5f;
                float rawInt = clamp01(Math.max(energy, flux * 0.72f) * gain + 0.18f);

                float lScore = clamp01(rmsL * gain * (dir == DIR_LEFT ? 1.25f : 0.70f));
                float rScore = clamp01(rmsR * gain * (dir == DIR_RIGHT ? 1.25f : 0.70f));
                float cScore = clamp01(Math.min(rmsL, rmsR) * gain * (dir == DIR_CENTER ? 1.35f : 0.60f));

                // Perkiraan jarak: kombinasi energi relatif + rolloff frekuensi tinggi dalam pita langkah.
                float energyNorm = clamp01((energy - minEnergy) / 0.11f);
                float hfRollRatio = highFootMag / (lowFootMag + highFootMag + 1e-6f);
                float distScore = clamp01(0.62f * energyNorm + 0.38f * clamp01(hfRollRatio * 1.65f));
                if (distScore < 0.08f) distScore = 0.08f;

                if (lScore > holdLeft) holdLeft = lScore;
                if (cScore > holdCenter) holdCenter = cScore;
                if (rScore > holdRight) holdRight = rScore;
                holdIntensity = Math.max(holdIntensity, rawInt);
                holdPan = smoothedPan;
                holdDir = dir;
                holdDistScore = (holdDist == DIST_NONE) ? distScore : (holdDistScore * 0.35f + distScore * 0.65f);
                holdDist = Spec.classifyDistance(holdDistScore);
            }

            if (holdIntensity < 0.06f) {
                holdDir = DIR_NONE;
                holdDist = DIST_NONE;
                holdDistScore = 0f;
                holdIntensity = 0f;
                holdPan = 0f;
                holdLeft = holdCenter = holdRight = 0f;
            }

            String st = isBroadbandRejected
                ? "Ledakan/tembakan ditolak"
                : (isSustained ? "Suara stabil ditahan" : "Aktif");
            return new Snapshot(
                holdDir, holdDist, clamp01(holdDistScore),
                holdPan, clamp01(holdIntensity),
                clamp01(holdLeft), clamp01(holdCenter), clamp01(holdRight),
                isOnset, sampleRate, st, liveLevel, isSustained, isBroadbandRejected
            );
        }

        private static int classifyDirectionWithHysteresis(float pan, int prevDir) {
            if (prevDir == DIR_LEFT) {
                if (pan > Spec.PAN_ENTER_DEADZONE) return DIR_RIGHT;
                return pan < -Spec.PAN_EXIT_DEADZONE ? DIR_LEFT : DIR_CENTER;
            }
            if (prevDir == DIR_RIGHT) {
                if (pan < -Spec.PAN_ENTER_DEADZONE) return DIR_LEFT;
                return pan > Spec.PAN_EXIT_DEADZONE ? DIR_RIGHT : DIR_CENTER;
            }
            if (pan < -Spec.PAN_ENTER_DEADZONE) return DIR_LEFT;
            if (pan > Spec.PAN_ENTER_DEADZONE) return DIR_RIGHT;
            return DIR_CENTER;
        }

        /** Cross-correlation lag pendek antara kanal L & R untuk membantu estimasi arah pan. */
        private static float estimateItdPan(float[] left, float[] right, int len) {
            if (len < XCORR_MAX_LAG * 4) return 0f;
            double eL = 0.0, eR = 0.0;
            int start = XCORR_MAX_LAG;
            int end = len - XCORR_MAX_LAG;
            for (int i = start; i < end; i += 2) {
                eL += left[i] * left[i];
                eR += right[i] * right[i];
            }
            double denom = Math.sqrt(eL * eR);
            if (denom < 1e-6) return 0f;

            double bestCorr = -1.0;
            int bestLag = 0;
            for (int lag = -XCORR_MAX_LAG; lag <= XCORR_MAX_LAG; lag += XCORR_STEP) {
                double sum = 0.0;
                for (int i = start; i < end; i += 2) {
                    sum += left[i] * right[i + lag];
                }
                double c = sum / denom;
                if (c > bestCorr) {
                    bestCorr = c;
                    bestLag = lag;
                }
            }
            if (bestCorr < 0.35) return 0f;
            // lag < 0 berarti sinyal tiba lebih dulu di kanan (right leads); lag > 0 berarti kiri lebih dulu.
            return clampNeg1To1((-bestLag / (float) XCORR_MAX_LAG) * (float) bestCorr);
        }

        private static float bandMagnitude(float[] re, float[] im, int lo, int hi, float norm) {
            double magSq = 0.0;
            for (int k = lo; k <= hi; k++) {
                double r = re[k];
                double m = im[k];
                magSq += r * r + m * m;
            }
            return (float) Math.sqrt(magSq) * norm;
        }

        private static void runFftInPlace(float[] re, float[] im) {
            int n = re.length;
            for (int len = 2; len <= n; len <<= 1) {
                double ang = -2.0 * Math.PI / len;
                float wLenRe = (float) Math.cos(ang);
                float wLenIm = (float) Math.sin(ang);
                int half = len >>> 1;
                for (int i = 0; i < n; i += len) {
                    float wRe = 1f;
                    float wIm = 0f;
                    for (int j = 0; j < half; j++) {
                        int u = i + j;
                        int v = u + half;
                        float tRe = re[v] * wRe - im[v] * wIm;
                        float tIm = re[v] * wIm + im[v] * wRe;
                        re[v] = re[u] - tRe;
                        im[v] = im[u] - tIm;
                        re[u] += tRe;
                        im[u] += tIm;
                        float nextRe = wRe * wLenRe - wIm * wLenIm;
                        wIm = wRe * wLenIm + wIm * wLenRe;
                        wRe = nextRe;
                    }
                }
            }
        }

        private static float clamp01(float v) {
            return v < 0f ? 0f : (v > 1f ? 1f : v);
        }

        private static float clampNeg1To1(float v) {
            return v < -1f ? -1f : (v > 1f ? 1f : v);
        }
    }

    /** Diagnostik Kalibrasi Sound Radar (No. 10, murni Java + runner AudioPlaybackCapture + lantai per pita). */
    public static final class Calibration {
        public static final String TITLE = "Kalibrasi Sound Radar";
        public static final String BTN_START = "Mulai Kalibrasi (3 dtk)";
        public static final String BTN_APPLY_REC = "Terapkan Sensitivitas Rekomendasi";
        public static final String PREF_LAST_TIME_MS = "sr_calib_time_ms";
        public static final String PREF_LAST_STATUS = "sr_calib_status";
        public static final String PREF_LAST_RMS = "sr_calib_rms";
        public static final String PREF_LAST_REC_SENS = "sr_calib_rec_sens";
        public static final String PREF_LAST_SUMMARY = "sr_calib_summary";
        public static final String PREF_BAND_FLOORS = "sr_calib_band_floors";

        public static final String STATUS_SILENT = "silent";
        public static final String STATUS_OK = "ok";
        public static final String STATUS_ERROR = "error";

        public static final long DURATION_MS = 2800L;
        public static final float SILENT_RMS_THRESHOLD = 0.0005f;
        public static final String BLOCKED_MESSAGE =
            "Game ini tidak mengizinkan tangkap audio di perangkat ini, Sound Radar tidak akan mendengar apa-apa";
        public static final String HONEST_NOTE =
            "Diagnostik singkat (~3 detik) untuk menguji apakah audio internal terbaca oleh AudioPlaybackCapture "
            + "dan menyimpan lantai kebisingan per pita 150-1800 Hz. Ini alat ukur, bukan perbaikan bila game memblokir tangkap audio.";

        public static final class Result {
            public final String status;
            public final float avgRms;
            public final float peakRms;
            public final float recommendedSens;
            public final long testedAtMs;
            public final String summary;
            public final float[] bandFloors;

            public Result(String status, float avgRms, float peakRms, float recommendedSens,
                          long testedAtMs, String summary) {
                this(status, avgRms, peakRms, recommendedSens, testedAtMs, summary, null);
            }

            public Result(String status, float avgRms, float peakRms, float recommendedSens,
                          long testedAtMs, String summary, float[] bandFloors) {
                this.status = status;
                this.avgRms = avgRms;
                this.peakRms = peakRms;
                this.recommendedSens = recommendedSens;
                this.testedAtMs = testedAtMs;
                this.summary = summary;
                this.bandFloors = bandFloors;
            }
        }

        public static String serializeBandFloors(float[] floors) {
            if (floors == null || floors.length < Spec.BAND_COUNT) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Spec.BAND_COUNT; i++) {
                if (i > 0) sb.append(',');
                float v = Float.isNaN(floors[i]) || floors[i] < 0f ? 0f : Math.min(0.25f, floors[i]);
                sb.append(String.format(Locale.US, "%.5f", v));
            }
            return sb.toString();
        }

        public static float[] parseBandFloors(String raw) {
            if (raw == null || raw.trim().isEmpty()) return null;
            String[] parts = raw.trim().split(",");
            if (parts.length < Spec.BAND_COUNT) return null;
            float[] out = new float[Spec.BAND_COUNT];
            for (int i = 0; i < Spec.BAND_COUNT; i++) {
                try {
                    float v = Float.parseFloat(parts[i].trim());
                    out[i] = (Float.isNaN(v) || v < 0f) ? 0f : Math.min(0.25f, v);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return out;
        }

        public static float computeRms(short[] pcm, int sampleCount) {
            if (pcm == null || sampleCount <= 0) return 0f;
            int n = Math.min(pcm.length, sampleCount);
            double sumSq = 0.0;
            for (int i = 0; i < n; i++) {
                double s = pcm[i] / 32768.0;
                sumSq += s * s;
            }
            return (float) Math.sqrt(sumSq / n);
        }

        public static float recommendSensitivity(float avgRms) {
            if (avgRms < 0.015f) return Spec.clampSensitivity(0.85f);
            if (avgRms < 0.040f) return Spec.clampSensitivity(0.70f);
            if (avgRms < 0.120f) return Spec.clampSensitivity(0.55f);
            return Spec.clampSensitivity(0.35f);
        }

        public static String levelLabel(float avgRms) {
            if (avgRms < 0.015f) return "Lemah";
            if (avgRms < 0.080f) return "Sedang";
            return "Kuat";
        }

        public static Result evaluate(float avgRms, float peakRms, int nonZeroChunks, int totalChunks, long testedAtMs) {
            return evaluate(avgRms, peakRms, nonZeroChunks, totalChunks, testedAtMs, null);
        }

        public static Result evaluate(float avgRms, float peakRms, int nonZeroChunks, int totalChunks,
                                      long testedAtMs, float[] bandFloors) {
            if (totalChunks <= 0) {
                return new Result(STATUS_ERROR, 0f, 0f, -1f, testedAtMs,
                    "Kalibrasi gagal: buffer audio internal tidak terbaca");
            }
            if (nonZeroChunks <= 0 || (peakRms < SILENT_RMS_THRESHOLD && avgRms < SILENT_RMS_THRESHOLD)) {
                return new Result(STATUS_SILENT, avgRms, peakRms, -1f, testedAtMs, BLOCKED_MESSAGE);
            }
            float rec = recommendSensitivity(avgRms);
            double db = 20.0 * Math.log10(Math.max(avgRms, 1e-6));
            String summary = String.format(Locale.US,
                "Audio terbaca · Level: %s (%.1f dBFS, RMS %.4f) · Rekomendasi sensitivitas: %d%%",
                levelLabel(avgRms), db, avgRms, Math.round(rec * 100f));
            return new Result(STATUS_OK, avgRms, peakRms, rec, testedAtMs, summary, bandFloors);
        }

        public static String formatTimestamp(long epochMs) {
            if (epochMs <= 0L) return "-";
            return new SimpleDateFormat("dd MMM HH:mm:ss", Locale.US).format(new Date(epochMs));
        }

        /** Integrasi hasil kalibrasi: pakai rekomendasi kalibrasi saat tersedia bila user belum override manual. */
        public static float resolveEffectiveSensitivity(boolean hasManualPref, float manualSens,
                                                        String calibStatus, float calibRecSens) {
            if (hasManualPref) {
                return Spec.clampSensitivity(manualSens);
            }
            if (STATUS_OK.equals(calibStatus) && calibRecSens >= Spec.MIN_SENSITIVITY && calibRecSens <= Spec.MAX_SENSITIVITY) {
                return Spec.clampSensitivity(calibRecSens);
            }
            return Spec.DEFAULT_SENSITIVITY;
        }

        public static String formatCardRecommendation(String calibStatus, float calibRecSens, long calibTimeMs) {
            if (STATUS_OK.equals(calibStatus) && calibRecSens > 0f) {
                int pct = Math.round(Spec.clampSensitivity(calibRecSens) * 100f);
                return "Kalibrasi: rekomendasi " + pct + "% + ambang per pita (" + formatTimestamp(calibTimeMs) + ")";
            }
            if (STATUS_SILENT.equals(calibStatus)) {
                return "Kalibrasi: game memblokir audio internal (buffer hening)";
            }
            return "Kalibrasi: belum dilakukan (uji lewat kartu Kalibrasi Sound Radar)";
        }
    }

    private final Listener listener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object stateLock = new Object();
    private volatile boolean running = false;
    private volatile float sensitivity = Spec.DEFAULT_SENSITIVITY;
    private volatile float[] calibratedBandFloors = null;
    private AudioRecord audioRecord;
    private Thread workerThread;

    public SoundRadarEngine(Listener listener) {
        this.listener = listener;
    }

    public void setSensitivity(float sens) {
        this.sensitivity = Spec.clampSensitivity(sens);
    }

    public void setCalibratedBandFloors(float[] floors) {
        this.calibratedBandFloors = floors;
    }

    public boolean isRunning() {
        return running;
    }

    /** Mulai tangkap audio internal via AudioPlaybackCaptureConfiguration (Android 10+, tanpa mikrofon). */
    public String start(MediaProjection projection, float initialSens) {
        stop(null);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return "AudioPlaybackCapture membutuhkan Android 10 (API 29) ke atas";
        }
        if (projection == null) {
            return "Sesi MediaProjection tidak tersedia";
        }
        this.sensitivity = Spec.clampSensitivity(initialSens);

        int[] candidateRates = new int[] { 44100, 48000 };
        AudioRecord rec = null;
        int chosenRate = 44100;
        String lastErr = "Gagal inisialisasi AudioRecord";

        for (int rate : candidateRates) {
            try {
                int minBuf = AudioRecord.getMinBufferSize(
                    rate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
                if (minBuf <= 0) continue;
                int chunkBytes = Spec.CHUNK_FRAMES * 4;
                int bufSize = Math.max(minBuf * 2, chunkBytes * 4);

                AudioPlaybackCaptureConfiguration captureConfig =
                    new AudioPlaybackCaptureConfiguration.Builder(projection)
                        .addMatchingUsage(AudioAttributes.USAGE_GAME)
                        .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                        .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                        .build();

                AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                    .build();

                AudioRecord cand = new AudioRecord.Builder()
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufSize)
                    .setAudioPlaybackCaptureConfig(captureConfig)
                    .build();

                if (cand.getState() == AudioRecord.STATE_INITIALIZED) {
                    rec = cand;
                    chosenRate = rate;
                    break;
                } else {
                    try { cand.release(); } catch (Throwable ignored) {}
                }
            } catch (SecurityException se) {
                lastErr = "Izin RECORD_AUDIO atau MediaProjection belum aktif: " + se.getMessage();
            } catch (Throwable t) {
                lastErr = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            }
        }

        if (rec == null) {
            return "Gagal mulai tangkap audio internal: " + lastErr;
        }

        try {
            rec.startRecording();
        } catch (Throwable t) {
            try { rec.release(); } catch (Throwable ignored) {}
            return "Gagal menjalankan AudioRecord: " + t.getMessage();
        }

        this.audioRecord = rec;
        this.running = true;
        final int finalRate = chosenRate;
        final AudioRecord finalRec = rec;

        workerThread = new Thread(new Runnable() {
            @Override public void run() {
                Analyzer analyzer = new Analyzer(finalRate);
                float[] lastAppliedFloors = calibratedBandFloors;
                if (lastAppliedFloors != null) {
                    analyzer.setCalibratedBandFloors(lastAppliedFloors);
                }
                short[] buf = new short[Spec.CHUNK_FRAMES * 2];
                long lastDispatchMs = 0L;
                while (running) {
                    float[] curFloors = calibratedBandFloors;
                    if (curFloors != lastAppliedFloors) {
                        lastAppliedFloors = curFloors;
                        analyzer.setCalibratedBandFloors(curFloors);
                    }
                    int read;
                    try {
                        read = finalRec.read(buf, 0, buf.length);
                    } catch (Throwable t) {
                        if (running) stop("Tangkap audio terhenti: " + t.getMessage());
                        break;
                    }
                    if (read < 0) {
                        if (running) stop("AudioRecord error kode " + read);
                        break;
                    }
                    if (read < 2) continue;

                    Snapshot snap = analyzer.analyzeStereo(buf, read, sensitivity);
                    long nowMs = System.currentTimeMillis();
                    if (snap.onset || (nowMs - lastDispatchMs) >= 70L) {
                        lastDispatchMs = nowMs;
                        dispatchSnapshot(snap);
                    }
                }
            }
        }, "LingXuanSoundRadar");
        workerThread.start();

        dispatchSnapshot(new Snapshot(DIR_NONE, 0f, 0f, 0f, 0f, 0f, false, finalRate, "Aktif"));
        return null;
    }

    /** Jalankan tes kalibrasi singkat AudioPlaybackCapture + ukur lantai per pita (panggil dari thread latar). */
    public static Calibration.Result runCalibrationCapture(MediaProjection projection, long durationMs) {
        long now = System.currentTimeMillis();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return new Calibration.Result(Calibration.STATUS_ERROR, 0f, 0f, -1f, now,
                "AudioPlaybackCapture membutuhkan Android 10 (API 29) ke atas");
        }
        if (projection == null) {
            return new Calibration.Result(Calibration.STATUS_ERROR, 0f, 0f, -1f, now,
                "Sesi MediaProjection tidak tersedia");
        }
        long dur = durationMs > 400L ? durationMs : Calibration.DURATION_MS;
        AudioRecord rec = null;
        int chosenRate = 44100;
        String lastErr = "Gagal inisialisasi AudioRecord";
        int[] candidateRates = new int[] { 44100, 48000 };
        for (int rate : candidateRates) {
            try {
                int minBuf = AudioRecord.getMinBufferSize(
                    rate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
                if (minBuf <= 0) continue;
                int chunkBytes = Spec.CHUNK_FRAMES * 4;
                int bufSize = Math.max(minBuf * 2, chunkBytes * 4);
                AudioPlaybackCaptureConfiguration captureConfig =
                    new AudioPlaybackCaptureConfiguration.Builder(projection)
                        .addMatchingUsage(AudioAttributes.USAGE_GAME)
                        .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                        .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                        .build();
                AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                    .build();
                AudioRecord cand = new AudioRecord.Builder()
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufSize)
                    .setAudioPlaybackCaptureConfig(captureConfig)
                    .build();
                if (cand.getState() == AudioRecord.STATE_INITIALIZED) {
                    rec = cand;
                    chosenRate = rate;
                    break;
                } else {
                    try { cand.release(); } catch (Throwable ignored) {}
                }
            } catch (SecurityException se) {
                lastErr = "Izin RECORD_AUDIO atau MediaProjection belum aktif: " + se.getMessage();
            } catch (Throwable t) {
                lastErr = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            }
        }
        if (rec == null) {
            return new Calibration.Result(Calibration.STATUS_ERROR, 0f, 0f, -1f, System.currentTimeMillis(),
                "Gagal mulai kalibrasi audio: " + lastErr);
        }

        short[] buf = new short[Spec.CHUNK_FRAMES * 2];
        Analyzer bandProbe = new Analyzer(chosenRate);
        float[] chunkBands = new float[Spec.BAND_COUNT];
        double[] bandSums = new double[Spec.BAND_COUNT];
        double rmsSum = 0.0;
        float peakRms = 0f;
        int totalChunks = 0;
        int nonZeroChunks = 0;
        try {
            rec.startRecording();
            long deadline = System.currentTimeMillis() + dur;
            while (System.currentTimeMillis() < deadline && !Thread.currentThread().isInterrupted()) {
                int read = rec.read(buf, 0, buf.length);
                if (read < 0) break;
                if (read < 2) continue;
                float chunkRms = Calibration.computeRms(buf, read);
                totalChunks++;
                rmsSum += chunkRms;
                if (chunkRms > peakRms) peakRms = chunkRms;
                if (chunkRms >= Calibration.SILENT_RMS_THRESHOLD) {
                    nonZeroChunks++;
                    bandProbe.measureBands(buf, read, chunkBands);
                    for (int b = 0; b < Spec.BAND_COUNT; b++) bandSums[b] += chunkBands[b];
                }
            }
        } catch (Throwable t) {
            String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            return new Calibration.Result(Calibration.STATUS_ERROR, 0f, 0f, -1f, System.currentTimeMillis(),
                "Kalibrasi audio terhenti: " + msg);
        } finally {
            try { rec.stop(); } catch (Throwable ignored) {}
            try { rec.release(); } catch (Throwable ignored) {}
        }
        float avgRms = totalChunks > 0 ? (float) (rmsSum / totalChunks) : 0f;
        float[] floors = null;
        if (nonZeroChunks > 0) {
            floors = new float[Spec.BAND_COUNT];
            for (int b = 0; b < Spec.BAND_COUNT; b++) {
                // Gunakan 65% rata-rata ambient sebagai lantai per pita agar langkah di atas ambient tetap terbaca.
                floors[b] = Math.min(0.25f, (float) ((bandSums[b] / nonZeroChunks) * 0.65));
            }
        }
        return Calibration.evaluate(avgRms, peakRms, nonZeroChunks, totalChunks, System.currentTimeMillis(), floors);
    }

    public void stop(final String reason) {
        boolean wasRunning;
        AudioRecord rec;
        Thread t;
        synchronized (stateLock) {
            wasRunning = running;
            running = false;
            rec = audioRecord;
            audioRecord = null;
            t = workerThread;
            workerThread = null;
        }
        if (rec != null) {
            try { rec.stop(); } catch (Throwable ignored) {}
        }
        if (t != null && t != Thread.currentThread()) {
            try { t.interrupt(); } catch (Throwable ignored) {}
            try { t.join(250L); } catch (InterruptedException ignored) {}
        }
        if (rec != null) {
            try { rec.release(); } catch (Throwable ignored) {}
        }
        if (wasRunning && reason != null && listener != null) {
            mainHandler.post(new Runnable() {
                @Override public void run() { listener.onStopped(reason); }
            });
        }
    }

    private void dispatchSnapshot(final Snapshot snap) {
        if (listener == null) return;
        mainHandler.post(new Runnable() {
            @Override public void run() {
                if (running) listener.onUpdate(snap);
            }
        });
    }
}
