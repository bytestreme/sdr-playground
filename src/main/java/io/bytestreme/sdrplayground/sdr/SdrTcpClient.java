package io.bytestreme.sdrplayground.sdr;

import io.bytestreme.sdrplayground.iq.IqChunk;
import io.bytestreme.sdrplayground.properties.SdrProperties;
import io.bytestreme.sdrplayground.station.IQChunkConsumer;
import io.netty.buffer.ByteBuf;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.netty.Connection;
import reactor.netty.tcp.TcpClient;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
@ConditionalOnProperty(name = "application.sdr.mode", havingValue = "tcp")
public class SdrTcpClient implements SdrClient {

    private final String host;
    private final int port;

    private final AtomicReference<Disposable> disposableRef = new AtomicReference<>();

    public SdrTcpClient(SdrProperties sdrProperties) {
        URI uri = URI.create(sdrProperties.getTcpStream().getAddress());
        log.info("Using sdr tcp client on address {}", uri);
        this.host = uri.getHost();
        this.port = uri.getPort();
    }

    @PostConstruct
    void init() {
        log.info("Using rtl_tcp at host: {} port: {}", host, port);
    }

    @Override
    public void connect(Collection<IQChunkConsumer> consumers) {
        disposableRef.getAndUpdate(disposablePrev -> {
            if (disposablePrev != null) {
                throw new IllegalStateException("Already connected");
            }
            return connect(host, port)
                    .doOnNext(chunk -> {
                        for (IQChunkConsumer station : consumers) {
                            station.accept(chunk);
                        }
                    })
                    .subscribe();
        });
    }

    private Flux<IqChunk> connect(String host, int port) {
        return TcpClient.create()
                .host(host)
                .port(port)
                .connect()
                .retryWhen(Retry.backoff(Long.MAX_VALUE, Duration.ofSeconds(3)))
                .flatMapMany(this::inboundToIq);
    }

    private Flux<IqChunk> inboundToIq(Connection conn) {
        return conn.inbound()
                .receive()
                .map(this::decodeIqChunk)
                .doFinally(_ -> conn.dispose());
    }

    private IqChunk decodeIqChunk(ByteBuf buf) {
        int readable = buf.readableBytes();
        byte[] bytes = new byte[readable];
        buf.readBytes(bytes);
        return IqChunk.fromUnsignedInterleavedIq(bytes);
    }

    @Override
    public void close() {
        disposableRef.getAndUpdate(disposable -> {
            if (disposable != null && !disposable.isDisposed()) {
                disposable.dispose();
            }
            return disposable;
        });
    }
}
