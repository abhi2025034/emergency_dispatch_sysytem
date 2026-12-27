package Units;
import Incidents.SearchIncident;
import Capabilities.BatteryPowered;
import Incidents.Incident;
import Dispatch.DispatchPolicy;
import Exception.InvalidOperationException;
import Exception.InsufficientResourceException;
public class SearchDrone extends ResponseUnit implements BatteryPowered {
    private double batteryLevel;
    private double batteryCapacity;
    private double batteryConsumptionPerKm;

    public SearchDrone(String id, String name, double maxSpeed) {
        super(id, name, maxSpeed);

        this.batteryCapacity = 100.0;
        this.batteryLevel = batteryCapacity;
        this.batteryConsumptionPerKm = 0.6;
    }
    @Override
    public String getCapability() {
        return "SEARCH";
    }
    @Override
    public void recharge(double amount) {
        if (amount <= 0) {
            throw new InvalidOperationException("Recharge amount must be positive.");
        }
        batteryLevel = Math.min(
                batteryCapacity,
                batteryLevel + amount
        );
    }
    @Override
    public double getBatteryLevel() {
        return batteryLevel;
    }
    @Override
    public double getBatteryCapacity() {
        return batteryCapacity;
    }
    @Override
    public double consumeBattery(double amount) {
        if (amount < 0) {
            throw new InvalidOperationException(
                    "Battery amount cannot be negative."
            );
        }
        if (amount > batteryLevel) {
            throw new InsufficientResourceException("Insufficient battery for " + getId());
        }
        batteryLevel -= amount;
        return amount;
    }
    @Override
    public boolean hasBatteryFor(double amount) {
        if (amount < 0) {
            return false;
        }
        return amount <= batteryLevel;
    }
    @Override
    public double estimateArrivalTime(double distance) {
        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        return super.estimateArrivalTime(distance) * 0.85;
    }
    @Override
    public void move(double distance) {

        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        double needed = distance * batteryConsumptionPerKm;
        if (!hasBatteryFor(needed)) {
            throw new InsufficientResourceException("Insufficient battery for " + getId());
        }
        consumeBattery(needed);
        super.move(distance);
    }
    @Override
    public boolean hasResourceFor(Incident incident) {

        if (!(incident instanceof SearchIncident)) {return false;}
        double distance = incident.getDistanceFromBase();
        double roundTripBattery = 2 * distance * batteryConsumptionPerKm;
        double requiredBattery = roundTripBattery + incident.getWorkload();
        return hasBatteryFor(requiredBattery);
    }
    @Override
    public double calculateDispatchScore(Incident incident,DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        if (batteryLevel <
                policy.getLowBatteryThreshold() * batteryCapacity) {
            score += policy.getLowBatteryPenalty();
        }
        return score;
    }
    public void restoreResources(double batteryLevel) {

        if (batteryLevel < 0 || batteryLevel > batteryCapacity) {
            throw new InvalidOperationException("Invalid battery level.");
        }

        this.batteryLevel = batteryLevel;
    }
    @Override
    public void performWork(Incident incident) {

        consumeBattery(incident.getWorkload());

        System.out.println("Unit " + getId()
                + " is searching for incident " + incident.getId()
                + " (battery used: " + incident.getWorkload() + ")");
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Battery Level: " + batteryLevel + " / " + batteryCapacity);
    }
}
