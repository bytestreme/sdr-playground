package io.bytestreme.sdrplayground.iq;

public class AudioResampler {

    private final float[] antiAliasCoeffs;
    private float[] history;

    public AudioResampler(double inputRate, int decimationFactor) {
        // antialias
        double outputRate = inputRate / decimationFactor;
        this.antiAliasCoeffs = FIR.lowPass(inputRate, outputRate * 0.45, 64);
        this.history = new float[antiAliasCoeffs.length];
    }

    public float[] resample(float[] input, int factor) {
        int outLen = input.length / factor;
        float[] filtered = new float[input.length];

        // fir with prev history
        for (int i = 0; i < input.length; i++) {
            float sum = 0;
            for (int k = 0; k < antiAliasCoeffs.length; k++) {
                int idx = i - k;
                if (idx >= 0) {
                    sum += input[idx] * antiAliasCoeffs[k];
                } else {
                    int hIdx = history.length + idx;
                    if (hIdx >= 0) sum += history[hIdx] * antiAliasCoeffs[k];
                }
            }
            filtered[i] = sum;
        }

        // checkpoint for next
        int copyLen = Math.min(input.length, antiAliasCoeffs.length);
        System.arraycopy(input, input.length - copyLen, history, history.length - copyLen, copyLen);

        // dec
        float[] output = new float[outLen];
        for (int i = 0; i < outLen; i++) {
            output[i] = filtered[i * factor];
        }
        return output;
    }
}
