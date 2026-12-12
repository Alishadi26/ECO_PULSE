package com.smarthome.model;
import java.util.ArrayList;
public class HourlySnapshot {
    private int hour;
    private int dayNumber;
    private String weather;
    private boolean blackoutMode;
    private String status;
    private String statusMessage;
    private double homeLoadKw;
    private double solarProducedKw;
    private double solarToHomeKwh;
    private double solarToBatteryKwh;
    private double batteryToHomeKwh;
    private double gridToHomeKwh;
    private double gridToBatteryKwh;
    private double curtailedSolarKwh;
    private double batterySocPercent;
    private ArrayList<String> shedApplianceNames;


    public HourlySnapshot(int hour, int dayNumber, String weather, boolean blackoutMode, String status, String statusMessage, double homeLoadKw, double solarProducedKw, double solarToHomeKwh, double solarToBatteryKwh, double batteryToHomeKwh, double gridToHomeKwh, double gridToBatteryKwh, double curtailedSolarKwh, double batterySocPercent, ArrayList<String> shedApplianceNames) {
        this.hour = hour;
        this.dayNumber = dayNumber;
        this.weather = weather;
        this.blackoutMode = blackoutMode;
        this.status = status;
        this.statusMessage = statusMessage;
        this.homeLoadKw = homeLoadKw;
        this.solarProducedKw = solarProducedKw;
        this.solarToHomeKwh = solarToHomeKwh;
        this.solarToBatteryKwh = solarToBatteryKwh;
        this.batteryToHomeKwh = batteryToHomeKwh;
        this.gridToHomeKwh = gridToHomeKwh;
        this.gridToBatteryKwh = gridToBatteryKwh;
        this.curtailedSolarKwh = curtailedSolarKwh;
        this.batterySocPercent = batterySocPercent;
        this.shedApplianceNames = (shedApplianceNames == null) ? new ArrayList<>() : new ArrayList<>(shedApplianceNames);
    }

    public int getHour() {
        return hour;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public String getWeather() {
        return weather;
    }

    public boolean isBlackoutMode() {
        return blackoutMode;
    }

    public String getStatus() {
        return status;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public double getHomeLoadKw() {
        return homeLoadKw;
    }

    public double getSolarProducedKw() {
        return solarProducedKw;
    }

    public double getSolarToHomeKwh() {
        return solarToHomeKwh;
    }

    public double getSolarToBatteryKwh() {
        return solarToBatteryKwh;
    }

    public double getBatteryToHomeKwh() {
        return batteryToHomeKwh;
    }

    public double getGridToHomeKwh() {
        return gridToHomeKwh;
    }

    public double getGridToBatteryKwh() {
        return gridToBatteryKwh;
    }

    public double getCurtailedSolarKwh() {
        return curtailedSolarKwh;
    }

    public double getBatterySocPercent() {
        return batterySocPercent;
    }

    public ArrayList<String> getShedApplianceNames() {
        return new ArrayList<>(shedApplianceNames);
    }
}
