package Units;
import Capabilities.FuelPowered;
import Capabilities.PatientCarrier;
import Incidents.Incident;
import Incidents.MedicalIncident;
import Dispatch.DispatchPolicy;
import Exception.InvalidOperationException;
import Exception.InsufficientResourceException;

public class Ambulance extends GroundResponseUnit implements FuelPowered, PatientCarrier {
    private double fuelLevel;
    private double fuelCapacity;
    private double fuelEfficiency;
    private int patientCapacity;
    private int currentPatients;
    public Ambulance(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelCapacity = 80.0;
        this.fuelLevel = fuelCapacity; // starts full
        this.fuelEfficiency = 12.0;
        this.patientCapacity = 4;
        this.currentPatients = 0;
    }
    @Override
    public String getCapability() {
        return "MEDICAL";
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
    public void boardPatients(int number) {
        if (number < 0) {
            throw new InvalidOperationException("Number of patients cannot be negative.");
        }
        if (currentPatients + number > patientCapacity) {
            throw new InsufficientResourceException("Insufficient patient capacity on " + getId());
        }
        currentPatients += number;
    }
    @Override
    public void releasePatients(int number) {
        if (number < 0) {
            throw new InvalidOperationException("Number of patients cannot be negative.");
        }
        if (number > currentPatients) {
            throw new InvalidOperationException("Cannot release more patients than currently onboard.");
        }
        currentPatients -= number;
    }
    @Override
    public int getPatientCapacity() {
        return patientCapacity;
    }
    @Override
    public int getCurrentPatients() {
        return currentPatients;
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
        if (!(incident instanceof MedicalIncident)) {
            return false;
        }
        MedicalIncident medical = (MedicalIncident) incident;

        int neededPatientSpace = (int) medical.getWorkload(); // patientCount
        if (patientCapacity - currentPatients < neededPatientSpace) {
            return false;
        }

        double roundTrip = 2 * incident.getDistanceFromBase();
        return hasFuelFor(roundTrip);
    }
    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        score += 3 * currentPatients;

        if (fuelLevel < policy.getLowFuelThreshold() * fuelCapacity) {
            score += policy.getLowFuelPenalty();
        }
        return score;
    }
    public void restoreResources(double fuelLevel, int currentPatients) {

        if (fuelLevel < 0 || fuelLevel > fuelCapacity) {
            throw new InvalidOperationException("Invalid fuel level.");
        }

        if (currentPatients < 0 || currentPatients > patientCapacity) {
            throw new InvalidOperationException("Invalid patient count.");
        }

        this.fuelLevel = fuelLevel;
        this.currentPatients = currentPatients;
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Fuel Level: " + fuelLevel + " / " + fuelCapacity);
        System.out.println("Patients: " + currentPatients + " / " + patientCapacity);
    }
}
