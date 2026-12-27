package Units;
import Dispatch.DispatchPolicy;
import Incidents.Incident;
import Exception.InvalidOperationException;
public class ResponseUnit {
    private String id;
    private String name;
    private double maxSpeed;
    private double totalDistanceTravelled;
    private boolean available;
    private String assignedIncidentId;
    private int completedIncidents;
    //CONSTRUCTOR
    public  ResponseUnit(String id,String name,double maxSpeed){
        if (id==null || id.isEmpty()){
            throw new InvalidOperationException("ID cannot be null or empty.");
        }
        if (name==null || name.isEmpty()){
            throw new InvalidOperationException("Name cannot be null or empty.");
        }
        if (maxSpeed<=0){
            throw new InvalidOperationException("MaxSpeed must be greater than Zero.");
        }
        this.id=id;
        this.name=name;
        this.maxSpeed=maxSpeed;
        this.totalDistanceTravelled=0;
        this.available=true;
        this.assignedIncidentId=null;
        this.completedIncidents=0;
    }
    //Getters
    public String getId() {
        return id;
    }
    public String getName(){
        return name;
    }
    public double getMaxSpeed() {
        return maxSpeed;
    }

    public double getTotalDistanceTravelled() {
        return totalDistanceTravelled;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getAssignedIncidentId() {
        return assignedIncidentId;
    }

    public int getCompletedIncidents() {
        return completedIncidents;
    }
    public void  move(double distance){
        if (distance<0){
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        totalDistanceTravelled+=distance;
        System.out.println("Unit"+id+" travelling"+distance+" km.");
    }
    public double estimateArrivalTime(double distance){
        if (distance<0){
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        return distance/maxSpeed;
    }
    public String getCapability(){
        return  "GENERAL";

    }
    public boolean canHandle(Incident incident){
        if (incident==null) {
            return false;
        }
        String unitCapability=getCapability();
        String incidentCapability=incident.getRequiredCapability();
        return unitCapability.equals("GENERAL")||unitCapability.equals(incidentCapability);
    }
    public boolean hasResourceFor(Incident incident){
        return true;
    }
    public double calculateDispatchScore(Incident incident,DispatchPolicy policy){
        double arrivalTimeInMinutes=estimateArrivalTime(incident.getDistanceFromBase())*60;
        return arrivalTimeInMinutes-incident.getPriorityWeight();
    }
    //assign an incident
    public void assignIncident(String incidentId){
        if(!available){
            throw new InvalidOperationException("Unit is already assigned to an incident.");
        }
        if(incidentId == null || incidentId.trim().isEmpty()) {
            throw new InvalidOperationException("Incident ID cannot be null or empty.");
        }
        assignedIncidentId = incidentId;
        available = false;

    }
    public void performWork(Incident incident) {
        if (incident == null) {
            throw new InvalidOperationException("Incident cannot be null.");
        }
        System.out.println("Unit " + id + " is performing work for incident " + incident.getId());
    }
    public boolean checkAvailability(){
        return available;
    }

    public void releaseUnit(){
        assignedIncidentId=null;
        available=true;
    }
    public void releaseIncident(){
        assignedIncidentId = null;
        available = true;
    }
    public boolean isAssignedTo(String incidentId){
        if (incidentId==null || assignedIncidentId==null){
            return false;
        }
        return assignedIncidentId.equals(incidentId);
    }
    public void incrementCompletedIncidents(){
        completedIncidents++;
    }
    public void restoreState(double totalDistanceTravelled, boolean available,
                             String assignedIncidentId, int completedIncidents) {
        this.totalDistanceTravelled = totalDistanceTravelled;
        this.available = available;
        this.assignedIncidentId = assignedIncidentId;
        this.completedIncidents = completedIncidents;
    }
    public void displayInfo() {

        System.out.println("ID: " + id);
        System.out.println("Name: " + name);
        System.out.println("Maximum Speed: " + maxSpeed);
        System.out.println("Total Distance Travelled: " + totalDistanceTravelled);
        System.out.println("Available: " + available);
        System.out.println("Assigned Incident ID: " + assignedIncidentId);
        System.out.println("Completed Incidents: " + completedIncidents);
        System.out.println("Capability: " + getCapability());
    }
}




