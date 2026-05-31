import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import models.ParkingSpot;

class ParkingSpotTest {
    @Test void testDefaultConstructor() { assertNotNull(new ParkingSpot()); }

    @Test void testPremiumDiscount() {
        ParkingSpot ps = new ParkingSpot("T001", "UVT", 0, 0, 0, 10.0);
        assertEquals(8.5, ps.calculatePremiumPrice(15));
    }

    @Test void testMapLink() {
        ParkingSpot ps = new ParkingSpot("T001", "UVT", 45.7, 21.2, 0, 1.0);
        assertTrue(ps.getMapLink().contains("45.7"));
    }
}