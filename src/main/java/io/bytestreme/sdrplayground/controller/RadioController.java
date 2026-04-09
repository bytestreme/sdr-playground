package io.bytestreme.sdrplayground.controller;

import io.bytestreme.sdrplayground.service.SdrRadioService;
import io.bytestreme.sdrplayground.station.StreamableRadioStation;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
public class RadioController {

    private final SdrRadioService sdrRadioService;

    @GetMapping("/radio/{id}")
    public Mono<@NonNull Void> stream(@PathVariable String id, ServerHttpResponse response) {
        StreamableRadioStation station = sdrRadioService.getStation(id);

        if (station == null) {
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return response.setComplete();
        }

        response.getHeaders().set(HttpHeaders.CONTENT_TYPE, "audio/mpeg");
        response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
        response.getHeaders().set(HttpHeaders.PRAGMA, "no-cache");
        response.getHeaders().set(HttpHeaders.CONNECTION, "keep-alive");
        response.getHeaders().set("icy-name", "SDR Radio " + station.getName());

        return response.writeWith(station.getStream());
    }
}
