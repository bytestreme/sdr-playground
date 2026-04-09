package io.bytestreme.sdrplayground.iq;

public record IqChunk(float[] i, float[] q) {

    public static IqChunk fromUnsignedInterleavedIq(byte[] bytes) {
        int samples = bytes.length / 2;
        float[] i = new float[samples];
        float[] q = new float[samples];

        for (int s = 0, j = 0; s < samples; s++, j += 2) {
            int iu = bytes[j] & 0xFF;
            int qu = bytes[j + 1] & 0xFF;

            i[s] = (iu - 127.5f) / 127.5f;
            q[s] = (qu - 127.5f) / 127.5f;
        }
        return new IqChunk(i, q);
    }

}
