package com.smarthome.model;

import com.smarthome.exceptions.BatteryDepletedException;
import com.smarthome.exceptions.OverloadException;

import java.util.ArrayList;
import java.util.Collections;

public class SmartHome {
    public static final String STATUS_NORMAL = "Normal";
    public static final String STATUS_BATTERY_FULL_STANDBY = "Battery Full Standby";
    public static final String STATUS_BATTERY_RESERVE_PROTECTED = "Battery Reserve Protected";
    public static final String STATUS_EMERGENCY_GRID_RECHARGE = "Emergency Grid Recharge";
    public static final String STATUS_BLACKOUT_ACTIVE = "Blackout Active";
    public static final String STATUS_LOAD_SHEDDING = "Load Shedding";
    public static final String STATUS_TOTAL_SHUTDOWN = "Total Shutdown";

    private static final double EPSILON = 1e-9;
    private static final double MAX_POWER_LIMIT_KW = 1000000.0;

    private SolarPanel solarPanel;
    private BatteryBank batteryBank;
    private GridConnection gridConnection;
    private ArrayList<Appliance> appliances;
    private ArrayList<HourlySnapshot> hourlyHistory;
    private ArrayList<LogEntry> eventLog;

    private int currentHour;
    private int dayNumber;
    private int totalSimulatedHours;
    private String currentWeather;
    private boolean blackoutMode;
    private String status;
    private double co2FactorKgPerKwh;

    private double totalSolarProducedKwh;
    private double totalSolarToHomeKwh;
    private double totalSolarToBatteryKwh;
    private double totalBatteryToHomeKwh;
    private double totalGridToHomeKwh;
    private double totalGridToBatteryKwh;
    private double totalCurtailedSolarKwh;

    public static class LogEntry {
        private final int dayNumber;
        private final int hour;
        private final String severity;
        private final String title;
        private final String message;

        public LogEntry(int dayNumber, int hour, String severity, String title, String message) {
            this.dayNumber = dayNumber;
            this.hour = hour;
            this.severity = severity;
            this.title = title;
            this.message = message;
        }

        public int getDayNumber() {
            return dayNumber;
        }

        public int getHour() {
            return hour;
        }

        public String getSeverity() {
            return severity;
        }

        public String getTitle() {
            return title;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return String.format("[Day %d %02d:00] [%s] %s: %s", dayNumber, hour, severity, title, message);
        }
    }

    private static class FlowResult {
        double solarToHomeKwh;
        double solarToBatteryKwh;
        double batteryToHomeKwh;
        double gridToHomeKwh;
        double gridToBatteryKwh;
        double curtailedSolarKwh;
        double batterySocPercent;
        String status;
        String statusMessage;
    }

    public SmartHome() {
        this(new SolarPanel(), new BatteryBank(), new GridConnection());
    }

    public SmartHome(SolarPanel solarPanel, BatteryBank batteryBank, GridConnection gridConnection) {
        if (solarPanel == null || batteryBank == null || gridConnection == null) {
            throw new IllegalArgumentException("SolarPanel, BatteryBank, and GridConnection cannot be null.");
        }
        this.solarPanel = solarPanel;
        this.batteryBank = batteryBank;
        this.gridConnection = gridConnection;
        this.appliances = new ArrayList<>();
        this.hourlyHistory = new ArrayList<>();
        this.eventLog = new ArrayList<>();

        this.currentHour = 0;
        this.dayNumber = 1;
        this.totalSimulatedHours = 0;
        this.currentWeather = Weather.SUNNY;
        this.blackoutMode = false;
        this.status = STATUS_NORMAL;
        this.co2FactorKgPerKwh = 0.50;

        this.totalSolarProducedKwh = 0.0;
        this.totalSolarToHomeKwh = 0.0;
        this.totalSolarToBatteryKwh = 0.0;
        this.totalBatteryToHomeKwh = 0.0;
        this.totalGridToHomeKwh = 0.0;
        this.totalGridToBatteryKwh = 0.0;
        this.totalCurtailedSolarKwh = 0.0;
    }

    public static SmartHome createDefaultHome() {
        SmartHome home = new SmartHome();
        home.populateDefaultAppliances();
        return home;
    }

    private void populateDefaultAppliances() {
        addOn(new CriticalAppliance("CRIT-1", "Refrigerator", 0.25));
        addOn(new CriticalAppliance("CRIT-2", "Wi-Fi Router & Security", 0.10));
        addOn(new CriticalAppliance("CRIT-3", "Essential Lighting", 0.20));
        addOn(new NonCriticalAppliance("NONCRIT-1", "Air Conditioner", 1.80));
        addOn(new NonCriticalAppliance("NONCRIT-2", "Washing Machine", 1.20));
        addOn(new NonCriticalAppliance("NONCRIT-3", "Water Heater", 2.00));
    }

    private void addOn(Appliance a) {
        a.turnOn();
        a.setAutoDisconnected(false);
        appliances.add(a);
    }

    public void addAppliance(Appliance a) {
        if (a == null) {
            throw new IllegalArgumentException("Appliance cannot be null.");
        }
        if (findApplianceIndex(a.getId()) != -1) {
            throw new IllegalArgumentException("An appliance with ID '" + a.getId() + "' already exists.");
        }
        appliances.add(a);
        logEvent("INFO", "Appliance Added", "Added " + a.getName() + " (" + a.getRatedPowerKw() + " kW).");
    }

    public boolean removeAppliance(String id) {
        int index = findApplianceIndex(id);
        if (index == -1) {
            return false;
        }
        Appliance removed = appliances.remove(index);
        logEvent("INFO", "Appliance Removed", "Removed " + removed.getName() + " (" + removed.getId() + ").");
        return true;
    }

    public Appliance findApplianceById(String id) {
        int index = findApplianceIndex(id);
        return index == -1 ? null : appliances.get(index);
    }

    public void toggleAppliance(String id, boolean on) throws OverloadException {
        Appliance app = findApplianceById(id);
        if (app == null) {
            throw new IllegalArgumentException("Appliance not found: " + id);
        }
        if (on) {
            double currentContribution = app.consumePowerKw();
            double candidateLoadKw = getTotalLoadKw() - currentContribution + app.getRatedPowerKw();
            validateInstantCapacity(candidateLoadKw, app.getName());
            app.setAutoDisconnected(false);
            app.turnOn();
            logEvent("INFO", "Appliance Turned On", app.getName() + " is now ON.");
        } else {
            app.turnOff();
            app.setAutoDisconnected(false);
            logEvent("INFO", "Appliance Turned Off", app.getName() + " is now OFF.");
        }
    }

    public Appliance updateAppliance(String id, String newName, double newPowerKw, boolean critical)
            throws OverloadException {
        int index = findApplianceIndex(id);
        if (index == -1) {
            throw new IllegalArgumentException("Appliance not found: " + id);
        }
        if (newName == null || newName.trim().isEmpty()) {
            throw new IllegalArgumentException("name cannot be null or empty");
        }
        if (!Double.isFinite(newPowerKw) || newPowerKw <= 0.0 || newPowerKw > 1000.0) {
            throw new IllegalArgumentException("ratedPowerKw must be > 0 and <= 1000.0 kW, got " + newPowerKw);
        }
        Appliance existing = appliances.get(index);
        boolean wasActive = existing.isActive();
        boolean wasAutoDisconnected = existing.isAutoDisconnected();

        if (wasActive && !wasAutoDisconnected) {
            double candidateLoadKw = getTotalLoadKw() - existing.getRatedPowerKw() + newPowerKw;
            validateInstantCapacity(candidateLoadKw, newName);
        }

        Appliance updated;
        if (existing.isCritical() != critical) {
            updated = critical
                    ? new CriticalAppliance(existing.getId(), newName, newPowerKw)
                    : new NonCriticalAppliance(existing.getId(), newName, newPowerKw);
            updated.setDateAdded(existing.getDateAdded());
            if (wasActive) {
                updated.turnOn();
            } else {
                updated.turnOff();
            }
            updated.setAutoDisconnected(wasAutoDisconnected);
            appliances.set(index, updated);
        } else {
            String oldName = existing.getName();
            existing.setName(newName);
            try {
                existing.setRatedPowerKw(newPowerKw);
            } catch (IllegalArgumentException e) {
                existing.setName(oldName);
                throw e;
            }
            updated = existing;
        }

        logEvent("INFO", "Appliance Updated", "Updated " + updated.getName() + " (" + updated.getRatedPowerKw() + " kW).");
        return updated;
    }

    public Appliance cloneAppliance(String id) {
        Appliance original = findApplianceById(id);
        if (original == null) {
            throw new IllegalArgumentException("Appliance not found: " + id);
        }
        Appliance copy = (Appliance) original.clone();
        int suffix = 1;
        String newId = original.getId() + "-COPY" + suffix;
        while (findApplianceIndex(newId) != -1) {
            suffix++;
            newId = original.getId() + "-COPY" + suffix;
        }
        copy.setId(newId);
        copy.setName(original.getName() + " (Copy)");
        copy.turnOff();
        copy.setAutoDisconnected(false);
        appliances.add(copy);
        logEvent("INFO", "Appliance Cloned", "Cloned " + original.getName() + " as " + copy.getId() + ".");
        return copy;
    }

    public Appliance applyEcoMode() {
        Appliance heaviestNonCritical = null;
        for (Appliance a : appliances) {
            if (!a.isCritical() && a.isActive() && !a.isAutoDisconnected()) {
                if (heaviestNonCritical == null || a.compareTo(heaviestNonCritical) > 0) {
                    heaviestNonCritical = a;
                }
            }
        }
        if (heaviestNonCritical != null) {
            heaviestNonCritical.turnOff();
            heaviestNonCritical.setAutoDisconnected(false);
            logEvent("INFO", "Eco Mode Applied",
                    "Turned off " + heaviestNonCritical.getName() + " (" + heaviestNonCritical.getRatedPowerKw() + " kW).");
        }
        return heaviestNonCritical;
    }

    public void triggerBlackout(boolean active) {
        this.blackoutMode = active;
        this.gridConnection.setAvailable(!active);

        if (active) {
            double solarKw = solarPanel.previewPowerKw(currentHour, currentWeather);
            double offGridLimitKw = solarKw + batteryBank.getDeliverableKwh(true);
            ArrayList<String> shedNames = shedExcessLoads(offGridLimitKw);
            boolean hasDisconnected = !shedNames.isEmpty();
            if (!hasDisconnected) {
                for (Appliance a : appliances) {
                    if (a.isActive() && a.isAutoDisconnected()) {
                        hasDisconnected = true;
                        break;
                    }
                }
            }

            if (hasDisconnected
                    && getTotalLoadKw() <= EPSILON
                    && solarKw <= EPSILON) {
                this.status = STATUS_TOTAL_SHUTDOWN;
                logEvent("ERROR", "Total Shutdown", "Grid offline and no solar/battery power available.");
            } else if (!shedNames.isEmpty()) {
                this.status = STATUS_LOAD_SHEDDING;
                logEvent("WARNING", "Blackout Load Shedding", "Auto-disconnected: " + joinNames(shedNames));
            } else {
                this.status = STATUS_BLACKOUT_ACTIVE;
                logEvent("WARNING", "Blackout Started", "Running off-grid on solar and emergency battery.");
            }
        } else {
            for (Appliance a : appliances) {
                if (a.isAutoDisconnected()) {
                    a.setAutoDisconnected(false);
                }
            }
            this.status = STATUS_NORMAL;
            logEvent("INFO", "Blackout Ended", "Utility grid restored; auto-disconnected appliances reconnected.");
        }
    }

    public HourlySnapshot previewCurrentFlowSnapshot() {
        double homeLoadKw = getTotalLoadKw();
        double solarKw = solarPanel.previewPowerKw(currentHour, currentWeather);
        boolean gridOnline = !blackoutMode && gridConnection.isAvailable();
        FlowResult flow = calculateFlow(homeLoadKw, solarKw, gridOnline);
        return buildSnapshot(currentHour, dayNumber, flow.status, homeLoadKw, solarKw, flow, new ArrayList<>());
    }

    public HourlySnapshot simulateHour() throws OverloadException, BatteryDepletedException {
        int simHour = currentHour;
        int simDay = dayNumber;
        boolean gridOnline = !blackoutMode && gridConnection.isAvailable();
        double solarKw = solarPanel.generatePowerKw(simHour, currentWeather);

        ArrayList<String> shedNames = new ArrayList<>();
        if (!gridOnline) {
            double offGridLimitKw = solarKw + batteryBank.getDeliverableKwh(true);
            if (getTotalLoadKw() > offGridLimitKw + EPSILON) {
                shedNames = shedExcessLoads(offGridLimitKw);
            }
        }

        double homeLoadKw = getTotalLoadKw();
        double solarToHome = Math.min(solarKw, homeLoadKw);
        double remainingSolar = Math.max(0.0, solarKw - solarToHome);
        double remainingLoad = Math.max(0.0, homeLoadKw - solarToHome);

        if (gridOnline && remainingLoad > EPSILON) {
            double expectedBattery = Math.min(remainingLoad, batteryBank.getDeliverableKwh(false));
            double expectedGridToHome = Math.max(0.0, remainingLoad - expectedBattery);
            if (expectedGridToHome > gridConnection.getMaxMeterLoadKw() + EPSILON) {
                gridConnection.drawPower(expectedGridToHome);
            }
        }

        double solarToBattery = 0.0;
        double curtailedSolar = 0.0;
        double batteryToHome = 0.0;
        double gridToHome = 0.0;
        double gridToBattery = 0.0;

        if (remainingSolar > EPSILON) {
            solarToBattery = batteryBank.charge(remainingSolar);
            curtailedSolar = Math.max(0.0, remainingSolar - solarToBattery);
        }

        if (remainingLoad > EPSILON) {
            boolean emergency = !gridOnline;
            batteryToHome = batteryBank.discharge(remainingLoad, emergency);
            remainingLoad = Math.max(0.0, remainingLoad - batteryToHome);
        }

        if (gridOnline) {
            if (remainingLoad > EPSILON) {
                gridToHome = remainingLoad;
                remainingLoad = 0.0;
            }
            if (batteryBank.isActive() && solarToBattery <= EPSILON && batteryToHome <= EPSILON) {
                double neededToReserve = batteryBank.getNeededToReserveKwh();
                if (neededToReserve > EPSILON) {
                    double meterHeadroom = Math.max(0.0, gridConnection.getMaxMeterLoadKw() - gridToHome);
                    double inputNeeded = neededToReserve / batteryBank.getEfficiency();
                    double requestedGridCharge = Math.min(meterHeadroom,
                            Math.min(batteryBank.getMaxChargeRateKw(), inputNeeded));
                    if (requestedGridCharge > EPSILON) {
                        gridToBattery = batteryBank.charge(requestedGridCharge);
                    }
                }
            }
            if (gridToHome + gridToBattery > EPSILON) {
                gridConnection.drawPower(gridToHome + gridToBattery);
            } else {
                gridConnection.resetCurrentImport();
            }
        } else {
            gridConnection.resetCurrentImport();
        }

        if (solarToBattery <= EPSILON && batteryToHome <= EPSILON && gridToBattery <= EPSILON) {
            batteryBank.markIdle(blackoutMode);
        }

        FlowResult flow = new FlowResult();
        flow.solarToHomeKwh = solarToHome;
        flow.solarToBatteryKwh = solarToBattery;
        flow.batteryToHomeKwh = batteryToHome;
        flow.gridToHomeKwh = gridToHome;
        flow.gridToBatteryKwh = gridToBattery;
        flow.curtailedSolarKwh = curtailedSolar;
        flow.batterySocPercent = batteryBank.getChargePercentage();

        boolean hasDisconnected = !shedNames.isEmpty();
        if (!hasDisconnected) {
            for (Appliance a : appliances) {
                if (a.isActive() && a.isAutoDisconnected()) {
                    hasDisconnected = true;
                    break;
                }
            }
        }

        boolean allShedAtNight = !gridOnline
                && hasDisconnected
                && homeLoadKw <= EPSILON
                && solarKw <= EPSILON;
        boolean totalShutdown = allShedAtNight
                || (!gridOnline
                && batteryBank.getCurrentChargeKwh() <= EPSILON
                && remainingLoad > EPSILON);

        if (totalShutdown) {
            flow.status = STATUS_TOTAL_SHUTDOWN;
            flow.statusMessage = "Battery depleted during blackout; system shut down.";
        } else if (!gridOnline) {
            if (!shedNames.isEmpty()) {
                flow.status = STATUS_LOAD_SHEDDING;
                flow.statusMessage = "Blackout load shedding disconnected: " + joinNames(shedNames);
            } else {
                flow.status = STATUS_BLACKOUT_ACTIVE;
                flow.statusMessage = "Blackout active; running off-grid.";
            }
        } else if (gridToBattery > EPSILON) {
            flow.status = STATUS_EMERGENCY_GRID_RECHARGE;
            flow.statusMessage = "Recharging battery to reserve floor from utility grid.";
        } else if (curtailedSolar > EPSILON || BatteryBank.STATUS_FULL_STANDBY.equals(batteryBank.getStatus())) {
            flow.status = STATUS_BATTERY_FULL_STANDBY;
            flow.statusMessage = "Battery full; surplus solar curtailed.";
        } else if (BatteryBank.STATUS_RESERVE_LIMIT.equals(batteryBank.getStatus())
                || (gridToHome > EPSILON && batteryBank.getCurrentChargeKwh() <= batteryBank.getReserveFloorKwh() + EPSILON)) {
            flow.status = STATUS_BATTERY_RESERVE_PROTECTED;
            flow.statusMessage = "Battery at reserve limit; importing deficit from grid.";
        } else {
            flow.status = STATUS_NORMAL;
            flow.statusMessage = "Operating normally.";
        }

        this.status = flow.status;
        this.totalSolarProducedKwh += solarKw;
        this.totalSolarToHomeKwh += solarToHome;
        this.totalSolarToBatteryKwh += solarToBattery;
        this.totalBatteryToHomeKwh += batteryToHome;
        this.totalGridToHomeKwh += gridToHome;
        this.totalGridToBatteryKwh += gridToBattery;
        this.totalCurtailedSolarKwh += curtailedSolar;

        HourlySnapshot snapshot = buildSnapshot(simHour, simDay, flow.status, homeLoadKw, solarKw, flow, shedNames);
        hourlyHistory.add(snapshot);

        if (!shedNames.isEmpty()) {
            logEvent("WARNING", "Load Shedding", "Disconnected during hour " + simHour + ": " + joinNames(shedNames));
        }

        advanceClock();

        if (totalShutdown) {
            logEvent("ERROR", "Battery Depleted", flow.statusMessage);
            throw new BatteryDepletedException(flow.statusMessage);
        }

        return snapshot;
    }

    private FlowResult calculateFlow(double homeLoadKw, double solarKw, boolean gridOnline) {
        FlowResult flow = new FlowResult();
        double simulatedCharge = batteryBank.getCurrentChargeKwh();
        double capacity = batteryBank.getCapacityKwh();
        double eff = batteryBank.getEfficiency();
        double reserveFloor = batteryBank.getReserveFloorKwh();

        double solarToHome = Math.min(solarKw, homeLoadKw);
        double remainingSolar = Math.max(0.0, solarKw - solarToHome);
        double remainingLoad = Math.max(0.0, homeLoadKw - solarToHome);

        double solarToBattery = 0.0;
        double curtailedSolar = 0.0;
        if (remainingSolar > EPSILON) {
            if (batteryBank.isActive()) {
                double headroom = Math.max(0.0, capacity - simulatedCharge);
                solarToBattery = Math.min(remainingSolar,
                        Math.min(batteryBank.getMaxChargeRateKw(), headroom / eff));
                simulatedCharge = Math.min(capacity, simulatedCharge + solarToBattery * eff);
            }
            curtailedSolar = Math.max(0.0, remainingSolar - solarToBattery);
        }

        double batteryToHome = 0.0;
        if (remainingLoad > EPSILON && batteryBank.isActive()) {
            double floor = gridOnline ? reserveFloor : 0.0;
            double availableStored = Math.max(0.0, simulatedCharge - floor);
            double deliverable = Math.min(batteryBank.getMaxOutputKw(), availableStored * eff);
            batteryToHome = Math.min(remainingLoad, deliverable);
            simulatedCharge = Math.max(floor, simulatedCharge - batteryToHome / eff);
            remainingLoad = Math.max(0.0, remainingLoad - batteryToHome);
        }

        double gridToHome = 0.0;
        double gridToBattery = 0.0;
        if (gridOnline) {
            if (remainingLoad > EPSILON) {
                gridToHome = Math.min(remainingLoad, gridConnection.getMaxMeterLoadKw());
                remainingLoad = Math.max(0.0, remainingLoad - gridToHome);
            }
            if (batteryBank.isActive() && solarToBattery <= EPSILON && batteryToHome <= EPSILON) {
                double neededToReserve = Math.max(0.0, reserveFloor - simulatedCharge);
                if (neededToReserve > EPSILON) {
                    double meterHeadroom = Math.max(0.0, gridConnection.getMaxMeterLoadKw() - gridToHome);
                    gridToBattery = Math.min(meterHeadroom,
                            Math.min(batteryBank.getMaxChargeRateKw(), neededToReserve / eff));
                    simulatedCharge = Math.min(capacity, simulatedCharge + gridToBattery * eff);
                }
            }
        }

        flow.solarToHomeKwh = solarToHome;
        flow.solarToBatteryKwh = solarToBattery;
        flow.batteryToHomeKwh = batteryToHome;
        flow.gridToHomeKwh = gridToHome;
        flow.gridToBatteryKwh = gridToBattery;
        flow.curtailedSolarKwh = curtailedSolar;
        flow.batterySocPercent = (simulatedCharge / capacity) * 100.0;

        if (!gridOnline) {
            if (remainingLoad > EPSILON && simulatedCharge <= EPSILON) {
                flow.status = STATUS_TOTAL_SHUTDOWN;
                flow.statusMessage = "Projected total shutdown during blackout.";
            } else if (remainingLoad > EPSILON) {
                flow.status = STATUS_LOAD_SHEDDING;
                flow.statusMessage = "Projected load shedding required off-grid.";
            } else {
                flow.status = STATUS_BLACKOUT_ACTIVE;
                flow.statusMessage = "Projected off-grid operation.";
            }
        } else if (gridToBattery > EPSILON) {
            flow.status = STATUS_EMERGENCY_GRID_RECHARGE;
            flow.statusMessage = "Projected emergency grid recharge to reserve floor.";
        } else if (curtailedSolar > EPSILON || capacity - simulatedCharge <= EPSILON) {
            flow.status = STATUS_BATTERY_FULL_STANDBY;
            flow.statusMessage = "Projected battery full standby.";
        } else if (gridToHome > EPSILON && simulatedCharge <= reserveFloor + EPSILON) {
            flow.status = STATUS_BATTERY_RESERVE_PROTECTED;
            flow.statusMessage = "Projected battery reserve protection active.";
        } else {
            flow.status = STATUS_NORMAL;
            flow.statusMessage = "Projected normal operation.";
        }

        return flow;
    }

    private void validateInstantCapacity(double candidateLoadKw, String appName) throws OverloadException {
        if (!Double.isFinite(candidateLoadKw) || candidateLoadKw < 0.0 || candidateLoadKw > MAX_POWER_LIMIT_KW) {
            throw new IllegalArgumentException("Invalid load for " + appName + ": " + candidateLoadKw);
        }
        double solarKw = solarPanel.previewPowerKw(currentHour, currentWeather);
        boolean gridOnline = !blackoutMode && gridConnection.isAvailable();
        double maxAvailableKw = solarKw + batteryBank.getDeliverableKwh(!gridOnline)
                + (gridOnline ? gridConnection.getMaxMeterLoadKw() : 0.0);

        if (candidateLoadKw > maxAvailableKw + EPSILON) {
            double excess = candidateLoadKw - maxAvailableKw;
            throw new OverloadException(
                    "Cannot power " + appName + ": load " + String.format("%.2f", candidateLoadKw)
                            + " kW exceeds available capacity " + String.format("%.2f", maxAvailableKw) + " kW.",
                    excess);
        }
    }

    private ArrayList<String> shedExcessLoads(double offGridLimitKw) {
        ArrayList<String> shedNames = new ArrayList<>();
        double currentLoad = getTotalLoadKw();
        if (currentLoad <= offGridLimitKw + EPSILON) {
            return shedNames;
        }

        ArrayList<Appliance> nonCritical = new ArrayList<>();
        ArrayList<Appliance> critical = new ArrayList<>();
        for (Appliance a : appliances) {
            if (a.isActive() && !a.isAutoDisconnected()) {
                if (a.isCritical()) {
                    critical.add(a);
                } else {
                    nonCritical.add(a);
                }
            }
        }

        Collections.sort(nonCritical, Collections.reverseOrder());
        for (Appliance a : nonCritical) {
            if (currentLoad <= offGridLimitKw + EPSILON) {
                break;
            }
            a.setAutoDisconnected(true);
            currentLoad -= a.getRatedPowerKw();
            shedNames.add(a.getName());
        }

        if (currentLoad > offGridLimitKw + EPSILON) {
            Collections.sort(critical, Collections.reverseOrder());
            for (Appliance a : critical) {
                if (currentLoad <= offGridLimitKw + EPSILON) {
                    break;
                }
                a.setAutoDisconnected(true);
                currentLoad -= a.getRatedPowerKw();
                shedNames.add(a.getName());
            }
        }

        return shedNames;
    }

    private HourlySnapshot buildSnapshot(int hour, int day, String st, double homeLoadKw,
                                         double solarKw, FlowResult f, ArrayList<String> shedNames) {
        return new HourlySnapshot(
                hour,
                day,
                currentWeather,
                blackoutMode,
                st,
                f.statusMessage,
                homeLoadKw,
                solarKw,
                f.solarToHomeKwh,
                f.solarToBatteryKwh,
                f.batteryToHomeKwh,
                f.gridToHomeKwh,
                f.gridToBatteryKwh,
                f.curtailedSolarKwh,
                f.batterySocPercent,
                new ArrayList<>(shedNames)
        );
    }

    private void advanceClock() {
        totalSimulatedHours++;
        currentHour++;
        if (currentHour >= 24) {
            currentHour = 0;
            dayNumber++;
        }
    }

    private int findApplianceIndex(String id) {
        if (id == null) {
            return -1;
        }
        String trimmed = id.trim();
        for (int i = 0; i < appliances.size(); i++) {
            if (appliances.get(i).getId().equals(trimmed)) {
                return i;
            }
        }
        return -1;
    }

    private static String joinNames(ArrayList<String> names) {
        if (names == null || names.isEmpty()) {
            return "None";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(names.get(i));
        }
        return sb.toString();
    }

    private void logEvent(String sev, String title, String msg) {
        eventLog.add(new LogEntry(dayNumber, currentHour, sev, title, msg));
    }

    public void updateSettings(double solarCap, double solarEff, double batCap, double batReserve,
                               double batMaxOut, double batMaxChg, double gridMaxLoad, double flatPrice, double co2) {
        if (!Double.isFinite(solarCap) || solarCap <= 0.0 || solarCap > 10000.0) {
            throw new IllegalArgumentException("solarCap must be > 0 and <= 10000.0: " + solarCap);
        }
        if (!Double.isFinite(solarEff) || solarEff <= 0.0 || solarEff > 1.0) {
            throw new IllegalArgumentException("solarEff must be > 0 and <= 1.0: " + solarEff);
        }
        if (!Double.isFinite(batCap) || batCap <= 0.0 || batCap > 10000.0) {
            throw new IllegalArgumentException("batCap must be > 0 and <= 10000.0: " + batCap);
        }
        if (!Double.isFinite(batReserve)
                || batReserve < BatteryBank.MIN_RESERVE_PERCENT
                || batReserve > BatteryBank.MAX_RESERVE_PERCENT) {
            throw new IllegalArgumentException("batReserve must be between "
                    + BatteryBank.MIN_RESERVE_PERCENT + " and " + BatteryBank.MAX_RESERVE_PERCENT + ": " + batReserve);
        }
        if (!Double.isFinite(batMaxOut) || batMaxOut <= 0.0 || batMaxOut > 10000.0) {
            throw new IllegalArgumentException("batMaxOut must be > 0 and <= 10000.0: " + batMaxOut);
        }
        if (!Double.isFinite(batMaxChg) || batMaxChg <= 0.0 || batMaxChg > 10000.0) {
            throw new IllegalArgumentException("batMaxChg must be > 0 and <= 10000.0: " + batMaxChg);
        }
        if (!Double.isFinite(gridMaxLoad) || gridMaxLoad <= 0.0 || gridMaxLoad > MAX_POWER_LIMIT_KW) {
            throw new IllegalArgumentException("gridMaxLoad must be > 0 and <= " + MAX_POWER_LIMIT_KW + ": " + gridMaxLoad);
        }
        if (!Double.isFinite(flatPrice) || flatPrice < 0.0 || flatPrice > MAX_POWER_LIMIT_KW) {
            throw new IllegalArgumentException("flatPrice must be >= 0 and <= " + MAX_POWER_LIMIT_KW + ": " + flatPrice);
        }
        if (!Double.isFinite(co2) || co2 < 0.0) {
            throw new IllegalArgumentException("CO2 factor must be >= 0: " + co2);
        }

        solarPanel.setMaxCapacityKw(solarCap);
        solarPanel.setEfficiency(solarEff);
        batteryBank.setCapacityKwh(batCap);
        if (batteryBank.getCurrentChargeKwh() > batCap) {
            batteryBank.setCurrentChargeKwh(batCap);
        }
        batteryBank.setReservePercentage(batReserve);
        batteryBank.setMaxOutputKw(batMaxOut);
        batteryBank.setMaxChargeRateKw(batMaxChg);
        gridConnection.setMaxMeterLoadKw(gridMaxLoad);
        gridConnection.setPricePerKwh(flatPrice);
        this.co2FactorKgPerKwh = co2;
        logEvent("INFO", "Settings Updated", "System parameters updated.");
    }

    public void reset() {
        this.currentHour = 0;
        this.dayNumber = 1;
        this.totalSimulatedHours = 0;
        this.currentWeather = Weather.SUNNY;
        this.blackoutMode = false;
        this.status = STATUS_NORMAL;

        this.totalSolarProducedKwh = 0.0;
        this.totalSolarToHomeKwh = 0.0;
        this.totalSolarToBatteryKwh = 0.0;
        this.totalBatteryToHomeKwh = 0.0;
        this.totalGridToHomeKwh = 0.0;
        this.totalGridToBatteryKwh = 0.0;
        this.totalCurtailedSolarKwh = 0.0;

        this.hourlyHistory.clear();
        this.eventLog.clear();

        boolean solarWasActive = this.solarPanel.isActive();
        this.solarPanel.turnOff();
        if (solarWasActive) {
            this.solarPanel.turnOn();
        }
        this.batteryBank.resetToChargePercent(80.0);
        this.gridConnection.setAvailable(true);
        this.gridConnection.setTotalGridUsedKwh(0.0);
        this.gridConnection.resetCurrentImport();

        for (Appliance a : appliances) {
            a.setAutoDisconnected(false);
        }
        logEvent("INFO", "System Reset", "SmartHome simulation reset to initial state.");
    }

    public void restoreLoadedState(int currentHour, int dayNumber, int totalSimulatedHours,
                                   String currentWeather, boolean blackoutMode, double co2FactorKgPerKwh,
                                   double totalSolarProducedKwh, double totalSolarToHomeKwh, double totalSolarToBatteryKwh,
                                   double totalBatteryToHomeKwh, double totalGridToHomeKwh, double totalGridToBatteryKwh,
                                   double totalCurtailedSolarKwh, ArrayList<Appliance> loadedAppliances) {
        if (currentHour < 0 || currentHour > 23) {
            throw new IllegalArgumentException("Hour must be 0..23: " + currentHour);
        }
        if (dayNumber < 1) {
            throw new IllegalArgumentException("Day number must be >= 1: " + dayNumber);
        }
        if (totalSimulatedHours < 0) {
            throw new IllegalArgumentException("Total simulated hours must be >= 0: " + totalSimulatedHours);
        }
        if (!Weather.isValid(currentWeather)) {
            throw new IllegalArgumentException("Invalid weather: " + currentWeather);
        }
        if (!Double.isFinite(co2FactorKgPerKwh) || co2FactorKgPerKwh < 0.0) {
            throw new IllegalArgumentException("Invalid CO2 factor: " + co2FactorKgPerKwh);
        }
        if (!Double.isFinite(totalSolarProducedKwh) || totalSolarProducedKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalSolarProducedKwh: " + totalSolarProducedKwh);
        }
        if (!Double.isFinite(totalSolarToHomeKwh) || totalSolarToHomeKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalSolarToHomeKwh: " + totalSolarToHomeKwh);
        }
        if (!Double.isFinite(totalSolarToBatteryKwh) || totalSolarToBatteryKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalSolarToBatteryKwh: " + totalSolarToBatteryKwh);
        }
        if (!Double.isFinite(totalBatteryToHomeKwh) || totalBatteryToHomeKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalBatteryToHomeKwh: " + totalBatteryToHomeKwh);
        }
        if (!Double.isFinite(totalGridToHomeKwh) || totalGridToHomeKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalGridToHomeKwh: " + totalGridToHomeKwh);
        }
        if (!Double.isFinite(totalGridToBatteryKwh) || totalGridToBatteryKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalGridToBatteryKwh: " + totalGridToBatteryKwh);
        }
        if (!Double.isFinite(totalCurtailedSolarKwh) || totalCurtailedSolarKwh < 0.0) {
            throw new IllegalArgumentException("Invalid totalCurtailedSolarKwh: " + totalCurtailedSolarKwh);
        }

        ArrayList<Appliance> validatedAppliances = new ArrayList<>();
        if (loadedAppliances != null) {
            for (Appliance a : loadedAppliances) {
                if (a == null) {
                    throw new IllegalArgumentException("Loaded appliances list cannot contain null.");
                }
                for (Appliance existingApp : validatedAppliances) {
                    if (existingApp.getId().equals(a.getId())) {
                        throw new IllegalArgumentException("Duplicate appliance ID in loaded state: " + a.getId());
                    }
                }
                validatedAppliances.add(a);
            }
        }

        this.currentHour = currentHour;
        this.dayNumber = dayNumber;
        this.totalSimulatedHours = totalSimulatedHours;
        this.currentWeather = currentWeather;
        this.blackoutMode = blackoutMode;
        this.gridConnection.setAvailable(!blackoutMode);
        this.status = blackoutMode ? STATUS_BLACKOUT_ACTIVE : STATUS_NORMAL;
        this.co2FactorKgPerKwh = co2FactorKgPerKwh;

        this.totalSolarProducedKwh = totalSolarProducedKwh;
        this.totalSolarToHomeKwh = totalSolarToHomeKwh;
        this.totalSolarToBatteryKwh = totalSolarToBatteryKwh;
        this.totalBatteryToHomeKwh = totalBatteryToHomeKwh;
        this.totalGridToHomeKwh = totalGridToHomeKwh;
        this.totalGridToBatteryKwh = totalGridToBatteryKwh;
        this.totalCurtailedSolarKwh = totalCurtailedSolarKwh;

        this.gridConnection.setTotalGridUsedKwh(this.totalGridToHomeKwh + this.totalGridToBatteryKwh);
        this.gridConnection.resetCurrentImport();
        this.batteryBank.markIdle(blackoutMode);

        this.appliances.clear();
        this.appliances.addAll(validatedAppliances);
        this.hourlyHistory.clear();
        this.eventLog.clear();
        logEvent("INFO", "State Restored", "Loaded saved SmartHome state.");
    }

    public double getTotalLoadKw() {
        double total = 0.0;
        for (Appliance a : appliances) {
            total += a.consumePowerKw();
        }
        return total;
    }

    public double getCleanEnergyDeliveredKwh() {
        return totalSolarToHomeKwh + totalBatteryToHomeKwh;
    }

    public double getTotalHomeEnergyDeliveredKwh() {
        return totalSolarToHomeKwh + totalBatteryToHomeKwh + totalGridToHomeKwh;
    }

    public double getCleanEnergyPercentage() {
        double totalHome = getTotalHomeEnergyDeliveredKwh();
        if (totalHome <= EPSILON) {
            return 0.0;
        }
        return (getCleanEnergyDeliveredKwh() / totalHome) * 100.0;
    }

    public double getTotalGridImportedKwh() {
        return totalGridToHomeKwh + totalGridToBatteryKwh;
    }

    public double getGridImportCostEgp() {
        return getTotalGridImportedKwh() * gridConnection.getPricePerKwh();
    }

    public double getBillBeforeSolarEgp() {
        return getTotalHomeEnergyDeliveredKwh() * gridConnection.getPricePerKwh();
    }

    public double getTotalCostSavedEgp() {
        return Math.max(0.0, getBillBeforeSolarEgp() - getGridImportCostEgp());
    }

    public double getProjectedMonthlySavingsEgp() {
        if (totalSimulatedHours <= 0) {
            return 0.0;
        }
        return (getTotalCostSavedEgp() / totalSimulatedHours) * 24.0 * 30.0;
    }

    public double getCo2PreventedKg() {
        return getCleanEnergyDeliveredKwh() * co2FactorKgPerKwh;
    }

    public SolarPanel getSolarPanel() {
        return solarPanel;
    }

    public BatteryBank getBatteryBank() {
        return batteryBank;
    }

    public GridConnection getGridConnection() {
        return gridConnection;
    }

    public ArrayList<Appliance> getAppliances() {
        return new ArrayList<>(appliances);
    }

    public ArrayList<HourlySnapshot> getHourlyHistory() {
        return new ArrayList<>(hourlyHistory);
    }

    public ArrayList<LogEntry> getEventLog() {
        return new ArrayList<>(eventLog);
    }

    public int getCurrentHour() {
        return currentHour;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public int getTotalSimulatedHours() {
        return totalSimulatedHours;
    }

    public String getCurrentWeather() {
        return currentWeather;
    }

    public void setCurrentWeather(String weather) {
        if (!Weather.isValid(weather)) {
            throw new IllegalArgumentException("Invalid weather: " + weather);
        }
        this.currentWeather = weather;
    }

    public boolean isBlackoutMode() {
        return blackoutMode;
    }

    public String getStatus() {
        return status;
    }

    public double getCo2FactorKgPerKwh() {
        return co2FactorKgPerKwh;
    }

    public void setReservePercentage(double reservePercentage) {
        batteryBank.setReservePercentage(reservePercentage);
    }

    public double getTotalSolarProducedKwh() {
        return totalSolarProducedKwh;
    }

    public double getTotalSolarToHomeKwh() {
        return totalSolarToHomeKwh;
    }

    public double getTotalSolarToBatteryKwh() {
        return totalSolarToBatteryKwh;
    }

    public double getTotalBatteryToHomeKwh() {
        return totalBatteryToHomeKwh;
    }

    public double getTotalGridToHomeKwh() {
        return totalGridToHomeKwh;
    }

    public double getTotalGridToBatteryKwh() {
        return totalGridToBatteryKwh;
    }

    public double getTotalCurtailedSolarKwh() {
        return totalCurtailedSolarKwh;
    }
}
