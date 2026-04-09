package io.bytestreme.sdrplayground.station;

import io.bytestreme.sdrplayground.iq.BandwidthTargetFrequencyFilter;
import io.bytestreme.sdrplayground.iq.IqChunk;
import io.bytestreme.sdrplayground.iq.WfmDemodulator;
import io.bytestreme.sdrplayground.iq.WfmDemodulator.EmphasisStd;
import io.bytestreme.sdrplayground.iq.AudioResampler;
import io.bytestreme.sdrplayground.encoder.Mp3Encoder;
import io.netty.buffer.PooledByteBufAllocator;
import lombok.Getter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.NettyDataBufferFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

public class SdrIQChunkRadioStation implements RadioStation {

    private static final NettyDataBufferFactory BUFFER_FACTORY =
            new NettyDataBufferFactory(PooledByteBufAllocator.DEFAULT);

    @Getter
    private final String name;
    private final Sinks.Many<byte[]> sink;
    private final BandwidthTargetFrequencyFilter frequencyFilter;
    private final WfmDemodulator demodulator;
    private final AudioResampler resampler;
    private final Mp3Encoder mp3Encoder;

    public SdrIQChunkRadioStation(String name,
                                  double targetFreq, double centerFreq,
                                  long sampleRate,
                                  EmphasisStd emphasisStd,
                                  Mp3Encoder mp3Encoder,
                                  double decimatedRate) {
        this.name = name;
        this.sink = Sinks.many().multicast().directBestEffort();
        this.frequencyFilter = new BandwidthTargetFrequencyFilter(targetFreq, centerFreq, sampleRate);
        this.demodulator = new WfmDemodulator(decimatedRate, emphasisStd);
        this.resampler = new AudioResampler(decimatedRate, 10);
        this.mp3Encoder = mp3Encoder;
    }

    @Override
    public void accept(IqChunk rawChunk) {
        try {
            IqChunk filtered = frequencyFilter.filter(rawChunk);
            float[] pcm = demodulator.demodulate(filtered);
            float[] resampled = resampler.resample(pcm, 10);
            byte[] encodedMp3 = mp3Encoder.encode(resampled);

            if (encodedMp3.length > 0) {
                sink.tryEmitNext(encodedMp3);
            }
        } catch (Exception e) {
            sink.tryEmitError(e);
        }
    }

    @Override
    public Flux<DataBuffer> getStream() {
        return sink.asFlux().map(BUFFER_FACTORY::wrap);
    }

    @Override
    public void close() throws Exception {
        if (mp3Encoder != null) {
            mp3Encoder.close();
        }
    }
}
