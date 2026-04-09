package io.bytestreme.sdrplayground.iq;

public class BandwidthTargetFrequencyFilter {

    private final float[] coefficients;

    private double phase = 0;
    private final double phaseStep;

    private final float[] historyI;
    private final float[] historyQ;

    public BandwidthTargetFrequencyFilter(double targetFreq,
                                          double centerFreq,
                                          double sampleRate) {
        double targetOffset = targetFreq - centerFreq;
        this.phaseStep = 2.0 * Math.PI * targetOffset / sampleRate;
        this.coefficients = FIR.lowPass(sampleRate, 100_000, 80);

        this.historyI = new float[coefficients.length];
        this.historyQ = new float[coefficients.length];
    }

    public IqChunk filter(IqChunk input) {
        int inLen = input.i().length;
        int decimationFactor = 5;
        int outLen = inLen / decimationFactor;

        float[] outI = new float[outLen];
        float[] outQ = new float[outLen];

        // shift
        float[] shiftedI = new float[inLen];
        float[] shiftedQ = new float[inLen];

        for (int n = 0; n < inLen; n++) {
            shiftedI[n] = (float) (input.i()[n] * Math.cos(phase) - input.q()[n] * Math.sin(phase));
            shiftedQ[n] = (float) (input.i()[n] * Math.sin(phase) + input.q()[n] * Math.cos(phase));

            phase += phaseStep;
            if (phase > Math.PI) {
                phase -= 2.0 * Math.PI;
            }
            if (phase < -Math.PI) {
                phase += 2.0 * Math.PI;
            }
        }

        // filter + dec
        for (int i = 0; i < outLen; i++) {
            int centerIdx = i * decimationFactor;
            float sumI = 0;
            float sumQ = 0;

            for (int k = 0; k < coefficients.length; k++) {
                int sampleIdx = centerIdx - k;

                // if negative, fallback to prev chunk
                if (sampleIdx >= 0) {
                    sumI += shiftedI[sampleIdx] * coefficients[k];
                    sumQ += shiftedQ[sampleIdx] * coefficients[k];
                } else {
                    int histIdx = historyI.length + sampleIdx;
                    if (histIdx >= 0) {
                        sumI += historyI[histIdx] * coefficients[k];
                        sumQ += historyQ[histIdx] * coefficients[k];
                    }
                }
            }
            outI[i] = sumI;
            outQ[i] = sumQ;
        }

        // update
        int srcPos = Math.max(0, inLen - coefficients.length);
        int len = Math.min(inLen, coefficients.length);

        System.arraycopy(shiftedI, srcPos, historyI, 0, len);
        System.arraycopy(shiftedQ, srcPos, historyQ, 0, len);

        return new IqChunk(outI, outQ);
    }
}