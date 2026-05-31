package services;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocationService {
    private static final Pattern CITY_PATTERN = Pattern.compile("\"city\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LATITUDE_PATTERN = Pattern.compile("\"latitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern LONGITUDE_PATTERN = Pattern.compile("\"longitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");

    public LocationInfo detectCurrentLocation() {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://ipwho.is/"))
                    .timeout(Duration.ofSeconds(4))
                    .header("User-Agent", "ParkYourWay/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();

            String city = extract(body, CITY_PATTERN);
            Double latitude = extractDouble(body, LATITUDE_PATTERN);
            Double longitude = extractDouble(body, LONGITUDE_PATTERN);

            if (city != null && latitude != null && longitude != null) {
                return new LocationInfo(city, latitude, longitude, "Detectată prin rețea", true);
            }
        } catch (Exception ignored) {
        }

        return fallbackLocation();
    }

    public double distanceKm(LocationInfo currentLocation, double targetLat, double targetLon) {
        if (currentLocation == null || (targetLat == 0.0 && targetLon == 0.0)) {
            return 9999.0;
        }

        double radius = 6371.0;
        double dLat = Math.toRadians(targetLat - currentLocation.latitude());
        double dLon = Math.toRadians(targetLon - currentLocation.longitude());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(currentLocation.latitude())) * Math.cos(Math.toRadians(targetLat))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return radius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public LocationInfo createManualLocation(String cityName, double latitude, double longitude) {
        return new LocationInfo(cityName, latitude, longitude, "Setată manual", false);
    }

    private LocationInfo fallbackLocation() {
        return new LocationInfo("Timisoara", 45.7489, 21.2087, "Implicită", false);
    }

    private String extract(String source, Pattern pattern) {
        Matcher matcher = pattern.matcher(source);
        return matcher.find() ? matcher.group(1) : null;
    }

    private Double extractDouble(String source, Pattern pattern) {
        String value = extract(source, pattern);
        return value == null ? null : Double.parseDouble(value);
    }

    public record LocationInfo(String cityName, double latitude, double longitude, String sourceLabel,
                               boolean detectedAutomatically) {
    }
}