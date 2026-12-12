package com.smarthome;

import com.smarthome.exceptions.BatteryDepletedException;
import com.smarthome.exceptions.OverloadException;
import com.smarthome.model.Appliance;
import com.smarthome.model.CriticalAppliance;
import com.smarthome.model.HourlySnapshot;
import com.smarthome.model.NonCriticalAppliance;
import com.smarthome.model.SmartHome;
import com.smarthome.model.Weather;

import java.util.ArrayList;
import java.util.Scanner;

public final class MainApp {

    private MainApp() {
    }

    public static void main(String[] args) {
        launchApp(args);
    }

    public static void launchApp(String[] args) {
        SmartHome home = SmartHome.createDefaultHome();
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("=== ECO_PULSE Smart Home Energy Manager ===");

        while (running) {
            printMenu(home);
            System.out.print("Choose an option: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        printStatus(home);
                        break;
                    case "2":
                        HourlySnapshot snap = home.simulateHour();
                        printSnapshot(snap);
                        break;
                    case "3":
                        for (int i = 0; i < 24; i++) {
                            printSnapshot(home.simulateHour());
                        }
                        break;
                    case "4":
                        printAppliances(home);
                        break;
                    case "5":
                        handleToggleAppliance(home, scanner);
                        break;
                    case "6":
                        handleAddAppliance(home, scanner);
                        break;
                    case "7":
                        handleRemoveAppliance(home, scanner);
                        break;
                    case "8":
                        Appliance shed = home.applyEcoMode();
                        if (shed != null) {
                            System.out.println("Eco Mode turned off: " + shed.getName() + " (" + shed.getRatedPowerKw() + " kW)");
                        } else {
                            System.out.println("No active non-critical appliances to turn off.");
                        }
                        break;
                    case "9":
                        home.triggerBlackout(!home.isBlackoutMode());
                        System.out.println("Blackout mode is now: " + (home.isBlackoutMode() ? "ON" : "OFF") + " | Status: " + home.getStatus());
                        break;
                    case "10":
                        handleChangeWeather(home, scanner);
                        break;
                    case "11":
                        printKpis(home);
                        break;
                    case "12":
                        home.reset();
                        System.out.println("Simulation reset to Day 1 00:00.");
                        break;
                    case "0":
                        running = false;
                        System.out.println("Goodbye.");
                        break;
                    default:
                        System.out.println("Invalid option.");
                }
            } catch (OverloadException | BatteryDepletedException | IllegalArgumentException e) {
                System.out.println("Notice: " + e.getMessage());
            }
        }
    }

    private static void printMenu(SmartHome home) {
        System.out.printf("%n[Day %d %02d:00 | Weather: %s | Load: %.2f kW | Battery: %.1f%% | Status: %s]%n",
                home.getDayNumber(),
                home.getCurrentHour(),
                home.getCurrentWeather(),
                home.getTotalLoadKw(),
                home.getBatteryBank().getChargePercentage(),
                home.getStatus());
        System.out.println("1. View Current Status & Flow Preview");
        System.out.println("2. Simulate 1 Hour");
        System.out.println("3. Simulate 24 Hours");
        System.out.println("4. List Appliances");
        System.out.println("5. Toggle Appliance ON/OFF");
        System.out.println("6. Add Appliance");
        System.out.println("7. Remove Appliance");
        System.out.println("8. Apply Eco Mode");
        System.out.println("9. Toggle Blackout Mode");
        System.out.println("10. Change Weather");
        System.out.println("11. View Energy & Cost KPIs");
        System.out.println("12. Reset Simulation");
        System.out.println("0. Exit");
    }

    private static void printStatus(SmartHome home) {
        HourlySnapshot preview = home.previewCurrentFlowSnapshot();
        printSnapshot(preview);
    }

    private static void printSnapshot(HourlySnapshot s) {
        System.out.printf("Day %d %02d:00 | Load: %.2f kW | Solar: %.2f kW | Solar->Home: %.2f | Solar->Bat: %.2f | Bat->Home: %.2f | Grid->Home: %.2f | Grid->Bat: %.2f | Bat: %.1f%% | %s%n",
                s.getDayNumber(),
                s.getHour(),
                s.getHomeLoadKw(),
                s.getSolarProducedKw(),
                s.getSolarToHomeKwh(),
                s.getSolarToBatteryKwh(),
                s.getBatteryToHomeKwh(),
                s.getGridToHomeKwh(),
                s.getGridToBatteryKwh(),
                s.getBatterySocPercent(),
                s.getStatus());
    }

    private static void printAppliances(SmartHome home) {
        ArrayList<Appliance> list = home.getAppliances();
        if (list.isEmpty()) {
            System.out.println("No appliances registered.");
            return;
        }
        for (Appliance a : list) {
            System.out.printf("- %s | %s | %.2f kW | %s | %s%n",
                    a.getId(),
                    a.getName(),
                    a.getRatedPowerKw(),
                    a.isCritical() ? "CRITICAL" : "NON-CRITICAL",
                    a.isAutoDisconnected() ? "AUTO-DISCONNECTED" : (a.isActive() ? "ON" : "OFF"));
        }
    }

    private static void handleToggleAppliance(SmartHome home, Scanner scanner) throws OverloadException {
        printAppliances(home);
        System.out.print("Enter appliance ID: ");
        String id = scanner.nextLine().trim();
        System.out.print("Turn ON or OFF (on/off): ");
        String state = scanner.nextLine().trim().toLowerCase();
        if ("on".equals(state)) {
            home.toggleAppliance(id, true);
        } else if ("off".equals(state)) {
            home.toggleAppliance(id, false);
        } else {
            System.out.println("Please enter 'on' or 'off'.");
        }
    }

    private static void handleAddAppliance(SmartHome home, Scanner scanner) {
        System.out.print("Enter ID: ");
        String id = scanner.nextLine().trim();
        System.out.print("Enter name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Enter rated power (kW): ");
        double powerKw = Double.parseDouble(scanner.nextLine().trim());
        System.out.print("Critical appliance? (y/n): ");
        boolean critical = scanner.nextLine().trim().equalsIgnoreCase("y");
        Appliance app = critical
                ? new CriticalAppliance(id, name, powerKw)
                : new NonCriticalAppliance(id, name, powerKw);
        home.addAppliance(app);
        System.out.println("Added " + app.getName() + " (currently OFF).");
    }

    private static void handleRemoveAppliance(SmartHome home, Scanner scanner) {
        printAppliances(home);
        System.out.print("Enter appliance ID to remove: ");
        String id = scanner.nextLine().trim();
        boolean removed = home.removeAppliance(id);
        System.out.println(removed ? "Removed " + id : "Appliance not found: " + id);
    }

    private static void handleChangeWeather(SmartHome home, Scanner scanner) {
        System.out.print("Enter weather (SUNNY, CLOUDY, RAINY): ");
        String weather = scanner.nextLine().trim().toUpperCase();
        home.setCurrentWeather(weather);
        System.out.println("Weather set to " + home.getCurrentWeather());
    }

    private static void printKpis(SmartHome home) {
        System.out.printf("Simulated Hours: %d%n", home.getTotalSimulatedHours());
        System.out.printf("Solar Produced: %.2f kWh (Curtailed: %.2f kWh)%n",
                home.getTotalSolarProducedKwh(), home.getTotalCurtailedSolarKwh());
        System.out.printf("Clean Energy Share: %.1f%%%n", home.getCleanEnergyPercentage());
        System.out.printf("Grid Imported: %.2f kWh (Cost: %.2f EGP)%n",
                home.getTotalGridImportedKwh(), home.getGridImportCostEgp());
        System.out.printf("Total Cost Saved: %.2f EGP (Projected Monthly: %.2f EGP)%n",
                home.getTotalCostSavedEgp(), home.getProjectedMonthlySavingsEgp());
        System.out.printf("CO2 Prevented: %.2f kg%n", home.getCo2PreventedKg());
    }
}
