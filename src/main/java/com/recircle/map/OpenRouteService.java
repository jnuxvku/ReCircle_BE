package com.recircle.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * openrouteservice (HeiGIT): routes, and place search when the public one is down. Its districts are
 * often wrong in Da Nang (24 Lê Duẩn comes back as Thanh Khe, not Hải Châu), so it is not asked first.
 */
class OpenRouteService implements MapProvider {
    private final RestClient http;
    private final MapProvider firstSearch;

    OpenRouteService(RestClient http, String url, String key, MapProvider firstSearch) {
        this.firstSearch = firstSearch;
        this.http = http.mutate().baseUrl(url).defaultHeader("Authorization", key).build();
    }

    @Override
    public List<Place> search(String text) {
        try {
            return firstSearch.search(text);
        } catch (RuntimeException e) {
            return ownSearch(text);
        }
    }

    private List<Place> ownSearch(String text) {
        JsonNode json = http.get().uri("/pelias/v1/autocomplete?text={q}&size=6&focus.point.lat={lat}&focus.point.lon={lng}"
                        + "&boundary.rect.min_lon={w}&boundary.rect.min_lat={s}&boundary.rect.max_lon={e}&boundary.rect.max_lat={n}",
                text, CENTER.lat(), CENTER.lng(), WEST, SOUTH, EAST, NORTH).retrieve().body(JsonNode.class);
        List<Place> places = new ArrayList<>();
        for (JsonNode f : json.path("features")) {
            JsonNode p = f.path("properties");
            JsonNode at = f.path("geometry").path("coordinates");
            places.add(new Place(p.path("name").asString(""), "Đà Nẵng", at.path(1).asDouble(), at.path(0).asDouble()));
        }
        return places;
    }

    @Override
    public Leg route(List<Point> points) {
        JsonNode f = post("/openrouteservice/v2/directions/driving-car/geojson",
                Map.of("coordinates", points.stream().map(Point::toLngLat).toList())).path("features").path(0);
        JsonNode sum = f.path("properties").path("summary");
        return new Leg(sum.path("distance").asDouble(), sum.path("duration").asDouble(), PublicMaps.line(f.path("geometry")));
    }

    @Override
    public List<Integer> bestOrder(List<Point> points) {
        int last = points.size() - 1;
        List<Map<String, Object>> jobs = new ArrayList<>();
        for (int i = 1; i < last; i++) jobs.add(Map.of("id", i, "location", points.get(i).toLngLat()));
        JsonNode json = post("/vroom/v0", Map.of("jobs", jobs, "vehicles", List.of(Map.of("id", 1, "profile", "driving-car",
                "start", points.get(0).toLngLat(), "end", points.get(last).toLngLat()))));
        List<Integer> order = new ArrayList<>(List.of(0));
        for (JsonNode step : json.path("routes").path(0).path("steps")) {
            if (step.path("type").asString("").equals("job")) order.add(step.path("id").asInt());
        }
        order.add(last);
        return order;
    }

    private JsonNode post(String path, Object body) {
        return http.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
    }
}
