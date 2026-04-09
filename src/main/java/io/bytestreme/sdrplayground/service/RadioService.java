package io.bytestreme.sdrplayground.service;

import io.bytestreme.sdrplayground.station.StreamableRadioStation;

public interface RadioService {

    StreamableRadioStation getStation(String id);

}
