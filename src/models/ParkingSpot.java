package models;

public class ParkingSpot {
    private String id, area;
    private double lat, lon, rating, pricePerHour;
    private boolean isReserved;


    public ParkingSpot() {}


    public ParkingSpot(String id, String area, double lat, double lon, double rating, double pricePerHour) {
        this.id = id;
        this.area = area;
        this.lat = lat;
        this.lon = lon;
        this.rating = rating;
        this.pricePerHour = pricePerHour;
        this.isReserved = false;
    }


    public ParkingSpot(String id, String area, double pricePerHour) {
        this(id, area, 0.0, 0.0, 5.0, pricePerHour);
    }


    public String getSpotId() { return id; }
    public String getZone() { return area; }
    public double getLatitude() { return lat; }
    public double getLongitude() { return lon; }
    public double getHourlyRate() { return pricePerHour; }
    public boolean isReserved() { return isReserved; }
    public void setReserved(boolean reserved) { isReserved = reserved; }


    public double calculatePremiumPrice(int discount) {
        return pricePerHour * (1 - (double)discount/100);
    }

    public String getMapLink() {
        return "https://www.google.com/maps?q=" + lat + "," + lon;
    }

    @Override
    public String toString() {
        return String.format("%s [%s] - %.2f RON/h (%s)", id, area, pricePerHour, isReserved ? "🔴" : "🟢");
    }
}