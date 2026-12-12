package com.smarthome.model;

public class BatteryBank extends EnergyDevice {
    public static final double MIN_RESERVE_PERCENT =10.0;
    public static final double MAX_RESERVE_PERCENT = 80.0;
    public static final String STATUS_IDLE = "Idle";
    public static final String STATUS_CHARGING = "Charging";
    public static final String STATUS_DISCHARGING = "Discharging";
    public static final String STATUS_FULL_STANDBY = "Full Standby";
    public static final String STATUS_RESERVE_LIMIT = "Reserve Limit";
    public static final String STATUS_DEPLETED = "Depleted";
    private static final double EPSILON = 1e-9;
    private static final double MAX_LIMIT = 10000.0;
    private  double capacityKwh;
    private  double currentChargeKwh;
    private  double maxOutputKw;
    private  double maxChargeRateKw ;
    private  double reservePercentage;
    private  double efficiency;
    private  double currentPowerKw;
    private  String status;

    public BatteryBank(){
        this("DEV-000","Battery Bank",8.0,80.0,3.0,2.0,40.0,.95);
    }
    public BatteryBank(String id, String name, double capacityKwh, double initialChargePercent,
                       double maxOutputKw, double maxChargeRateKw, double reservePercentage, double efficiency) {
        super(id, name, true);
        validatePositive(capacityKwh, "capacityKwh");
        validatePercent(initialChargePercent);
        validatePositive(maxOutputKw, "maxOutputKw");
        validatePositive(maxChargeRateKw, "maxChargeRateKw");
        validateReserveRange(reservePercentage);
        validateEfficiency(efficiency);
        this.capacityKwh = capacityKwh;
        this.efficiency = efficiency;
        this.maxOutputKw = maxOutputKw;
        this.maxChargeRateKw = maxChargeRateKw;
        this.reservePercentage = reservePercentage;
        this.currentChargeKwh = (initialChargePercent / 100.0) * capacityKwh;
        this.currentPowerKw = 0.0;
        this.status = computeIdleStatus(false);
    }
    @Override
    public double getCurrentPowerKw() {
        if(isActive()) {return currentPowerKw;}
            else {return 0.0;}
    }
    public double getCapacityKwh() {
        return capacityKwh;
    }
    public void setCapacityKwh(double capacityKwh) {
        validatePositive(capacityKwh, "capacityKwh");
        this.capacityKwh = capacityKwh;
        if (this.currentChargeKwh > capacityKwh) {
            this.currentChargeKwh = capacityKwh;
        }
        this.status = computeIdleStatus(false);
    }
    public double getCurrentChargeKwh() {
        return currentChargeKwh;
    }
    public void setCurrentChargeKwh(double currentChargeKwh) {
        validateNonNegative(currentChargeKwh, "currentChargeKwh");
        if (currentChargeKwh > capacityKwh) {
            throw new IllegalArgumentException("currentChargeKwh cannot exceed capacityKwh (" + capacityKwh + "): " + currentChargeKwh);
        }
        this.currentChargeKwh = currentChargeKwh;
        this.status = computeIdleStatus(false);
    }
    public double getMaxOutputKw() {
        return maxOutputKw;
    }
    public void setMaxOutputKw(double maxOutputKw) {
        validatePositive(maxOutputKw, "maxOutputKw");
        this.maxOutputKw = maxOutputKw;
    }
    public double getReservePercentage() {
        return reservePercentage;
    }
    public void setReservePercentage(double reservePercentage) {
        validateReserveRange(reservePercentage);
        this.reservePercentage = reservePercentage;
        this.status = computeIdleStatus(false);
    }
    public double getMaxChargeRateKw() {
        return maxChargeRateKw;
    }
    public void setMaxChargeRateKw(double maxChargeRateKw) {
        validatePositive(maxChargeRateKw, "maxChargeRateKw");
        this.maxChargeRateKw = maxChargeRateKw;
    }
    public double getEfficiency() {
        return efficiency;
    }
    public void setEfficiency(double efficiency) {
        validateEfficiency(efficiency);
        this.efficiency = efficiency;
    }
    public String getStatus(){
        return status;
    }
    @Override
    public void turnOn() {
        super.turnOn();
        this.status = computeIdleStatus(false);
    }
    @Override
    public void turnOff() {
        super.turnOff();
        currentPowerKw = 0.0;
        status = STATUS_IDLE;
    }
    public double charge(double inputKwh){
        validateNonNegative(inputKwh, "inputKwh");
        if (!isActive() || inputKwh <= EPSILON ){
            currentPowerKw = 0.0;
            return 0.0;
        }
        double headroom = Math.max(0.0,capacityKwh-currentChargeKwh);
        if (headroom <= EPSILON){
            currentPowerKw = 0.0;
            status = STATUS_FULL_STANDBY;
            return 0.0;
        }
        double acceptedInput = Math.min(inputKwh,Math.min(maxChargeRateKw,(headroom/efficiency)));
        currentChargeKwh = Math.min(capacityKwh,currentChargeKwh+(acceptedInput*efficiency));
        currentPowerKw = acceptedInput;
        if (capacityKwh-currentChargeKwh <= EPSILON){status = STATUS_FULL_STANDBY;}
            else {status = STATUS_CHARGING;}
        return acceptedInput;
    }
    public double discharge(double requestedKwh,boolean emergency){
        validateNonNegative(requestedKwh, "requestedKwh");
        if (!isActive() || requestedKwh <= EPSILON ){
            currentPowerKw = 0.0;
            return 0.0;
        }
        double floor;
        if (emergency){ floor = 0.0;}
            else{floor = (reservePercentage/100)*capacityKwh;}
        double availableStored = Math.max(0.0,currentChargeKwh-floor);
        if (availableStored<= EPSILON){
            currentPowerKw = 0.0;
            status = computeExhaustedStatus(emergency);
            return  0.0;
        }
        double delivered = Math.min(requestedKwh,Math.min(maxOutputKw,(availableStored*efficiency)));
        currentChargeKwh = Math.max(floor,currentChargeKwh-(delivered/efficiency));
        currentPowerKw = delivered;
        if (currentChargeKwh-floor <= EPSILON){
            status = computeExhaustedStatus(emergency);
        }else {status = STATUS_DISCHARGING;}
        return delivered;
    }
    public double getDeliverableKwh(boolean emergency){
        if(!isActive()){return 0.0;}
        double floor;
        if (emergency){floor = 0.0;}
            else {floor = getReserveFloorKwh();}
        double availableStored = Math.max(0.0,currentChargeKwh - floor);
        return Math.min(maxOutputKw,availableStored * efficiency);
    }
    public double getChargeHeadroomKwh(){
        return Math.max(0.0,capacityKwh - currentChargeKwh);
    }
    public double getNeededToReserveKwh(){
        return Math.max(0.0,getReserveFloorKwh() - currentChargeKwh);
    }
    public double getChargePercentage(){
        return (currentChargeKwh/capacityKwh) * 100;
    }
    public double getReserveFloorKwh(){
        return (reservePercentage/100) * capacityKwh;
    }
    public void markIdle(boolean blackoutMode){
        currentPowerKw =0.0;
        status = computeIdleStatus(blackoutMode);
    }
    public void resetToChargePercent(double percent){
        validatePercent(percent);
        currentChargeKwh = (percent/100) * capacityKwh;
        currentPowerKw = 0.0;
        status = computeIdleStatus(false);
    }
    private String computeExhaustedStatus(boolean emergency){
        if (emergency || currentChargeKwh <= EPSILON){return STATUS_DEPLETED;}
            else {return STATUS_RESERVE_LIMIT;}
    }
    private String computeIdleStatus(boolean blackoutMode){
        if (currentChargeKwh <= EPSILON){
            return STATUS_DEPLETED;
        } else if (capacityKwh - currentChargeKwh <= EPSILON) {
            return STATUS_FULL_STANDBY;
        } else if (!blackoutMode && currentChargeKwh <= getReserveFloorKwh() + EPSILON) {
            return STATUS_RESERVE_LIMIT;
        }else {
            return STATUS_IDLE;
        }
    }
    private static void validatePositive(double value,String fieldName){
        if (!Double.isFinite(value) || value <= 0.0 || value > MAX_LIMIT) {
            throw new IllegalArgumentException(fieldName + " must be > 0 and <= " + MAX_LIMIT + ": " + value);
        }
    }
    private static void validateNonNegative(double value,String fieldName){
        if (!Double.isFinite(value) || value < 0.0 || value > MAX_LIMIT) {
            throw new IllegalArgumentException(fieldName + " must be >= 0 and <= " + MAX_LIMIT + ": " + value);
        }
    }
    private static void validatePercent(double value){
        if (!Double.isFinite(value) || value < 0.0 || value > 100.0) {
            throw new IllegalArgumentException("Percent must be between 0 and 100: " + value);
        }
    }
    private static void validateEfficiency(double value){
        if (!Double.isFinite(value) || value <= 0.0 || value > 1.0) {
            throw new IllegalArgumentException("Efficiency must be > 0 and <= 1.0: " + value);
        }
    }
    private static void validateReserveRange(double value){
        if (!Double.isFinite(value) || value < MIN_RESERVE_PERCENT || value > MAX_RESERVE_PERCENT) {
            throw new IllegalArgumentException("Reserve percentage must be between " + MIN_RESERVE_PERCENT + " and " + MAX_RESERVE_PERCENT + ": " + value);
        }
    }
    @Override
    public String toString(){
        return "[Id : " + getId() + ", Name: " + getName() +", Active: " + isActive() + ", Capacity: " + getCapacityKwh() + ", Current Charge: " + getCurrentChargeKwh() + ", Reserve: " + getReservePercentage() + ", Status: " + getStatus() + "]";
    }
}