package com.recircle.map;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.List;

/** Place search and road routes from an outside map service. */
interface MapProvider {
    /** Da Nang and its surroundings: the only area searched. */
    double WEST = 108.0, SOUTH = 15.9, EAST = 108.35, NORTH = 16.2;
    Point CENTER = new Point(16.0605, 108.212);

    /** JSON: {@code [lat, lng]} */
    @JsonFormat(shape = JsonFormat.Shape.ARRAY)
    record Point(double lat, double lng) {
        String lngLat() {
            return lng + "," + lat;
        }

        List<Double> toLngLat() {
            return List.of(lng, lat);
        }
    }

    record Place(String name, String area, double lat, double lng) {}

    record Leg(double meters, double seconds, List<Point> line) {}

    List<Place> search(String text);

    /** The road route through the points in the given order. */
    Leg route(List<Point> points);

    /** Indexes of the points in the best visiting order. The first and last stay in place. */
    List<Integer> bestOrder(List<Point> points);
}
