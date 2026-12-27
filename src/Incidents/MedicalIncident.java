package Incidents;
import Exception.InvalidOperationException;
public class MedicalIncident extends Incident {
    private int patientCount;
    private int criticalPatients;

    public MedicalIncident(String id, String description, double distanceFromBase, int severity,
                           int patientCount, int criticalPatients) {
        super(id, description, distanceFromBase, severity);

        if (patientCount < 0) {
            throw new InvalidOperationException("Patient count cannot be negative.");
        }
        if (criticalPatients < 0) {
            throw new InvalidOperationException("Critical patients cannot be negative.");
        }
        if (criticalPatients > patientCount) {
            throw new InvalidOperationException("Critical patients cannot exceed patient count.");
        }
        this.patientCount = patientCount;
        this.criticalPatients = criticalPatients;
    }
    public int getPatientCount() {
        return patientCount;
    }
    public int getCriticalPatients() {
        return criticalPatients;
    }
    @Override
    public String getRequiredCapability() {
        return "MEDICAL";
    }
    @Override
    public double getPriorityWeight() {
        return 6 * getSeverity() + 3 * criticalPatients;
    }
    @Override
    public double getWorkload() {
        return patientCount;
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Patient Count: " + patientCount);
        System.out.println("Critical Patients: " + criticalPatients);
    }
}
