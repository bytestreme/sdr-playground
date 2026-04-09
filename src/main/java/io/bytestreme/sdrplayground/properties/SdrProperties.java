package io.bytestreme.sdrplayground.properties;

import io.bytestreme.sdrplayground.iq.WfmDemodulator.EmphasisStd;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ConfigurationProperties(prefix = "application.sdr")
public class SdrProperties {

    private long centerFrequency;
    private long sampleRate;
    private EmphasisStd emphasisStd;

    private Mode mode = Mode.NATIVE;

    @NestedConfigurationProperty
    private NativeStream nativeStream;

    @NestedConfigurationProperty
    private TcpStream tcpStream;

    public enum Mode {
        TCP,
        NATIVE
    }

    @Data
    @ToString
    @AllArgsConstructor
    @NoArgsConstructor
    public static class NativeStream {
        private int deviceIndex = 0;
    }

    @Data
    @ToString
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TcpStream {
        private String address;
    }

}
