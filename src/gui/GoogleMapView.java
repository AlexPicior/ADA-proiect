package gui;

import javafx.scene.web.WebView;
import javafx.scene.layout.StackPane;
import models.ParkingSpot;

public class GoogleMapView extends StackPane {
    public GoogleMapView(double lat, double lon, int zoom, String spotLabel, String apiKey) {
        WebView webView = new WebView();
        String html = String.format("""
        <html>
        <head>
          <style>html,body,#map{height:100%%;margin:0;padding:0;}</style>
          <script src=\"https://maps.googleapis.com/maps/api/js?key=%s\"></script>
          <script>
            function initMap() {
              var center = {lat: %f, lng: %f};
              var map = new google.maps.Map(document.getElementById('map'), {
                zoom: %d,
                center: center,
                mapTypeId: 'roadmap',
                streetViewControl: false,
                fullscreenControl: false
              });
              new google.maps.Marker({position: center, map: map, title: '%s'});
            }
          </script>
        </head>
        <body onload=\"initMap()\">
          <div id=\"map\" style=\"width:100%%;height:100%%\"></div>
        </body>
        </html>
        """, apiKey, lat, lon, zoom, spotLabel);
        // Fallback to Timisoara if coordinates are missing or invalid
        if (lat == 0.0 && lon == 0.0) {
            lat = 45.7489;
            lon = 21.2087;
            spotLabel = "Timișoara";
        }
        webView.getEngine().loadContent(html);
        getChildren().add(webView);
    }
}
