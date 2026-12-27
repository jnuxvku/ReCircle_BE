package com.recircle.common;

import java.util.ArrayList;
import java.util.List;

public final class Numbers {
    private Numbers() {}

    public static double round1(double n) {
        return Math.round(n * 10) / 10.0;
    }

    public static double round2(double n) {
        return Math.round(n * 100) / 100.0;
    }

    public static double round3(double n) {
        return Math.round(n * 1000) / 1000.0;
    }

    /** For totals people read: whole grams below 1 kg, so that one bottle is not shown as 0. */
    public static double roundKg(double n) {
        return n < 1 ? round3(n) : round1(n);
    }

    /**
     * The scrap dealer weighs the whole load once. Each pickup gets a share in proportion to
     * its estimate, rounded to 2 decimals. Same rule as splitByEstimate in the frontend.
     */
    public static List<Double> splitByEstimate(double scaleKg, List<Double> estimates) {
        double sum = estimates.stream().mapToDouble(Double::doubleValue).sum();
        List<Double> out = new ArrayList<>();
        for (double kg : estimates) out.add(sum == 0 ? 0 : round2(scaleKg * kg / sum));
        return out;
    }

    /** Distance in metres, rounded to 50 m so it does not reveal an exact address. */
    public static int distanceM(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return (int) (Math.round(2 * 6_371_000 * Math.asin(Math.sqrt(a)) / 50) * 50);
    }
}
