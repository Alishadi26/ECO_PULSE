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
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

// Saves and loads home state text files and exports the SDG 7 report
public class HomeFileManager {
    public static final String SAVE_HEADER = "# SMART-HOME-SAVE-V1";
    private static final double CO2_KG_PER_KWH = 0.50;

    public static void saveState(SmartHome home, File file) throws IOException {
        if (home == null || file == null) {
            throw new IOException("Home and target file must not be null.");
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();

        try (PrintWriter out = new PrintWriter(file)) {
            out.println(SAVE_HEADER);
            // Locale.US keeps '.' as decimal separator on any OS
            out.printf(Locale.US, "SOLAR_RATED_KW=%.1f%n", solar.getRatedCapacityKw());
            out.printf(Locale.US, "SOLAR_EFFICIENCY=%.2f%n", solar.getEfficiency());
            out.printf(Locale.US, "BATTERY_CAPACITY_KWH=%.1f%n", battery.getCapacityKwh());
            out.printf(Locale.US, "BATTERY_SOC_PERCENT=%.1f%n", battery.getSocPercent());
            out.printf(Locale.US, "BATTERY_RESERVE_PERCENT=%.1f%n", battery.getReservePercent());
            out.printf(Locale.US, "GRID_MAX_LOAD_KW=%.1f%n", grid.getMaxLoadKw());
            out.printf(Locale.US, "GRID_RATE_EGP=%.2f%n", grid.getRateEgpPerKwh());
            out.printf(Locale.US, "WEATHER=%s%n", home.getWeather().name());
            out.printf(Locale.US, "CURRENT_HOUR=%d%n", home.getCurrentHour());
            out.printf(Locale.US, "TOTAL_SOLAR_KWH=%.2f%n", home.getTotalSolarKwh());
            out.printf(Locale.US, "TOTAL_GRID_IMPORT_KWH=%.2f%n", home.getTotalGridImportKwh());
            out.printf(Locale.US, "TOTAL_COST_EGP=%.2f%n", home.getTotalCostEgp());
            out.printf(Locale.US, "TOTAL_CO2_EMITTED_KG=%.2f%n", home.getTotalCo2EmittedKg());
            out.printf(Locale.US, "TOTAL_CO2_SAVED_KG=%.2f%n", home.getTotalCo2SavedKg());

            List<Appliance> appliances = home.getAppliances();
            for (int i = 0; i < appliances.size(); i++) {
                Appliance appliance = appliances.get(i);
                // Tag subclass so loadState recreates the right appliance type
                String type = "NON_CRITICAL";
                if (appliance instanceof CriticalAppliance) {
                    type = "CRITICAL";
                }
                out.printf(
                        Locale.US,
                        "APPLIANCE|%s|%s|%s|%.2f|%b%n",
                        type,
                        appliance.getId(),
                        appliance.getName(),
                        appliance.getRatedPowerKw(),
                        appliance.isActive()
                );
            }
        }
    }

    public static void loadState(SmartHome home, File file) throws IOException {
        if (home == null || file == null || !file.exists()) {
            throw new IOException("Save file does not exist.");
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();

        try (Scanner scanner = new Scanner(file)) {
            if (!scanner.hasNextLine()) {
                throw new IOException("Save file is empty.");
            }

            // Check header before clearing current appliances so bad files do not wipe data
            String header = scanner.nextLine().trim();
            if (!SAVE_HEADER.equals(header)) {
                throw new IOException("Invalid save file header: " + header);
            }

            home.clearAppliances();

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                if (line.startsWith("APPLIANCE|")) {
                    // Escape '|' because String.split treats '|' as regex OR
                    String[] parts = line.split("\\|");
                    if (parts.length != 6) {
                        throw new IOException("Malformed appliance line: " + line);
                    }
                    String type = parts[1].trim();
                    String id = parts[2].trim();
                    String name = parts[3].trim();
                    double ratedPowerKw = parseDouble(parts[4].trim(), "appliance power");
                    boolean active = Boolean.parseBoolean(parts[5].trim());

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
                    home.addAppliance(appliance);
                } else {
                    int equalsIndex = line.indexOf('=');
                    if (equalsIndex <= 0) {
                        continue;
                    }
                    String key = line.substring(0, equalsIndex).trim();
                    String value = line.substring(equalsIndex + 1).trim();

                    if ("SOLAR_RATED_KW".equals(key)) {
                        solar.setRatedCapacityKw(parseDouble(value, key));
                    } else if ("SOLAR_EFFICIENCY".equals(key)) {
                        solar.setEfficiency(parseDouble(value, key));
                    } else if ("BATTERY_CAPACITY_KWH".equals(key)) {
                        battery.setCapacityKwh(parseDouble(value, key));
                    } else if ("BATTERY_SOC_PERCENT".equals(key)) {
                        battery.setSocPercent(parseDouble(value, key));
                    } else if ("BATTERY_RESERVE_PERCENT".equals(key)) {
                        battery.setReservePercent(parseDouble(value, key));
                    } else if ("GRID_MAX_LOAD_KW".equals(key)) {
                        grid.setMaxLoadKw(parseDouble(value, key));
                    } else if ("GRID_RATE_EGP".equals(key)) {
                        grid.setRateEgpPerKwh(parseDouble(value, key));
                    } else if ("WEATHER".equals(key)) {
                        try {
                            home.setWeather(Weather.valueOf(value.toUpperCase(Locale.US)));
                        } catch (IllegalArgumentException e) {
                            throw new IOException("Invalid weather value: " + value);
                        }
                    } else if ("CURRENT_HOUR".equals(key)) {
                        home.setCurrentHour(parseInt(value, key));
                    } else if ("TOTAL_SOLAR_KWH".equals(key)) {
                        home.setTotalSolarKwh(parseDouble(value, key));
                    } else if ("TOTAL_GRID_IMPORT_KWH".equals(key)) {
                        home.setTotalGridImportKwh(parseDouble(value, key));
                    } else if ("TOTAL_COST_EGP".equals(key)) {
                        home.setTotalCostEgp(parseDouble(value, key));
                    } else if ("TOTAL_CO2_EMITTED_KG".equals(key)) {
                        home.setTotalCo2EmittedKg(parseDouble(value, key));
                    } else if ("TOTAL_CO2_SAVED_KG".equals(key)) {
                        home.setTotalCo2SavedKg(parseDouble(value, key));
                    }
                }
            }
        }
    }

    public static void exportSdgReport(SmartHome home, File file) throws IOException {
        if (home == null || file == null) {
            throw new IOException("Home and target file must not be null.");
        }

        SolarPanel solar = home.getSolarPanel();
        BatteryBank battery = home.getBatteryBank();
        GridConnection grid = home.getGridConnection();

        try (PrintWriter out = new PrintWriter(file)) {
            out.println("UN SDG 7 - AFFORDABLE AND CLEAN ENERGY REPORT");
            out.println("Smart Home Energy & Solar Manager");
            out.println();

            out.println("[Current Conditions]");
            out.printf(Locale.US, "Hour: %d:00%n", home.getCurrentHour());
            out.printf(Locale.US, "Weather: %s%n", home.getWeather().name());
            out.println();

            out.println("[Solar Generation]");
            out.printf(Locale.US, "Rated Capacity: %.2f kW%n", solar.getRatedCapacityKw());
            out.printf(Locale.US, "Panel Efficiency: %.1f%% (%.2f)%n", solar.getEfficiency() * 100.0, solar.getEfficiency());
            out.printf(Locale.US, "Current Solar Output: %.2f kW%n", home.getCurrentSolarOutputKw());
            out.printf(Locale.US, "Total Solar Generated: %.2f kWh%n", home.getTotalSolarKwh());
            out.println();

            out.println("[Battery Storage]");
            out.printf(Locale.US, "Capacity: %.2f kWh%n", battery.getCapacityKwh());
            out.printf(Locale.US, "State of Charge (SOC): %.1f%%%n", battery.getSocPercent());
            out.printf(Locale.US, "Reserve Limit: %.1f%%%n", battery.getReservePercent());
            out.println();

            out.println("[Grid Import & Cost]");
            out.printf(Locale.US, "Max Grid Load: %.2f kW%n", grid.getMaxLoadKw());
            out.printf(Locale.US, "Electricity Tariff: %.2f EGP/kWh%n", grid.getRateEgpPerKwh());
            out.printf(Locale.US, "Total Grid Import: %.2f kWh%n", home.getTotalGridImportKwh());
            out.printf(Locale.US, "Total Grid Cost: %.2f EGP%n", home.getTotalCostEgp());
            out.println();

            out.println("[Environmental Impact]");
            out.printf(Locale.US, "Emission Factor: %.2f kg CO2/kWh%n", CO2_KG_PER_KWH);
            out.printf(Locale.US, "Estimated CO2 Emitted: %.2f kg%n", home.getTotalCo2EmittedKg());
            out.printf(Locale.US, "Estimated CO2 Saved by Solar: %.2f kg%n", home.getTotalCo2SavedKg());
            out.println();

            out.println("[Active Appliances]");
            List<Appliance> appliances = home.getAppliances();
            int activeCount = 0;
            double totalActiveLoad = 0.0;
            for (int i = 0; i < appliances.size(); i++) {
                Appliance appliance = appliances.get(i);
                if (appliance.isActive()) {
                    String type = "NON_CRITICAL";
                    if (appliance instanceof CriticalAppliance) {
                        type = "CRITICAL";
                    }
                    out.printf(Locale.US, "- %s [%s] : %.2f kW%n", appliance.getName(), type, appliance.getRatedPowerKw());
                    activeCount++;
                    totalActiveLoad += appliance.getRatedPowerKw();
                }
            }
            if (activeCount == 0) {
                out.println("None");
            }
            out.printf(Locale.US, "Active Appliance Count: %d%n", activeCount);
            out.printf(Locale.US, "Total Active Load: %.2f kW%n", totalActiveLoad);
        }
    }

    // Wrap NumberFormatException as IOException for clean file-format error handling
    private static double parseDouble(String text, String fieldName) throws IOException {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid numeric value for " + fieldName + ": " + text);
        }
    }

    private static int parseInt(String text, String fieldName) throws IOException {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid integer value for " + fieldName + ": " + text);
        }
    }
}
