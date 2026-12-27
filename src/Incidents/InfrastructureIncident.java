package Incidents;
import Exception.InvalidOperationException;

public class InfrastructureIncident extends Incident {
    private int affectedUsers;
    private boolean criticalService;
    public InfrastructureIncident(String id, String description, double distanceFromBase, int severity,int affectedUsers, boolean criticalService) {
        super(id, description, distanceFromBase, severity);
        if (affectedUsers < 0) {
            throw new InvalidOperationException("Affected users cannot be negative.");
        }
        this.affectedUsers = affectedUsers;
        this.criticalService = criticalService;
    }
    public int getAffectedUsers() {
        return affectedUsers;
    }
    public boolean isCriticalService() {
        return criticalService;
    }
    @Override
    public String getRequiredCapability() {
        return "REPAIR";
    }
    @Override
    public double getPriorityWeight() {
        double weight = 5 * getSeverity();

        if (criticalService) {
            weight += 10;
        }
        double userComponent = affectedUsers / 100.0;
        if (userComponent > 10) {
            userComponent = 10;
        }
        weight += userComponent;
        return weight;
    }
    @Override
    public double getWorkload() {
        return Math.ceil(getSeverity() + affectedUsers / 500.0);
    }
    @Override
    public void displayInfo() {
        super.displayInfo();
        System.out.println("Affected Users: " + affectedUsers);
        System.out.println("Critical Service: " + criticalService);
    }
}
