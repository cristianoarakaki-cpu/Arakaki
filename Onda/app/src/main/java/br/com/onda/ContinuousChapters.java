package br.com.onda;

import java.util.ArrayList;
import java.util.List;

/** Proposes boundaries when the spectral balance changes and stays different. */
final class ContinuousChapters {
    private static final int SIDE = 3;
    private static final long MIN_TRACK_MS = 30_000;
    private final double[][] history = new double[SIDE * 2][3];
    private final ArrayList<Long> cuts = new ArrayList<>();
    private long bucket = -1;
    private double power, fast, slow;
    private int samples, count;

    void window(long time, double energy, double fastChange, double slowChange) {
        long second = time / 1000;
        if (second != bucket) {
            if (samples > 0) finishBucket();
            if (second > bucket + 1) count = 0;
            bucket = second;
            power = fast = slow = 0;
            samples = 0;
        }
        power += energy;
        fast += fastChange;
        slow += slowChange;
        samples++;
    }

    private void finishBucket() {
        double[] row = history[count % history.length];
        row[0] = Math.log(Math.max(1e-6, power / samples));
        row[1] = Math.log(Math.max(.00001, fast / Math.max(.000001, power)));
        row[2] = Math.log(Math.max(.00001, slow / Math.max(.000001, power)));
        count++;
        if (count < history.length) return;
        long at = (bucket - SIDE + 1) * 1000;
        if (at - (cuts.isEmpty() ? 0 : cuts.get(cuts.size() - 1)) < MIN_TRACK_MS) return;
        double score = 0;
        for (int feature = 1; feature <= 2; feature++) {
            double old = 0, next = 0, oldMin = 100, oldMax = -100, nextMin = 100, nextMax = -100;
            for (int i = 0; i < SIDE; i++) {
                double a = history[(count + i) % history.length][feature];
                double b = history[(count + i + SIDE) % history.length][feature];
                old += a;
                next += b;
                oldMin = Math.min(oldMin, a);
                oldMax = Math.max(oldMax, a);
                nextMin = Math.min(nextMin, b);
                nextMax = Math.max(nextMax, b);
            }
            double separation = Math.max(nextMin - oldMax, oldMin - nextMax);
            if (separation > .45) score += Math.abs(next - old) / SIDE;
        }
        if (score >= 1.65 && row[0] > -10) cuts.add(at);
    }

    List<Long> merge(List<Long> pauses, long end) {
        ArrayList<Long> result = new ArrayList<>(pauses);
        for (long cut : cuts) {
            if (end - cut < MIN_TRACK_MS) continue;
            boolean near = false;
            for (long existing : result) if (Math.abs(existing - cut) < MIN_TRACK_MS) {
                near = true;
                break;
            }
            if (!near) result.add(cut);
        }
        java.util.Collections.sort(result);
        return result;
    }
}
