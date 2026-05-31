package models;
import java.util.*;

public class User {
    private String userId, name, email, password;
    private boolean isPremium;
    private double balance;
    private List<Reservation> history = new ArrayList<>();

    public User(String userId, String name, String email, String password, boolean isPremium, double balance) {
        this.userId = userId; this.name = name; this.email = email;
        this.password = password; this.isPremium = isPremium; this.balance = balance;
    }

    public String getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getPassword() { return password; }
    public boolean isPremium() { return isPremium; }
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
    public void addReservation(Reservation res) { history.add(res); }
    public List<Reservation> getReservationHistory() { return history; }
}