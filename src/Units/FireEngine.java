package Units;
import Capabilities.FuelPowered;
import Capabilities.WaterCarrier;
import Incidents.Incident;
import Incidents.FireIncident;
import Dispatch.DispatchPolicy;
import Exception.InvalidOperationException;
import Exception.InsufficientResourceException;
public class FireEngine extends GroundResponseUnit implements FuelPowered, WaterCarrier {
    private double fuelLevel;
    private double fuelCapacity;
    private double fuelEfficiency;
    private double waterLevel;
    private double waterCapacity;

    public FireEngine(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);

        this.fuelCapacity = 150.0;
        this.fuelLevel = fuelCapacity; // starts full
        this.fuelEfficiency = 5.0;

        this.waterCapacity = 3000.0;
        this.waterLevel = waterCapacity; // starts full
    }
    @Override
    public String getCapability() {
        return "FIRE";
    }
    @Override
    public void refuel(double amount) {
        if (amount <= 0) {
            throw new InvalidOperationException("Refuel amount must be positive.");
        }
        fuelLevel = Math.min(fuelCapacity, fuelLevel + amount);
    }
    @Override
    public double getFuelLevel() {
        return fuelLevel;
    }
    @Override
    public double getFuelCapacity() {
        return fuelCapacity;
    }
    @Override
    public double consumeFuel(double distance) {
        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        double needed = distance / fuelEfficiency;
        if (needed > fuelLevel) {
            throw new InsufficientResourceException("Insufficient fuel for " + getId());
        }
        fuelLevel -= needed;
        return needed;
    }
    @Override
    public boolean hasFuelFor(double distance) {
        if (distance < 0) {
            return false;
        }
        return (distance / fuelEfficiency) <= fuelLevel;
    }
    @Override
    public void refillWater(double amount) {
        if (amount <= 0) {
            throw new InvalidOperationException("Refill amount must be positive.");
        }
        waterLevel = Math.min(waterCapacity, waterLevel + amount);
    }
    @Override
    public void useWater(double amount) {
        if (amount < 0) {
            throw new InvalidOperationException("Water amount cannot be negative.");
        }
        if (amount > waterLevel) {
            throw new InsufficientResourceException("Insufficient water for " + getId());
        }
        waterLevel -= amount;
    }
    @Override
    public double getWaterLevel() {
        return waterLevel;
    }
    @Override
    public double getWaterCapacity() {
        return waterCapacity;
    }
    @Override
    public void move(double distance) {
        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        consumeFuel(distance);
        super.move(distance);
    }
    @Override
    public boolean hasResourceFor(Incident incident) {
        if (!(incident instanceof FireIncident)) {
            return false;
        }
        double roundTrip = 2 * incident.getDistanceFromBase();
        if (!hasFuelFor(roundTrip)) {
            return false;
        }
        return waterLevel >= incident.getWorkload();
    }
    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);

        if (fuelLevel < policy.getLowFuelThreshold() * fuelCapacity) {
            score += policy.getLowFuelPenalty();
        }
        if (waterLevel < policy.getLowWaterThreshold() * waterCapacity) {
            score += policy.getLowWaterPenalty();
        }
        return score;
    }
    public void restoreResources(double fuelLevel, double waterLevel) {

        if (fuelLevel < 0 || fuelLevel > fuelCapacity) {
            throw new InvalidOperationException("Invalid fuel level.");
        }

        if (waterLevel < 0 || waterLevel > waterCapacity) {
            throw new InvalidOperationException("Invalid water level.");
        }

        this.fuelLevel = fuelLevel;
        this.waterLevel = waterLevel;
    }
    @Override
    public void performWork(Incident incident) {

        useWater(incident.getWorkload());

        System.out.println("Unit " + getId()
                + " is using " + incident.getWorkload()
                + " litres of water on incident " + incident.getId());
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Fuel Level: " + fuelLevel + " / " + fuelCapacity);
        System.out.println("Water Level: " + waterLevel + " / " + waterCapacity);
    }
}