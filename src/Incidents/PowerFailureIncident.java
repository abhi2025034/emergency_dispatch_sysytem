package Incidents;

import Exception.InvalidOperationException;

public class PowerFailureIncident extends Incident {

    private int affectedUsers;
    private boolean criticalFacilities;
    private double outageDuration;

    public PowerFailureIncident(
            String id,
            String description,
            double distanceFromBase,
            int severity,
            int affectedUsers,
            boolean criticalFacilities,
            double outageDuration) {

        super(id, description, distanceFromBase, severity);

        if (affectedUsers < 0) {
            throw new InvalidOperationException(
                    "Affected users cannot be negative.");
        }

        if (outageDuration < 0) {
            throw new InvalidOperationException(
                    "Outage duration cannot be negative.");
        }

        this.affectedUsers = affectedUsers;
        this.criticalFacilities = criticalFacilities;
        this.outageDuration = outageDuration;
    }

    public int getAffectedUsers() {
        return affectedUsers;
    }

    public boolean isCriticalFacilities() {
        return criticalFacilities;
    }

    public double getOutageDuration() {
        return outageDuration;
    }

    @Override
    public String getRequiredCapability() {
        return "POWER";
    }

    @Override
    public double getPriorityWeight() {

        double priority = 5 * getSeverity();

        if (criticalFacilities) {
            priority += 10;
        }

        priority += Math.min(affectedUsers / 100.0, 10.0);

        priority += Math.min(outageDuration / 60.0, 10.0);

        return priority;
    }

    @Override
    public double getWorkload() {

        return Math.ceil(
                getSeverity()
                        + affectedUsers / 500.0
                        + outageDuration / 120.0
        );
    }

    @Override
    public void displayInfo() {

        System.out.println("----- Power Failure Incident -----");
        System.out.println("ID: " + getId());
        System.out.println("Description: " + getDescription());
        System.out.println("Distance: " + getDistanceFromBase() + " km");
        System.out.println("Severity: " + getSeverity());
        System.out.println("Affected Users: " + affectedUsers);
        System.out.println("Critical Facilities: " + criticalFacilities);
        System.out.println("Outage Duration: " + outageDuration + " minutes");
        System.out.println("Status: " + getStatus());
        System.out.println("Assigned Unit: " + getAssignedUnitId());
        System.out.println("Priority: " + getPriorityWeight());
        System.out.println("Workload: " + getWorkload());
    }
}