package Units;

import Capabilities.BatteryPowered;
import Dispatch.DispatchPolicy;
import Exception.InsufficientResourceException;
import Exception.InvalidOperationException;
import Incidents.Incident;

/**
 * Individual extension (Emergency Power Failure):
 * a mobile power-restoration crew that carries power cells.
 *
 * Capability : POWER
 * Resource   : power cells, modelled with the existing BatteryPowered interface
 *              (capacity 120, travel consumption 0.5 cells/km)
 *
 * It needs enough cells for:  outbound trip + incident workload + return trip.
 */
public class PowerRestorationUnit extends ResponseUnit implements BatteryPowered {

    private static final double BATTERY_CAPACITY = 120.0;
    private static final double TRAVEL_CONSUMPTION_PER_KM = 0.5;

    private double batteryLevel;

    public PowerRestorationUnit(String id, String name, double maxSpeed) {

        super(id, name, maxSpeed);

        this.batteryLevel = BATTERY_CAPACITY;
    }

    // ---------------- ResponseUnit overrides ----------------

    @Override
    public String getCapability() {
        return "POWER";
    }

    @Override
    public boolean hasResourceFor(Incident incident) {

        double required =
                2 * incident.getDistanceFromBase() * TRAVEL_CONSUMPTION_PER_KM
                        + incident.getWorkload();

        return hasBatteryFor(required);
    }

    @Override
    public double calculateDispatchScore(Incident incident,
                                         DispatchPolicy policy) {

        double score = super.calculateDispatchScore(incident, policy);

        if (batteryLevel
                < policy.getLowBatteryThreshold() * BATTERY_CAPACITY) {

            score += policy.getLowBatteryPenalty();
        }

        return score;
    }

    @Override
    public void move(double distance) {

        if (distance < 0) {
            throw new InvalidOperationException(
                    "Distance cannot be negative.");
        }

        consumeBattery(distance * TRAVEL_CONSUMPTION_PER_KM);

        super.move(distance);
    }

    @Override
    public void performWork(Incident incident) {

        consumeBattery(incident.getWorkload());

        System.out.println("Unit " + getId()
                + " is restoring power for incident " + incident.getId());
    }

    @Override
    public void displayInfo() {

        super.displayInfo();

        System.out.println("Power cells: " + batteryLevel
                + " / " + BATTERY_CAPACITY);
    }

    // ---------------- BatteryPowered ----------------

    @Override
    public void recharge(double amount) {

        if (amount <= 0) {
            throw new InvalidOperationException(
                    "Recharge amount must be positive.");
        }

        batteryLevel = Math.min(BATTERY_CAPACITY, batteryLevel + amount);
    }

    @Override
    public double getBatteryLevel() {
        return batteryLevel;
    }

    @Override
    public double getBatteryCapacity() {
        return BATTERY_CAPACITY;
    }

    @Override
    public double consumeBattery(double amount) {

        if (amount < 0) {
            throw new InvalidOperationException(
                    "Battery consumption cannot be negative.");
        }

        if (!hasBatteryFor(amount)) {
            throw new InsufficientResourceException(
                    "Insufficient power cells for unit " + getId() + ".");
        }

        batteryLevel -= amount;

        return batteryLevel;
    }

    @Override
    public boolean hasBatteryFor(double amount) {
        return batteryLevel + 1e-9 >= amount;
    }

    // ---------------- persistence ----------------

    public void restoreResources(double batteryLevel) {

        if (batteryLevel < 0 || batteryLevel > BATTERY_CAPACITY) {
            throw new InvalidOperationException(
                    "Battery level out of range.");
        }

        this.batteryLevel = batteryLevel;
    }
}