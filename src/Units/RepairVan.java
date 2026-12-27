package Units;
import Capabilities.FuelPowered;
import Capabilities.SupplyCarrier;
import Incidents.Incident;
import Incidents.InfrastructureIncident;
import Dispatch.DispatchPolicy;
import Exception.InvalidOperationException;
import Exception.InsufficientResourceException;

public class RepairVan extends GroundResponseUnit implements FuelPowered, SupplyCarrier {
    private double fuelLevel;
    private double fuelCapacity;
    private double fuelEfficiency; // km per litre
    private int supplyLevel;
    private int supplyCapacity;

    public RepairVan(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelCapacity = 100.0;
        this.fuelLevel = fuelCapacity; // starts full
        this.fuelEfficiency = 10.0;
        this.supplyCapacity = 30;
        this.supplyLevel = supplyCapacity; // starts full
    }
    @Override
    public String getCapability() {
        return "REPAIR";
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
    public void performWork(Incident incident) {

        useSupplies((int) Math.ceil(incident.getWorkload()));

        System.out.println("Unit " + getId()
                + " is using " + (int) Math.ceil(incident.getWorkload())
                + " supply units on incident " + incident.getId());
    }
    @Override
    public void loadSupplies(int number) {
        if (number <= 0) {
            throw new InvalidOperationException("Load amount must be positive.");
        }
        supplyLevel = Math.min(supplyCapacity, supplyLevel + number);
    }
    @Override
    public void useSupplies(int number) {
        if (number < 0) {
            throw new InvalidOperationException("Supply amount cannot be negative.");
        }
        if (number > supplyLevel) {
            throw new InsufficientResourceException("Insufficient supplies for " + getId());
        }
        supplyLevel -= number;
    }
    @Override
    public int getSupplyLevel() {
        return supplyLevel;
    }
    @Override
    public int getSupplyCapacity() {
        return supplyCapacity;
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
        if (!(incident instanceof InfrastructureIncident)) {
            return false;
        }
        double roundTrip = 2 * incident.getDistanceFromBase();
        if (!hasFuelFor(roundTrip)) {
            return false;
        }
        return supplyLevel >= incident.getWorkload();
    }
    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);

        if (fuelLevel < policy.getLowFuelThreshold() * fuelCapacity) {
            score += policy.getLowFuelPenalty();
        }
        if (supplyLevel < policy.getLowSupplyThreshold() * supplyCapacity) {
            score += policy.getLowSupplyPenalty();
        }
        return score;
    }
    public void restoreResources(double fuelLevel, int supplyLevel) {
        if (fuelLevel < 0 || fuelLevel > fuelCapacity)
            throw new InvalidOperationException("Invalid fuel level.");

        if (supplyLevel < 0 || supplyLevel > supplyCapacity)
            throw new InvalidOperationException("Invalid supply level.");

        this.fuelLevel = fuelLevel;
        this.supplyLevel = supplyLevel;
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Fuel Level: " + fuelLevel + " / " + fuelCapacity);
        System.out.println("Supplies: " + supplyLevel + " / " + supplyCapacity);
    }
}