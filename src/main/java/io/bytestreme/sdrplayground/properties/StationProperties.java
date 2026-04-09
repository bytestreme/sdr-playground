package io.bytestreme.sdrplayground.properties;

import lombok.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.util.HashMap;
import java.util.Map;

@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ConfigurationProperties(prefix = "application.radio")
public class StationProperties {

    @NestedConfigurationProperty
    private Streaming streaming;

    @NestedConfigurationProperty
    private Map<String, RadioStationProperties> stations = new HashMap<>();

    @Data
    @ToString
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Streaming {
        private int bitRate;
    }

    @Data
    @ToString
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RadioStationProperties {
        private String name;
        private double frequency;
    }

}
