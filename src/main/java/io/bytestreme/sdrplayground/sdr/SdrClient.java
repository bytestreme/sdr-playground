package io.bytestreme.sdrplayground.sdr;

import io.bytestreme.sdrplayground.station.IQChunkConsumer;

import java.util.Collection;

public interface SdrClient extends AutoCloseable {

    void connect(Collection<IQChunkConsumer> consumers);

}
