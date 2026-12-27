package Units;
import Exception.InvalidOperationException;
public class GroundResponseUnit extends ResponseUnit{
    private double trafficFactor;
    public GroundResponseUnit(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed);
        if (trafficFactor < 1.0) {
            throw new InvalidOperationException("Traffic factor must be greater than or equal to 1.0.");
        }
        this.trafficFactor = trafficFactor;
    }
    public double getTrafficFactor() {
        return trafficFactor;
    }
    @Override
    public double estimateArrivalTime(double distance) {
        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        return (distance / getMaxSpeed()) * trafficFactor;
    }

    @Override
    public void move(double distance) {
        if (distance < 0) {
            throw new InvalidOperationException("Distance cannot be negative.");
        }
        super.move(distance);
        System.out.println("Ground unit " + getId() + " driving " + distance + " km through traffic.");
    }
}
