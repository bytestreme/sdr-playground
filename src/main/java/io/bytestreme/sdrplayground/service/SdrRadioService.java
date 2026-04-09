package io.bytestreme.sdrplayground.service;

import io.bytestreme.sdrplayground.encoder.Mp3Encoder;
import io.bytestreme.sdrplayground.sdr.SdrClient;
import io.bytestreme.sdrplayground.properties.SdrProperties;
import io.bytestreme.sdrplayground.properties.StationProperties;
import io.bytestreme.sdrplayground.properties.StationProperties.RadioStationProperties;
import io.bytestreme.sdrplayground.station.IQChunkConsumer;
import io.bytestreme.sdrplayground.station.RadioStation;
import io.bytestreme.sdrplayground.station.SdrIQChunkRadioStation;
import io.bytestreme.sdrplayground.station.StreamableRadioStation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class SdrRadioService implements RadioService {

    private final Map<String, RadioStation> stations = new HashMap<>();

    public SdrRadioService(StationProperties stationProperties,
                           SdrProperties sdrProperties,
                           SdrClient sdrClient) {
        Assert.state(!stationProperties.getStations().isEmpty(), "No radio stations discovered");
        stationProperties.getStations().forEach((id, station) ->
                log.info("Discovered station: ({}) {}", id, station));

        double decimatedRate = (double) sdrProperties.getSampleRate() / 5;
        int streamingBitRate = stationProperties.getStreaming().getBitRate();
        for (Map.Entry<String, RadioStationProperties> entry : stationProperties.getStations().entrySet()) {
            SdrIQChunkRadioStation station = new SdrIQChunkRadioStation(
                    entry.getValue().getName(),
                    entry.getValue().getFrequency(),
                    sdrProperties.getCenterFrequency(),
                    sdrProperties.getSampleRate(),
                    sdrProperties.getEmphasisStd(),
                    new Mp3Encoder((int) (decimatedRate / 10), streamingBitRate),
                    decimatedRate
            );
            stations.put(entry.getKey(), station);
        }
        sdrClient.connect(stations.values().stream().map(IQChunkConsumer.class::cast).toList());
    }

    @Override
    public StreamableRadioStation getStation(String id) {
        return stations.get(id);
    }

}
