package io.bytestreme.sdrplayground.station;

import org.springframework.core.io.buffer.DataBuffer;
import reactor.core.publisher.Flux;

public interface StreamableRadioStation {

    Flux<DataBuffer> getStream();

    String getName();

}
