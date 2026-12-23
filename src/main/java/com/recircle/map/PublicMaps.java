package com.recircle.map;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Photon and OSRM public demo servers: no key, no guarantees, light use only. */
class PublicMaps implements MapProvider {
    private final RestClient http;
    private final String photon;
    private final String osrm;

    PublicMaps(RestClient http, String photon, String osrm) {
        this.http = http;
        this.photon = photon;
        this.osrm = osrm;
    }

    @Override
    public List<Place> search(String text) {
        JsonNode json = http.get().uri(photon + "/api/?q={q}&lat={lat}&lon={lng}&limit=6&lang=default&bbox={w},{s},{e},{n}",
                text, CENTER.lat(), CENTER.lng(), WEST, SOUTH, EAST, NORTH).retrieve().body(JsonNode.class);
        List<Place> places = new ArrayList<>();
        for (JsonNode f : json.path("features")) {
            JsonNode p = f.path("properties");
            String street = (p.path("housenumber").asString("") + " " + p.path("street").asString("")).strip();
            String name = p.path("name").asString("");
            String full = name.isEmpty() ? street : street.isEmpty() ? name : name + ", " + street;
            JsonNode at = f.path("geometry").path("coordinates");
            places.add(new Place(full, p.path("district").asString(p.path("city").asString("Đà Nẵng")),
                    at.path(1).asDouble(), at.path(0).asDouble()));
        }
        return places;
    }

    @Override
    public Leg route(List<Point> points) {
        JsonNode r = http.get().uri(osrm + "/route/v1/driving/" + path(points) + "?overview=full&geometries=geojson")
                .retrieve().body(JsonNode.class).path("routes").path(0);
        return new Leg(r.path("distance").asDouble(), r.path("duration").asDouble(), line(r.path("geometry")));
    }

    @Override
    public List<Integer> bestOrder(List<Point> points) {
        JsonNode stops = http.get().uri(osrm + "/trip/v1/driving/" + path(points)
                + "?source=first&destination=last&roundtrip=false&overview=false").retrieve().body(JsonNode.class).path("waypoints");
        Integer[] order = new Integer[points.size()];
        // waypoints are in input order; waypoint_index is the position in the trip
        IntStream.range(0, order.length).forEach(i -> order[stops.path(i).path("waypoint_index").asInt()] = i);
        return List.of(order);
    }

    private static String path(List<Point> points) {
        return points.stream().map(Point::lngLat).collect(Collectors.joining(";"));
    }

    static List<Point> line(JsonNode geometry) {
        List<Point> line = new ArrayList<>();
        for (JsonNode c : geometry.path("coordinates")) line.add(new Point(c.path(1).asDouble(), c.path(0).asDouble()));
        return line;
    }
}
