package io.bytestreme.sdrplayground.iq;

public class FIR {

    public static float[] lowPass(double sampleRate, double cutoffHz, int taps) {
        float[] coffs = new float[taps];
        double ft = cutoffHz / sampleRate;
        int middle = taps / 2;

        for (int i = 0; i < taps; i++) {
            if (i == middle) {
                coffs[i] = (float) (2 * ft);
            } else {
                double angle = 2 * Math.PI * ft * (i - middle);
                coffs[i] = (float) (Math.sin(angle) / (Math.PI * (i - middle)));
            }
            double window = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (taps - 1));
            coffs[i] *= (float) window;
        }

        float sum = 0;
        for (float c : coffs) {
            sum += c;
        }
        for (int i = 0; i < taps; i++) {
            coffs[i] /= sum;
        }
        return coffs;
    }
}