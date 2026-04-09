package io.bytestreme.sdrplayground.iq;

import lombok.Getter;

public class WfmDemodulator {

    public enum EmphasisStd {
        RU(75e-6);

        @Getter
        private final double tau;

        EmphasisStd(double tau) {
            this.tau = tau;
        }

    }

    private float lastI = 0f;
    private float lastQ = 0f;

    private final float deemphAlpha;
    private float deemphState = 0f;

    private float agcGain = 1.0f;
    private static final float AGC_TARGET = 0.5f;
    private static final float AGC_ATTACK = 0.001f;
    private static final float AGC_DECAY = 0.0001f;

    public WfmDemodulator(double sampleRate,
                          EmphasisStd emphasisStd) {
        double tau = emphasisStd.getTau();
        double dt = 1.0 / sampleRate;
        this.deemphAlpha = (float) (dt / (tau + dt));
    }

    public float[] demodulate(IqChunk chunk) {
        int len = chunk.i().length;
        float[] audio = new float[len];

        for (int i = 0; i < len; i++) {
            float currI = chunk.i()[i];
            float currQ = chunk.q()[i];

            float angle = (float) Math.atan2(
                    currI * lastQ - currQ * lastI,
                    currI * lastI + currQ * lastQ
            );

            deemphState += deemphAlpha * (angle - deemphState);

            // agc
            float absVal = Math.abs(deemphState);
            if (absVal > AGC_TARGET / agcGain) {
                agcGain -= AGC_ATTACK * (absVal * agcGain - AGC_TARGET);
            } else {
                agcGain += AGC_DECAY * (AGC_TARGET - absVal * agcGain);
            }
            agcGain = Math.max(0.1f, Math.min(agcGain, 50f));

            audio[i] = deemphState * agcGain;

            lastI = currI;
            lastQ = currQ;
        }
        return audio;
    }
}
