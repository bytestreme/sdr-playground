package io.bytestreme.sdrplayground;

import io.bytestreme.sdrplayground.properties.StationProperties;
import io.bytestreme.sdrplayground.properties.SdrProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        StationProperties.class,
        SdrProperties.class
})
public class Boot {

    static void main(String[] args) {
        SpringApplication.run(Boot.class, args);
    }

}
