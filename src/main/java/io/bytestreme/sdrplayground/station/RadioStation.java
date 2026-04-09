package io.bytestreme.sdrplayground.station;

public interface RadioStation extends
        IQChunkConsumer,
        StreamableRadioStation,
        AutoCloseable {
}
