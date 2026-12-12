package com.smarthome.model;

public class SolarPanel extends EnergyDevice implements PowerProducer {
    private static final int SUNRISE_HOUR = 6;
    private static final int SUNSET_HOUR = 18;
    private static final double MAX_CAPACITY_LIMIT_KW = 10000.0;
    private double maxCapacityKw;
    private double efficiency;
    private double currentOutputKw;

    public SolarPanel(){
        this("DEV-000","Solar Panel",4.0,0.85);
    }

    public SolarPanel(String id, String name, double maxCapacityKw, double efficiency) {
        super(id, name, true);
        validateCapacity(maxCapacityKw);
        validateEfficiency(efficiency);
        this.maxCapacityKw = maxCapacityKw;
        this.efficiency = efficiency;
        currentOutputKw = 0.0;
    }
    @Override
    public void turnOff(){
        super.turnOff();
        currentOutputKw = 0.0;
    }
    public double previewPowerKw(int hour,String weather){
        if (hour < 0 || hour > 23){throw new IllegalArgumentException("Hour " + hour + " does not exist (must be 0-23)");}
        double weatherMultiplier = Weather.getMultiplier(weather);
        if (!isActive() || hour < SUNRISE_HOUR || hour >= SUNSET_HOUR){
            return 0.0;
        }else{
            double ratio = (double) (hour - SUNRISE_HOUR) / (SUNSET_HOUR - SUNRISE_HOUR);
            double sunFactor = Math.sin(Math.PI * ratio);
            return maxCapacityKw * efficiency * weatherMultiplier * sunFactor;
        }
    }
    @Override
    public double generatePowerKw(int hour,String weather){
        return currentOutputKw = previewPowerKw(hour, weather);
    }
    @Override
    public double getCurrentPowerKw(){
        if (isActive()){
            return currentOutputKw;
        }else {return 0.0;}
    }
    public double getMaxCapacityKw() {
        return maxCapacityKw;
    }
    public void setMaxCapacityKw(double maxCapacityKw) {
        validateCapacity(maxCapacityKw);
        this.maxCapacityKw = maxCapacityKw;
    }
    public double getEfficiency() {
        return efficiency;
    }
    public void setEfficiency(double efficiency) {
        validateEfficiency(efficiency);
        this.efficiency = efficiency;
    }
    public double getCurrentOutputKw() {
        return currentOutputKw;
    }
    private static void validateCapacity(double value){
        if(!Double.isFinite(value) || value <= 0.0 || value > MAX_CAPACITY_LIMIT_KW){throw new IllegalArgumentException(value + " is Invalid");}
    }
    private static void validateEfficiency(double value){
            if(!Double.isFinite(value) || value <= 0.0 || value > 1.0){throw new IllegalArgumentException(value + " is Invalid");}
    }
    @Override
    public String toString(){
        return "[id=" + getId() +  ", name=" + getName()  + ", active=" + isActive() + ", maxCapacityKw=" + maxCapacityKw + ", efficiency=" + efficiency + ", currentOutputKw=" +currentOutputKw + "]";
    }
}