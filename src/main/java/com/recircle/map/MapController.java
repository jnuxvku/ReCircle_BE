package com.recircle.map;

import com.recircle.common.ApiException;
import com.recircle.common.Numbers;
import com.recircle.map.MapProvider.Leg;
import com.recircle.map.MapProvider.Place;
import com.recircle.map.MapProvider.Point;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/** Keeps the map key on the server: the web app is public, so a key there could be copied. */
@RestController
class MapController {
    private static final Logger log = LoggerFactory.getLogger(MapController.class);

    record Body(@NotNull @Size(min = 2, max = 25) List<@NotNull Point> points, boolean optimize) {}

    /** {@code order}: indexes into the request's points, in visiting order. {@code line}: [lat, lng] along the roads. */
    record Route(List<Integer> order, double km, int min, List<Point> line) {}

    private final MapProvider maps;

    MapController(@Value("${recircle.maps.ors-key}") String key, @Value("${recircle.maps.ors-url}") String orsUrl,
            @Value("${recircle.maps.photon-url}") String photon, @Value("${recircle.maps.osrm-url}") String osrm) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        // the OSRM server labels gzip replies as deflate, which Java cannot unpack
        factory.enableCompression(false);
        RestClient http = RestClient.builder().requestFactory(factory).build();
        MapProvider open = new PublicMaps(http, photon, osrm);
        this.maps = key.isBlank() ? open : new OpenRouteService(http, orsUrl, key.strip(), open);
    }

    @GetMapping("/places")
    List<Place> places(@RequestParam String q) {
        String text = q.strip();
        if (text.length() < 2) return List.of();
        if (text.length() > 100) throw ApiException.badRequest("INVALID_REQUEST", "The search text is too long.");
        // long streets come back once per section: the first is enough
        Set<String> seen = new HashSet<>();
        return ask(() -> maps.search(text).stream()
                .filter(p -> !p.name().isBlank() && inArea(p.lat(), p.lng()) && seen.add(p.name() + "|" + p.area())).toList());
    }

    @PostMapping("/route")
    Route route(@Valid @RequestBody Body body) {
        List<Point> points = body.points();
        if (!points.stream().allMatch(p -> inArea(p.lat(), p.lng()))) {
            throw ApiException.badRequest("INVALID_REQUEST", "Every point must be in or around Da Nang.");
        }
        return ask(() -> {
            List<Integer> same = IntStream.range(0, points.size()).boxed().toList();
            // with one stop between start and end there is nothing to reorder
            List<Integer> order = body.optimize() && points.size() > 3 ? maps.bestOrder(points) : same;
            if (!order.stream().sorted().toList().equals(same)) throw new IllegalStateException("a stop is missing from the order");
            Leg leg = maps.route(order.stream().map(points::get).toList());
            if (leg.line().size() < 2) throw new IllegalStateException("no route");
            return new Route(order, Numbers.round1(leg.meters() / 1000), (int) Math.ceil(leg.seconds() / 60), leg.line());
        });
    }

    private static boolean inArea(double lat, double lng) {
        return lat >= MapProvider.SOUTH && lat <= MapProvider.NORTH && lng >= MapProvider.WEST && lng <= MapProvider.EAST;
    }

    private static <T> T ask(Supplier<T> call) {
        try {
            return call.get();
        } catch (RuntimeException e) {
            // the root cause only: the outer message can hold the address someone searched for
            log.warn("Map service call failed: {} / {}", e.getClass().getSimpleName(),
                    NestedExceptionUtils.getMostSpecificCause(e).getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "MAP_UNAVAILABLE", "The map service did not answer. Please try again.");
        }
    }
}
