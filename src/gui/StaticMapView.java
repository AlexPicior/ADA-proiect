package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import models.ParkingSpot;
import services.LocationService;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StaticMapView extends StackPane {
    private static final int MIN_ZOOM = 12;
    private static final int MAX_ZOOM = 18;
    private static final double TILE_SIZE = 256.0;
    // MapTiler's free 'streets' style (no API key required for light use)
    private static final String TILE_URL_TEMPLATE = "https://api.maptiler.com/maps/streets/%d/%d/%d.png?key=get_your_own_D6rA4zTHduk6KOKTXzGB";

    private final Rectangle background = new Rectangle();
    private final Pane tileLayer = new Pane();
    private final Pane overlayLayer = new Pane();
    private final Label emptyState = new Label("Selectează o parcare pentru a vedea harta.");
    private final Label titleLabel = new Label();
    private final Label zoomLabel = new Label();
    private final Label attributionLabel = new Label("Map tiles by MapTiler, data by OpenStreetMap contributors");
    private final Button zoomInButton = new Button("+");
    private final Button zoomOutButton = new Button("-");
    private final HBox controls = new HBox(8);

    private final Map<String, Image> tileCache = new HashMap<>();

    private LocationService.LocationInfo currentLocation;
    private ParkingSpot selectedSpot;
    private double centerLatitude = 45.7489;
    private double centerLongitude = 21.2087;
    private int zoom = 15;

    private double dragStartX;
    private double dragStartY;
    private double dragCenterLatitude;
    private double dragCenterLongitude;

    public StaticMapView(double width, double height) {
        setPrefSize(width, height);
        setMinSize(width, height);
        setMaxSize(width, height);
        getStyleClass().add("map-view");

        background.setArcWidth(18);
        background.setArcHeight(18);
        background.setFill(Color.web("#eef6ff"));
        background.setWidth(width);
        background.setHeight(height);

        tileLayer.setPrefSize(width, height);
        tileLayer.setMinSize(width, height);
        tileLayer.setMaxSize(width, height);

        overlayLayer.setPrefSize(width, height);
        overlayLayer.setMinSize(width, height);
        overlayLayer.setMaxSize(width, height);
        overlayLayer.setMouseTransparent(true);

        emptyState.getStyleClass().add("muted-label");
        StackPane.setAlignment(emptyState, Pos.CENTER);

        titleLabel.getStyleClass().add("map-pin-label");
        StackPane.setAlignment(titleLabel, Pos.TOP_LEFT);
        StackPane.setMargin(titleLabel, new Insets(14));

        zoomLabel.getStyleClass().add("map-secondary-label");
        StackPane.setAlignment(zoomLabel, Pos.TOP_RIGHT);
        StackPane.setMargin(zoomLabel, new Insets(14));

        attributionLabel.getStyleClass().add("map-secondary-label");
        StackPane.setAlignment(attributionLabel, Pos.BOTTOM_LEFT);
        StackPane.setMargin(attributionLabel, new Insets(0, 14, 14, 14));

        zoomInButton.getStyleClass().add("map-control-button");
        zoomOutButton.getStyleClass().add("map-control-button");
        zoomInButton.setOnAction(e -> setZoom(zoom + 1));
        zoomOutButton.setOnAction(e -> setZoom(zoom - 1));
        controls.getChildren().addAll(zoomInButton, zoomOutButton);
        controls.setAlignment(Pos.BOTTOM_RIGHT);
        StackPane.setAlignment(controls, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(controls, new Insets(14));

        getChildren().addAll(background, tileLayer, overlayLayer, emptyState, titleLabel, zoomLabel, attributionLabel, controls);

        setOnScroll(this::handleScroll);
        setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                dragStartX = event.getX();
                dragStartY = event.getY();
                dragCenterLatitude = centerLatitude;
                dragCenterLongitude = centerLongitude;
            }
        });
        setOnMouseDragged(event -> {
            if (event.isPrimaryButtonDown()) {
                panTo(event.getX() - dragStartX, event.getY() - dragStartY, dragCenterLatitude, dragCenterLongitude);
            }
        });
    }

    public void showPlaceholder(String message) {
        selectedSpot = null;
        emptyState.setText(message);
        emptyState.setVisible(true);
        titleLabel.setText("");
        zoomLabel.setText("");
        attributionLabel.setVisible(true);
        tileLayer.getChildren().clear();
        overlayLayer.getChildren().clear();
    }

    public void showMap(LocationService.LocationInfo currentLocation, ParkingSpot spot, String title) {
        this.currentLocation = currentLocation;
        this.selectedSpot = spot;

        if (spot == null) {
            showPlaceholder("Selectează o parcare pentru a vedea harta.");
            return;
        }

        if (spot.getLatitude() != 0.0 || spot.getLongitude() != 0.0) {
            centerLatitude = spot.getLatitude();
            centerLongitude = spot.getLongitude();
        }

        emptyState.setVisible(false);
        titleLabel.setText(title);
        zoomLabel.setText("Zoom " + zoom);
        attributionLabel.setVisible(true);
        renderMap();
    }

    private void handleScroll(ScrollEvent event) {
        if (selectedSpot == null) {
            return;
        }
        if (event.getDeltaY() > 0) {
            setZoom(zoom + 1);
        } else if (event.getDeltaY() < 0) {
            setZoom(zoom - 1);
        }
        event.consume();
    }

    private void setZoom(int newZoom) {
        int clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
        if (clamped != zoom) {
            zoom = clamped;
            zoomLabel.setText("Zoom " + zoom);
            renderMap();
        }
    }

    private void panTo(double deltaX, double deltaY, double originalLat, double originalLon) {
        double metersPerPixel = 156543.03392 * Math.cos(Math.toRadians(originalLat)) / Math.pow(2, zoom);
        double longitudeDelta = (deltaX * metersPerPixel) / 111320.0;
        double latitudeDelta = (deltaY * metersPerPixel) / 110540.0;

        centerLongitude = originalLon - longitudeDelta;
        centerLatitude = originalLat + latitudeDelta;
        renderMap();
    }

    private void renderMap() {
        tileLayer.getChildren().clear();
        overlayLayer.getChildren().clear();

        double width = getPrefWidth();
        double height = getPrefHeight();
        int centerTileX = longitudeToTileX(centerLongitude, zoom);
        int centerTileY = latitudeToTileY(centerLatitude, zoom);
        double centerWorldX = longitudeToWorldPixel(centerLongitude, zoom);
        double centerWorldY = latitudeToWorldPixel(centerLatitude, zoom);

        for (int tileX = centerTileX - 1; tileX <= centerTileX + 1; tileX++) {
            for (int tileY = centerTileY - 1; tileY <= centerTileY + 1; tileY++) {
                String url = String.format(Locale.US, TILE_URL_TEMPLATE, zoom, tileX, tileY);
                ImageView tile = new ImageView(getTile(url));
                tile.setFitWidth(TILE_SIZE);
                tile.setFitHeight(TILE_SIZE);

                double tileWorldX = tileX * TILE_SIZE;
                double tileWorldY = tileY * TILE_SIZE;
                double x = width / 2 + (tileWorldX - centerWorldX);
                double y = height / 2 + (tileWorldY - centerWorldY);
                tile.relocate(x, y);
                tileLayer.getChildren().add(tile);
            }
        }

        drawMarker(width, height, centerLatitude, centerLongitude, Color.web("#f97316"), true, "Parcare");
        if (currentLocation != null) {
            drawMarker(width, height, currentLocation.latitude(), currentLocation.longitude(), Color.web("#1d4ed8"), false, "Tu");
        }
    }

    private void drawMarker(double width, double height, double latitude, double longitude, Color color,
                            boolean parkingMarker, String label) {
        double x = worldToScreenX(longitude, centerLongitude, zoom, width);
        double y = worldToScreenY(latitude, centerLatitude, zoom, height);

        Circle marker = new Circle(x, y, parkingMarker ? 8 : 6, color);
        marker.setStroke(Color.WHITE);
        marker.setStrokeWidth(parkingMarker ? 3 : 2.5);
        overlayLayer.getChildren().add(marker);

        Label markerLabel = new Label(label);
        markerLabel.getStyleClass().add(parkingMarker ? "map-pin-label" : "map-secondary-label");
        markerLabel.relocate(Math.max(10, x + 10), Math.max(10, y - 28));
        overlayLayer.getChildren().add(markerLabel);
    }

    private Image getTile(String url) {
        return tileCache.computeIfAbsent(url,
            key -> new Image(key, TILE_SIZE, TILE_SIZE, true, true, true));
    }

    private int longitudeToTileX(double longitude, int zoom) {
        return (int) Math.floor((longitude + 180.0) / 360.0 * (1 << zoom));
    }

    private int latitudeToTileY(double latitude, int zoom) {
        double latitudeRad = Math.toRadians(latitude);
        return (int) Math.floor((1.0 - Math.log(Math.tan(latitudeRad) + 1 / Math.cos(latitudeRad)) / Math.PI) / 2.0 * (1 << zoom));
    }

    private double longitudeToWorldPixel(double longitude, int zoom) {
        return ((longitude + 180.0) / 360.0) * TILE_SIZE * Math.pow(2, zoom);
    }

    private double latitudeToWorldPixel(double latitude, int zoom) {
        double sinLatitude = Math.sin(Math.toRadians(latitude));
        return (0.5 - Math.log((1 + sinLatitude) / (1 - sinLatitude)) / (4 * Math.PI)) * TILE_SIZE * Math.pow(2, zoom);
    }

    private double worldToScreenX(double longitude, double centerLongitude, int zoom, double width) {
        double worldX = longitudeToWorldPixel(longitude, zoom);
        double centerWorldX = longitudeToWorldPixel(centerLongitude, zoom);
        return width / 2 + (worldX - centerWorldX);
    }

    private double worldToScreenY(double latitude, double centerLatitude, int zoom, double height) {
        double worldY = latitudeToWorldPixel(latitude, zoom);
        double centerWorldY = latitudeToWorldPixel(centerLatitude, zoom);
        return height / 2 + (worldY - centerWorldY);
    }
}