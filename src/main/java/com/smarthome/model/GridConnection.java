package com.smarthome.model;
import com.smarthome.exceptions.OverloadException;
import java.util.Objects;

public class GridConnection {
    private static final double EPSILON = 1e-9;
    private static final double MAX_VALUE_LIMIT = 1000000.0;
    private boolean available;
    private double maxMeterLoadKw;
    private double pricePerKwh;
    private double totalGridUsedKwh;
    private double currentImportKw;

    public GridConnection(){
        this(8.0,2.0);
    }
    public GridConnection(double maxMeterLoadKw, double pricePerKwh) {
        validatePositive(maxMeterLoadKw, "maxMeterLoadKw");
        validateNonNegative(pricePerKwh, "pricePerKwh");
        this.maxMeterLoadKw = maxMeterLoadKw;
        this.pricePerKwh = pricePerKwh;
        available = true;
        totalGridUsedKwh = 0.0;
        currentImportKw = 0.0;
    }
    public double drawPower(double kw)throws OverloadException{
        validateNonNegative(kw,"kw");
        if(kw <= EPSILON){
            currentImportKw = 0.0;
            return 0.0;
        }
        if(!isAvailable()){
            currentImportKw = 0.0;
            throw new OverloadException("Utility grid is unavailable; cannot draw " + kw + " kW",kw);
        }
        if (kw > maxMeterLoadKw + EPSILON){
            currentImportKw = 0.0;
            throw new OverloadException("Requested load " + kw + " kW exceeds grid meter limit of " + maxMeterLoadKw + " kW",kw - maxMeterLoadKw);
        }
        currentImportKw = kw;
        totalGridUsedKwh += kw;
        return kw*pricePerKwh;
    }
    public boolean isAvailable() {
        return available;
    }
    public void setAvailable(boolean available) {
        if (!available){currentImportKw = 0.0;}
        this.available = available;
    }
    public double getMaxMeterLoadKw() {
        return maxMeterLoadKw;
    }
    public void setMaxMeterLoadKw(double maxMeterLoadKw) {
        validatePositive(maxMeterLoadKw,"maxMeterLoadKw");
        this.maxMeterLoadKw = maxMeterLoadKw;
    }
    public double getPricePerKwh() {
        return pricePerKwh;
    }
    public void setPricePerKwh(double pricePerKwh) {
        validateNonNegative(pricePerKwh,"pricePerKwh");
        this.pricePerKwh = pricePerKwh;
    }
    public double getTotalGridUsedKwh() {
        return totalGridUsedKwh;
    }
    public void setTotalGridUsedKwh(double totalGridUsedKwh) {
        validateNonNegative(totalGridUsedKwh,"totalGridUsedKwh");
        this.totalGridUsedKwh = totalGridUsedKwh;
    }
    public double getCurrentImportKw() {
        return currentImportKw;
    }
    public void resetCurrentImport(){
        currentImportKw = 0.0;
    }
    private static void validatePositive(double value,String fieldName) {
        if (!Double.isFinite(value) || value <= 0.0 || value > MAX_VALUE_LIMIT) {
            throw new IllegalArgumentException(fieldName + " must be > 0 and <= " + MAX_VALUE_LIMIT + ": " + value);
        }
    }
    private static  void validateNonNegative(double value,String fieldName){
        if (!Double.isFinite(value) || value < 0.0 || value > MAX_VALUE_LIMIT) {
            throw new IllegalArgumentException(fieldName + " must be >= 0 and <= " + MAX_VALUE_LIMIT + ": " + value);
        }
    }
    @Override
    public String toString(){
        return "[" + "Available: " + isAvailable() + ", Meter Load: " + getMaxMeterLoadKw() + ", Price: " + getPricePerKwh() + ", Grid Used: " + getTotalGridUsedKwh() + ", Current Import: " + getCurrentImportKw() + "]";
    }
    @Override
    public boolean equals(Object o){
        if (this == o){
            return true;
        }
        if (o == null || getClass() != o.getClass()){
            return false;
        }
        GridConnection other = (GridConnection) o;
        return available == other.isAvailable() && Double.compare(other.maxMeterLoadKw,maxMeterLoadKw) == 0 && Double.compare(other.pricePerKwh,pricePerKwh) == 0 && Double.compare(other.totalGridUsedKwh,totalGridUsedKwh) == 0 && Double.compare(other.currentImportKw,currentImportKw) == 0 ;
    }
    @Override
    public int hashCode(){
        return Objects.hash(available, maxMeterLoadKw, pricePerKwh, totalGridUsedKwh, currentImportKw);
    }
}
