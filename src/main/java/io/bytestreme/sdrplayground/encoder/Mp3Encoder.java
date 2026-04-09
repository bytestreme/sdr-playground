package io.bytestreme.sdrplayground.encoder;

import lombok.extern.slf4j.Slf4j;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;

import java.io.ByteArrayOutputStream;
import java.nio.FloatBuffer;

@Slf4j
public class Mp3Encoder implements AutoCloseable {

    private final FFmpegFrameRecorder recorder;
    private final ByteArrayOutputStream outputStream;
    private final int sampleRate;

    public Mp3Encoder(int sampleRate, int bitRate) {
        this.sampleRate = sampleRate;
        this.outputStream = new ByteArrayOutputStream();

        this.recorder = new FFmpegFrameRecorder(outputStream, 1);
        this.recorder.setAudioCodec(avcodec.AV_CODEC_ID_MP3);
        this.recorder.setSampleRate(sampleRate);
        this.recorder.setAudioBitrate(bitRate);
        this.recorder.setFormat("mp3");

        try {
            this.recorder.start();
        } catch (Exception e) {
            throw new RuntimeException("Unable to start FFmpeg JNI", e);
        }
    }

    public byte[] encode(float[] pcm) {
        try {

            for (int i = 0; i < pcm.length; i++) {
                pcm[i] = Math.min(1.0f, pcm[i]);
                pcm[i] = Math.max(-1.0f, pcm[i]);
            }

            FloatBuffer buffer = FloatBuffer.wrap(pcm);
            Frame frame = new Frame();
            frame.sampleRate = this.sampleRate;
            frame.audioChannels = 1;
            frame.samples = new FloatBuffer[]{buffer};

            //encoding
            recorder.record(frame);

            if (outputStream.size() > 0) {
                byte[] encodedMp3 = outputStream.toByteArray();
                outputStream.reset();
                return encodedMp3;
            }

            return new byte[0];
        } catch (Exception e) {
            log.error("Encoding error", e);
            return new byte[0];
        }
    }

    @Override
    public void close() throws Exception {
        recorder.stop();
        recorder.release();
    }
}