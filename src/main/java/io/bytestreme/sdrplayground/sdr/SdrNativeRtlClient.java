package io.bytestreme.sdrplayground.sdr;

import io.bytestreme.sdrplayground.iq.IqChunk;
import io.bytestreme.sdrplayground.properties.SdrProperties;
import io.bytestreme.sdrplayground.sdr.nativesdr.RtlSdr;
import io.bytestreme.sdrplayground.station.IQChunkConsumer;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.javacpp.Pointer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import jakarta.annotation.PreDestroy;

import java.util.Collection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
@ConditionalOnProperty(name = "application.sdr.mode", havingValue = "native")
public class SdrNativeRtlClient implements SdrClient {

    private final RtlSdr.rtlsdr_dev_t dev = new RtlSdr.rtlsdr_dev_t();
    private volatile boolean running = false;
    private volatile boolean opened = false;
    private final CountDownLatch asyncDone = new CountDownLatch(1);
    private Thread shutdownHook;

    private final SdrProperties sdrProperties;
    private final AtomicReference<Disposable> disposableRef = new AtomicReference<>();

    public SdrNativeRtlClient(SdrProperties sdrProperties) {
        log.info("Using native RTL-SDR (device #{})", sdrProperties.getNativeStream().getDeviceIndex());
        this.sdrProperties = sdrProperties;
    }

    @Override
    public void connect(Collection<IQChunkConsumer> consumers) {
        disposableRef.getAndUpdate(disposable -> {
            if (disposable != null) {
                throw new IllegalStateException("Already connected");
            }
            return open(
                    sdrProperties.getNativeStream().getDeviceIndex(),
                    (int) sdrProperties.getCenterFrequency(),
                    (int) sdrProperties.getSampleRate()
            ).doOnNext(chunk -> {
                        for (IQChunkConsumer station : consumers) {
                            station.accept(chunk);
                        }
                    })
                    .subscribe();
        });
    }

    public Flux<IqChunk> open(int deviceIndex, int centerFreqHz, int sampleRateHz) {
        RtlSdr.loadNative();

        int count = RtlSdr.rtlsdr_get_device_count();
        if (count == 0) {
            return Flux.error(new RuntimeException("No RTL-SDR devices found"));
        }
        log.info("Found {} device(s), opening: {}", count, RtlSdr.rtlsdr_get_device_name(deviceIndex));

        int rc = RtlSdr.rtlsdr_open(dev, deviceIndex);
        if (rc < 0) {
            return Flux.error(new RuntimeException("rtlsdr_open failed: " + rc));
        }
        opened = true;

        RtlSdr.rtlsdr_set_center_freq(dev, centerFreqHz);
        RtlSdr.rtlsdr_set_sample_rate(dev, sampleRateHz);
        RtlSdr.rtlsdr_set_tuner_gain_mode(dev, 0);
        RtlSdr.rtlsdr_set_agc_mode(dev, 1);
        RtlSdr.rtlsdr_reset_buffer(dev);

        log.info("SDR configured: freq={}Hz, rate={}Hz", centerFreqHz, sampleRateHz);

        Sinks.Many<IqChunk> sink = Sinks.many().multicast().directBestEffort();
        running = true;

        Thread asyncThread = getThread(sink);
        asyncThread.start();

        shutdownHook = new Thread(this::close, "rtlsdr-shutdown");
        Runtime.getRuntime().addShutdownHook(shutdownHook);

        return sink.asFlux();
    }

    private Thread getThread(Sinks.Many<IqChunk> sink) {
        RtlSdr.rtlsdr_read_async_cb_t callback = new RtlSdr.rtlsdr_read_async_cb_t() {
            @Override
            public void call(BytePointer buf, int len, Pointer ctx) {
                if (!running || len <= 0) {
                    return;
                }
                byte[] bytes = new byte[len];
                buf.get(bytes);
                sink.tryEmitNext(IqChunk.fromUnsignedInterleavedIq(bytes));
            }
        };

        Thread asyncThread = new Thread(() -> {
            try {
                int result = RtlSdr.rtlsdr_read_async(dev, callback, null, 0, 0);
                log.info("rtlsdr_read_async finished: {}", result);
            } finally {
                asyncDone.countDown();
                sink.tryEmitComplete();
            }
        }, "rtlsdr-async");
        asyncThread.setDaemon(true);
        return asyncThread;
    }

    @PreDestroy
    @Override
    public void close() {
        if (!opened) {
            return;
        }

        running = false;

        // Сначала отписываемся от flux
        Disposable d = disposableRef.getAndSet(null);
        if (d != null && !d.isDisposed()) {
            d.dispose();
        }

        // Отменяем async чтение
        RtlSdr.rtlsdr_cancel_async(dev);

        // Ждём завершения нативного потока
        try {
            if (!asyncDone.await(3, TimeUnit.SECONDS)) {
                log.warn("rtlsdr async thread did not finish in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Закрываем устройство
        RtlSdr.rtlsdr_close(dev);
        opened = false;
        log.info("RTL-SDR device closed");

        // Убираем hook если close вызван не из него
        try {
            if (shutdownHook != null) {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            }
        } catch (IllegalStateException ignored) {
        }
    }

}
