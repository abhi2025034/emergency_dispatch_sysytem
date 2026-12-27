package Dispatch;

public class DispatchPolicy {
    private double lowFuelThreshold;
    private double lowFuelPenalty;
    private double lowBatteryThreshold;
    private double lowBatteryPenalty;
    private double lowWaterThreshold;
    private double lowWaterPenalty;
    private double lowSupplyThreshold;
    private double lowSupplyPenalty;
    // penalty values
    public static final double DEFAULT_LOW_FUEL_THRESHOLD = 0.25;
    public static final double DEFAULT_LOW_FUEL_PENALTY = 12;
    public static final double DEFAULT_LOW_BATTERY_THRESHOLD = 0.30;
    public static final double DEFAULT_LOW_BATTERY_PENALTY = 15;
    public static final double DEFAULT_LOW_WATER_THRESHOLD = 0.40;
    public static final double DEFAULT_LOW_WATER_PENALTY = 20;
    public static final double DEFAULT_LOW_SUPPLY_THRESHOLD = 0.25;
    public static final double DEFAULT_LOW_SUPPLY_PENALTY = 10;

    public DispatchPolicy(double lowFuelThreshold, double lowFuelPenalty,
                          double lowBatteryThreshold, double lowBatteryPenalty,
                          double lowWaterThreshold, double lowWaterPenalty,
                          double lowSupplyThreshold, double lowSupplyPenalty) {
        this.lowFuelThreshold = lowFuelThreshold;
        this.lowFuelPenalty = lowFuelPenalty;
        this.lowBatteryThreshold = lowBatteryThreshold;
        this.lowBatteryPenalty = lowBatteryPenalty;
        this.lowWaterThreshold = lowWaterThreshold;
        this.lowWaterPenalty = lowWaterPenalty;
        this.lowSupplyThreshold = lowSupplyThreshold;
        this.lowSupplyPenalty = lowSupplyPenalty;
    }
    public DispatchPolicy() {
        this(DEFAULT_LOW_FUEL_THRESHOLD, DEFAULT_LOW_FUEL_PENALTY,
                DEFAULT_LOW_BATTERY_THRESHOLD, DEFAULT_LOW_BATTERY_PENALTY,
                DEFAULT_LOW_WATER_THRESHOLD, DEFAULT_LOW_WATER_PENALTY,
                DEFAULT_LOW_SUPPLY_THRESHOLD, DEFAULT_LOW_SUPPLY_PENALTY);
    }
    public double getLowFuelThreshold() {
        return lowFuelThreshold;
    }
    public double getLowFuelPenalty() {
        return lowFuelPenalty;
    }
    public double getLowBatteryThreshold() {
        return lowBatteryThreshold;
    }
    public double getLowBatteryPenalty() {
        return lowBatteryPenalty;
    }
    public double getLowWaterThreshold() {
        return lowWaterThreshold;
    }
    public double getLowWaterPenalty() {
        return lowWaterPenalty;
    }
    public double getLowSupplyThreshold() {
        return lowSupplyThreshold;
    }
    public double getLowSupplyPenalty() {
        return lowSupplyPenalty;
    }
    public void setLowFuelThreshold(double lowFuelThreshold) {
        this.lowFuelThreshold = lowFuelThreshold;
    }
    public void setLowFuelPenalty(double lowFuelPenalty) {
        this.lowFuelPenalty = lowFuelPenalty;
    }
    public void setLowBatteryThreshold(double lowBatteryThreshold) {
        this.lowBatteryThreshold = lowBatteryThreshold;
    }
    public void setLowBatteryPenalty(double lowBatteryPenalty) {
        this.lowBatteryPenalty = lowBatteryPenalty;
    }
    public void setLowWaterThreshold(double lowWaterThreshold) {
        this.lowWaterThreshold = lowWaterThreshold;
    }
    public void setLowWaterPenalty(double lowWaterPenalty) {
        this.lowWaterPenalty = lowWaterPenalty;
    }
    public void setLowSupplyThreshold(double lowSupplyThreshold) {
        this.lowSupplyThreshold = lowSupplyThreshold;
    }
    public void setLowSupplyPenalty(double lowSupplyPenalty) {
        this.lowSupplyPenalty = lowSupplyPenalty;
    }
}
