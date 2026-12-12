package com.smarthome.model;

import java.util.ArrayList;

public class HourlySnapshot {
    private final int hour;
    private final int dayNumber;
    private final String weather;
    private final boolean blackoutMode;
    private final String status;
    private final String statusMessage;
    private final double homeLoadKw;
    private final double solarProducedKw;
    private final double solarToHomeKwh;
    private final double solarToBatteryKwh;
    private final double batteryToHomeKwh;
    private final double gridToHomeKwh;
    private final double gridToBatteryKwh;
    private final double curtailedSolarKwh;
    private final double batterySocPercent;
    private final ArrayList<String> shedApplianceNames;

    public HourlySnapshot(int hour, int dayNumber, String weather, boolean blackoutMode, String status,
                          String statusMessage, double homeLoadKw, double solarProducedKw, double solarToHomeKwh,
                          double solarToBatteryKwh, double batteryToHomeKwh, double gridToHomeKwh,
                          double gridToBatteryKwh, double curtailedSolarKwh, double batterySocPercent,
                          ArrayList<String> shedApplianceNames) {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("Hour must be between 0 and 23: " + hour);
        }
        if (dayNumber < 1) {
            throw new IllegalArgumentException("Day number must be >= 1: " + dayNumber);
        }
        if (weather == null || weather.trim().isEmpty()) {
            throw new IllegalArgumentException("Weather cannot be null or empty.");
        }
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("Status cannot be null or empty.");
        }
        if (statusMessage == null) {
            throw new IllegalArgumentException("Status message cannot be null.");
        }
        if (!Double.isFinite(homeLoadKw) || homeLoadKw < 0.0
                || !Double.isFinite(solarProducedKw) || solarProducedKw < 0.0
                || !Double.isFinite(solarToHomeKwh) || solarToHomeKwh < 0.0
                || !Double.isFinite(solarToBatteryKwh) || solarToBatteryKwh < 0.0
                || !Double.isFinite(batteryToHomeKwh) || batteryToHomeKwh < 0.0
                || !Double.isFinite(gridToHomeKwh) || gridToHomeKwh < 0.0
                || !Double.isFinite(gridToBatteryKwh) || gridToBatteryKwh < 0.0
                || !Double.isFinite(curtailedSolarKwh) || curtailedSolarKwh < 0.0) {
            throw new IllegalArgumentException("Energy and power values must be finite and >= 0.");
        }
        if (!Double.isFinite(batterySocPercent) || batterySocPercent < 0.0 || batterySocPercent > 100.0) {
            throw new IllegalArgumentException("Battery SOC percent must be between 0 and 100: " + batterySocPercent);
        }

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

    @Override
    public String toString() {
        return String.format(
                "HourlySnapshot[Day %d %02d:00, weather=%s, blackout=%b, status=%s, load=%.2f kW, solar=%.2f kW, grid=%.2f kWh, battery=%.1f%%]",
                dayNumber, hour, weather, blackoutMode, status, homeLoadKw, solarProducedKw,
                gridToHomeKwh + gridToBatteryKwh, batterySocPercent);
    }
}
