package com.smarthome.io;

import com.smarthome.model.Appliance;
import com.smarthome.model.BatteryBank;
import com.smarthome.model.CriticalAppliance;
import com.smarthome.model.GridConnection;
import com.smarthome.model.NonCriticalAppliance;
import com.smarthome.model.SmartHome;
import com.smarthome.model.SolarPanel;
import com.smarthome.model.Weather;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Scanner;

public final class HomeFileManager {
    public static final String SAVE_HEADER = "# SMART-HOME-SAVE-V1";

    private HomeFileManager() {
    }

    public static void saveState(SmartHome home, File file) throws IOException {
        if (home == null || file == null) {
            throw new IOException("Home and target file must not be null.");
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Could not create parent directory: " + parent.getPath());
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();

        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            out.println(SAVE_HEADER);
            out.println("SOLAR_MAX_CAPACITY_KW=" + solar.getMaxCapacityKw());
            out.println("SOLAR_EFFICIENCY=" + solar.getEfficiency());
            out.println("SOLAR_ACTIVE=" + solar.isActive());
            out.println("BATTERY_CAPACITY_KWH=" + battery.getCapacityKwh());
            out.println("BATTERY_CHARGE_KWH=" + battery.getCurrentChargeKwh());
            out.println("BATTERY_MAX_OUTPUT_KW=" + battery.getMaxOutputKw());
            out.println("BATTERY_MAX_CHARGE_RATE_KW=" + battery.getMaxChargeRateKw());
            out.println("BATTERY_RESERVE_PERCENT=" + battery.getReservePercentage());
            out.println("BATTERY_EFFICIENCY=" + battery.getEfficiency());
            out.println("BATTERY_ACTIVE=" + battery.isActive());
            out.println("GRID_MAX_METER_LOAD_KW=" + grid.getMaxMeterLoadKw());
            out.println("GRID_PRICE_PER_KWH=" + grid.getPricePerKwh());
            out.println("CURRENT_HOUR=" + home.getCurrentHour());
            out.println("DAY_NUMBER=" + home.getDayNumber());
            out.println("TOTAL_SIMULATED_HOURS=" + home.getTotalSimulatedHours());
            out.println("WEATHER=" + home.getCurrentWeather());
            out.println("BLACKOUT_MODE=" + home.isBlackoutMode());
            out.println("CO2_FACTOR_KG_PER_KWH=" + home.getCo2FactorKgPerKwh());
            out.println("TOTAL_SOLAR_PRODUCED_KWH=" + home.getTotalSolarProducedKwh());
            out.println("TOTAL_SOLAR_TO_HOME_KWH=" + home.getTotalSolarToHomeKwh());
            out.println("TOTAL_SOLAR_TO_BATTERY_KWH=" + home.getTotalSolarToBatteryKwh());
            out.println("TOTAL_BATTERY_TO_HOME_KWH=" + home.getTotalBatteryToHomeKwh());
            out.println("TOTAL_GRID_TO_HOME_KWH=" + home.getTotalGridToHomeKwh());
            out.println("TOTAL_GRID_TO_BATTERY_KWH=" + home.getTotalGridToBatteryKwh());
            out.println("TOTAL_CURTAILED_SOLAR_KWH=" + home.getTotalCurtailedSolarKwh());

            ArrayList<Appliance> appliances = home.getAppliances();
            for (int i = 0; i < appliances.size(); i++) {
                Appliance appliance = appliances.get(i);
                String type = appliance.isCritical() ? "CRITICAL" : "NON_CRITICAL";
                String cleanName = appliance.getName().replace("|", " ").replace("\r", " ").replace("\n", " ");
                out.printf(
                        Locale.US,
                        "APPLIANCE|%s|%s|%s|%s|%b|%b%n",
                        type,
                        appliance.getId(),
                        cleanName,
                        Double.toString(appliance.getRatedPowerKw()),
                        appliance.isActive(),
                        appliance.isAutoDisconnected()
                );
            }
            if (out.checkError()) {
                throw new IOException("Failed to write save file: " + file.getPath());
            }
        }
    }

    public static void loadState(SmartHome home, File file) throws IOException {
        if (home == null || file == null || !file.isFile()) {
            throw new IOException("Save file does not exist.");
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();

        double solarCap = solar.getMaxCapacityKw();
        double solarEff = solar.getEfficiency();
        boolean solarActive = solar.isActive();
        double batCap = battery.getCapacityKwh();
        double batChargeKwh = battery.getCurrentChargeKwh();
        boolean hasBatCharge = false;
        double batMaxOut = battery.getMaxOutputKw();
        double batMaxChg = battery.getMaxChargeRateKw();
        double batReserve = battery.getReservePercentage();
        double batEff = battery.getEfficiency();
        boolean batActive = battery.isActive();
        double gridMaxLoad = grid.getMaxMeterLoadKw();
        double gridPrice = grid.getPricePerKwh();
        int currentHour = home.getCurrentHour();
        int dayNumber = home.getDayNumber();
        int totalSimulatedHours = home.getTotalSimulatedHours();
        String weather = home.getCurrentWeather();
        boolean blackoutMode = home.isBlackoutMode();
        double co2Factor = home.getCo2FactorKgPerKwh();
        double totalSolarProduced = home.getTotalSolarProducedKwh();
        double totalSolarToHome = home.getTotalSolarToHomeKwh();
        double totalSolarToBattery = home.getTotalSolarToBatteryKwh();
        double totalBatteryToHome = home.getTotalBatteryToHomeKwh();
        double totalGridToHome = home.getTotalGridToHomeKwh();
        double totalGridToBattery = home.getTotalGridToBatteryKwh();
        double totalCurtailedSolar = home.getTotalCurtailedSolarKwh();
        ArrayList<Appliance> loadedAppliances = new ArrayList<>();

        try (Scanner scanner = new Scanner(file, "UTF-8")) {
            if (!scanner.hasNextLine()) {
                throw new IOException("Save file is empty.");
            }
            String header = scanner.nextLine().trim();
            if (!SAVE_HEADER.equals(header)) {
                throw new IOException("Invalid save file header: " + header);
            }

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                if (line.startsWith("APPLIANCE|")) {
                    Appliance appliance = parseApplianceLine(line);
                    for (int i = 0; i < loadedAppliances.size(); i++) {
                        if (loadedAppliances.get(i).getId().equals(appliance.getId())) {
                            throw new IOException("Duplicate appliance ID in save file: " + appliance.getId());
                        }
                    }
                    loadedAppliances.add(appliance);
                } else {
                    int equalsIndex = line.indexOf('=');
                    if (equalsIndex <= 0) {
                        throw new IOException("Malformed entry in save file: " + line);
                    }
                    String key = line.substring(0, equalsIndex).trim();
                    String value = line.substring(equalsIndex + 1).trim();

                    if ("SOLAR_MAX_CAPACITY_KW".equals(key)) {
                        solarCap = parseDouble(value, key);
                    } else if ("SOLAR_EFFICIENCY".equals(key)) {
                        solarEff = parseDouble(value, key);
                    } else if ("SOLAR_ACTIVE".equals(key)) {
                        solarActive = parseBoolean(value, key);
                    } else if ("BATTERY_CAPACITY_KWH".equals(key)) {
                        batCap = parseDouble(value, key);
                    } else if ("BATTERY_CHARGE_KWH".equals(key)) {
                        batChargeKwh = parseDouble(value, key);
                        hasBatCharge = true;
                    } else if ("BATTERY_MAX_OUTPUT_KW".equals(key)) {
                        batMaxOut = parseDouble(value, key);
                    } else if ("BATTERY_MAX_CHARGE_RATE_KW".equals(key)) {
                        batMaxChg = parseDouble(value, key);
                    } else if ("BATTERY_RESERVE_PERCENT".equals(key)) {
                        batReserve = parseDouble(value, key);
                    } else if ("BATTERY_EFFICIENCY".equals(key)) {
                        batEff = parseDouble(value, key);
                    } else if ("BATTERY_ACTIVE".equals(key)) {
                        batActive = parseBoolean(value, key);
                    } else if ("GRID_MAX_METER_LOAD_KW".equals(key)) {
                        gridMaxLoad = parseDouble(value, key);
                    } else if ("GRID_PRICE_PER_KWH".equals(key)) {
                        gridPrice = parseDouble(value, key);
                    } else if ("CURRENT_HOUR".equals(key)) {
                        currentHour = parseInt(value, key);
                    } else if ("DAY_NUMBER".equals(key)) {
                        dayNumber = parseInt(value, key);
                    } else if ("TOTAL_SIMULATED_HOURS".equals(key)) {
                        totalSimulatedHours = parseInt(value, key);
                    } else if ("WEATHER".equals(key)) {
                        String normalized = value.toUpperCase(Locale.US);
                        if (!Weather.isValid(normalized)) {
                            throw new IOException("Invalid weather value: " + value);
                        }
                        weather = normalized;
                    } else if ("BLACKOUT_MODE".equals(key)) {
                        blackoutMode = parseBoolean(value, key);
                    } else if ("CO2_FACTOR_KG_PER_KWH".equals(key)) {
                        co2Factor = parseDouble(value, key);
                    } else if ("TOTAL_SOLAR_PRODUCED_KWH".equals(key)) {
                        totalSolarProduced = parseDouble(value, key);
                    } else if ("TOTAL_SOLAR_TO_HOME_KWH".equals(key)) {
                        totalSolarToHome = parseDouble(value, key);
                    } else if ("TOTAL_SOLAR_TO_BATTERY_KWH".equals(key)) {
                        totalSolarToBattery = parseDouble(value, key);
                    } else if ("TOTAL_BATTERY_TO_HOME_KWH".equals(key)) {
                        totalBatteryToHome = parseDouble(value, key);
                    } else if ("TOTAL_GRID_TO_HOME_KWH".equals(key)) {
                        totalGridToHome = parseDouble(value, key);
                    } else if ("TOTAL_GRID_TO_BATTERY_KWH".equals(key)) {
                        totalGridToBattery = parseDouble(value, key);
                    } else if ("TOTAL_CURTAILED_SOLAR_KWH".equals(key)) {
                        totalCurtailedSolar = parseDouble(value, key);
                    } else {
                        throw new IOException("Unknown key in save file: " + key);
                    }
                }
            }
        }

        if (!hasBatCharge && batChargeKwh > batCap) {
            batChargeKwh = batCap;
        }

        validateLoadedValues(
                solarCap, solarEff, batCap, batChargeKwh, batMaxOut, batMaxChg,
                batReserve, batEff, gridMaxLoad, gridPrice, currentHour, dayNumber,
                totalSimulatedHours, weather, co2Factor, totalSolarProduced,
                totalSolarToHome, totalSolarToBattery, totalBatteryToHome,
                totalGridToHome, totalGridToBattery, totalCurtailedSolar
        );

        try {
            home.updateSettings(
                    solarCap, solarEff, batCap, batReserve,
                    batMaxOut, batMaxChg, gridMaxLoad, gridPrice, co2Factor
            );
            if (solarActive) {
                solar.turnOn();
            } else {
                solar.turnOff();
            }
            battery.setEfficiency(batEff);
            battery.setCurrentChargeKwh(batChargeKwh);
            if (batActive) {
                battery.turnOn();
            } else {
                battery.turnOff();
            }
            home.restoreLoadedState(
                    currentHour, dayNumber, totalSimulatedHours, weather, blackoutMode, co2Factor,
                    totalSolarProduced, totalSolarToHome, totalSolarToBattery,
                    totalBatteryToHome, totalGridToHome, totalGridToBattery,
                    totalCurtailedSolar, loadedAppliances
            );
            if (!batActive) {
                battery.turnOff();
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid save file data: " + e.getMessage(), e);
        }
    }

    public static void exportSdgReport(SmartHome home, File file) throws IOException {
        if (home == null || file == null) {
            throw new IOException("Home and target file must not be null.");
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Could not create parent directory: " + parent.getPath());
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();
        double currentSolarKw = solar.previewPowerKw(home.getCurrentHour(), home.getCurrentWeather());
        double co2EmittedKg = home.getTotalGridImportedKwh() * home.getCo2FactorKgPerKwh();

        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            out.println("UN SDG 7 - AFFORDABLE AND CLEAN ENERGY REPORT");
            out.println("ECO_PULSE Smart Home Energy & Solar Manager");
            out.println();

            out.println("[Current Conditions]");
            out.printf(Locale.US, "Simulation Time: Day %d, %02d:00 (%d hours simulated)%n",
                    home.getDayNumber(), home.getCurrentHour(), home.getTotalSimulatedHours());
            out.printf(Locale.US, "Weather: %s%n", home.getCurrentWeather());
            out.printf(Locale.US, "Grid Status: %s%n", home.isBlackoutMode() ? "BLACKOUT" : "Online");
            out.println();

            out.println("[Solar Generation]");
            out.printf(Locale.US, "Max Capacity: %.2f kW%n", solar.getMaxCapacityKw());
            out.printf(Locale.US, "Panel Efficiency: %.1f%% (%.2f)%n", solar.getEfficiency() * 100.0, solar.getEfficiency());
            out.printf(Locale.US, "Current Solar Output: %.2f kW%n", currentSolarKw);
            out.printf(Locale.US, "Total Solar Produced: %.2f kWh (Curtailed: %.2f kWh)%n",
                    home.getTotalSolarProducedKwh(), home.getTotalCurtailedSolarKwh());
            out.println();

            out.println("[Battery Storage]");
            out.printf(Locale.US, "Capacity: %.2f kWh%n", battery.getCapacityKwh());
            out.printf(Locale.US, "State of Charge (SOC): %.1f%% (%.2f kWh)%n",
                    battery.getChargePercentage(), battery.getCurrentChargeKwh());
            out.printf(Locale.US, "Reserve Limit: %.1f%%%n", battery.getReservePercentage());
            out.printf(Locale.US, "Battery Status: %s%n", battery.getStatus());
            out.println();

            out.println("[Grid Import & Cost]");
            out.printf(Locale.US, "Max Meter Load: %.2f kW%n", grid.getMaxMeterLoadKw());
            out.printf(Locale.US, "Electricity Tariff: %.2f EGP/kWh%n", grid.getPricePerKwh());
            out.printf(Locale.US, "Total Grid Imported: %.2f kWh (Home: %.2f, Recharge: %.2f)%n",
                    home.getTotalGridImportedKwh(), home.getTotalGridToHomeKwh(), home.getTotalGridToBatteryKwh());
            out.printf(Locale.US, "Bill Without Solar: %.2f EGP%n", home.getBillBeforeSolarEgp());
            out.printf(Locale.US, "Total Grid Cost: %.2f EGP%n", home.getGridImportCostEgp());
            out.printf(Locale.US, "Total Cost Saved: %.2f EGP (30-Day Est: %.2f EGP/mo)%n",
                    home.getTotalCostSavedEgp(), home.getProjectedMonthlySavingsEgp());
            out.println();

            out.println("[Environmental Impact]");
            out.printf(Locale.US, "Clean Energy Share: %.1f%%%n", home.getCleanEnergyPercentage());
            out.printf(Locale.US, "Emission Factor: %.2f kg CO2/kWh%n", home.getCo2FactorKgPerKwh());
            out.printf(Locale.US, "Estimated CO2 Emitted: %.2f kg%n", co2EmittedKg);
            out.printf(Locale.US, "Estimated CO2 Saved by Solar: %.2f kg%n", home.getCo2PreventedKg());
            out.println();

            out.println("[Active Appliances]");
            ArrayList<Appliance> appliances = home.getAppliances();
            int activeCount = 0;
            double totalActiveLoad = 0.0;
            for (int i = 0; i < appliances.size(); i++) {
                Appliance appliance = appliances.get(i);
                if (appliance.isActive() && !appliance.isAutoDisconnected()) {
                    String type = appliance.isCritical() ? "CRITICAL" : "NON_CRITICAL";
                    double powerKw = appliance.consumePowerKw();
                    out.printf(Locale.US, "- %s [%s] : %.2f kW%n", appliance.getName(), type, powerKw);
                    activeCount++;
                    totalActiveLoad += powerKw;
                }
            }
            if (activeCount == 0) {
                out.println("None");
            }
            out.printf(Locale.US, "Active Appliance Count: %d%n", activeCount);
            out.printf(Locale.US, "Total Active Load: %.2f kW%n", totalActiveLoad);

            if (out.checkError()) {
                throw new IOException("Failed to write SDG 7 report: " + file.getPath());
            }
        }
    }

    private static Appliance parseApplianceLine(String line) throws IOException {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            throw new IOException("Malformed appliance line: " + line);
        }
        String type = parts[1].trim();
        String id = parts[2].trim();
        String name = parts[3].trim();
        double ratedPowerKw = parseDouble(parts[4].trim(), "appliance power");
        boolean active = parseBoolean(parts[5].trim(), "appliance active");
        boolean autoDisconnected = parseBoolean(parts[6].trim(), "appliance autoDisconnected");

        try {
            Appliance appliance;
            if ("CRITICAL".equals(type)) {
                appliance = new CriticalAppliance(id, name, ratedPowerKw);
            } else if ("NON_CRITICAL".equals(type)) {
                appliance = new NonCriticalAppliance(id, name, ratedPowerKw);
            } else {
                throw new IOException("Unknown appliance type: " + type);
            }
            if (active) {
                appliance.turnOn();
            } else {
                appliance.turnOff();
            }
            appliance.setAutoDisconnected(autoDisconnected);
            return appliance;
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid appliance values: " + e.getMessage(), e);
        }
    }

    private static void validateLoadedValues(
            double solarCap, double solarEff, double batCap, double batChargeKwh,
            double batMaxOut, double batMaxChg, double batReserve, double batEff,
            double gridMaxLoad, double gridPrice, int currentHour, int dayNumber,
            int totalSimulatedHours, String weather, double co2Factor,
            double totalSolarProduced, double totalSolarToHome, double totalSolarToBattery,
            double totalBatteryToHome, double totalGridToHome, double totalGridToBattery,
            double totalCurtailedSolar) throws IOException {
        if (solarCap <= 0.0 || solarCap > 10000.0 || solarEff <= 0.0 || solarEff > 1.0) {
            throw new IOException("Solar parameters out of range.");
        }
        if (batCap <= 0.0 || batCap > 10000.0 || batEff <= 0.0 || batEff > 1.0) {
            throw new IOException("Battery capacity or efficiency out of range.");
        }
        if (batChargeKwh < 0.0 || batChargeKwh > batCap) {
            throw new IOException("Battery charge out of range: " + batChargeKwh);
        }
        if (batMaxOut <= 0.0 || batMaxOut > 10000.0 || batMaxChg <= 0.0 || batMaxChg > 10000.0) {
            throw new IOException("Battery power rates out of range.");
        }
        if (batReserve < BatteryBank.MIN_RESERVE_PERCENT || batReserve > BatteryBank.MAX_RESERVE_PERCENT) {
            throw new IOException("Battery reserve percentage out of range: " + batReserve);
        }
        if (gridMaxLoad <= 0.0 || gridMaxLoad > 1000000.0 || gridPrice < 0.0 || gridPrice > 1000000.0) {
            throw new IOException("Grid parameters out of range.");
        }
        if (currentHour < 0 || currentHour > 23 || dayNumber < 1 || totalSimulatedHours < 0) {
            throw new IOException("Simulation clock values out of range.");
        }
        if (!Weather.isValid(weather)) {
            throw new IOException("Invalid weather: " + weather);
        }
        if (co2Factor < 0.0 || totalSolarProduced < 0.0 || totalSolarToHome < 0.0
                || totalSolarToBattery < 0.0 || totalBatteryToHome < 0.0
                || totalGridToHome < 0.0 || totalGridToBattery < 0.0 || totalCurtailedSolar < 0.0) {
            throw new IOException("Negative energy or CO2 total in save file.");
        }
    }

    private static double parseDouble(String text, String fieldName) throws IOException {
        try {
            double value = Double.parseDouble(text);
            if (!Double.isFinite(value)) {
                throw new IOException("Non-finite numeric value for " + fieldName + ": " + text);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IOException("Invalid numeric value for " + fieldName + ": " + text, e);
        }
    }

    private static int parseInt(String text, String fieldName) throws IOException {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid integer value for " + fieldName + ": " + text, e);
        }
    }

    private static boolean parseBoolean(String text, String fieldName) throws IOException {
        if ("true".equalsIgnoreCase(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text)) {
            return false;
        }
        throw new IOException("Invalid boolean value for " + fieldName + ": " + text);
    }
}
