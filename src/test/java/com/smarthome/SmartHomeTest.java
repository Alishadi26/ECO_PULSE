package com.smarthome;

import com.smarthome.exceptions.BatteryDepletedException;
import com.smarthome.exceptions.OverloadException;
import com.smarthome.io.HomeFileManager;
import com.smarthome.model.Appliance;
import com.smarthome.model.BatteryBank;
import com.smarthome.model.CriticalAppliance;
import com.smarthome.model.GridConnection;
import com.smarthome.model.HourlySnapshot;
import com.smarthome.model.NonCriticalAppliance;
import com.smarthome.model.SmartHome;
import com.smarthome.model.SolarPanel;
import com.smarthome.model.Weather;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SmartHomeTest {

    @Test
    public void testOverloadExceptionMessageAndExcessLoad() {
        OverloadException ex = assertThrows(OverloadException.class, () -> {
            throw new OverloadException("Grid limit exceeded", 1.75);
        });
        assertEquals("Grid limit exceeded", ex.getMessage());
        assertEquals(1.75, ex.getExcessLoadKw(), 0.0001);
        assertTrue(ex instanceof Exception);
        assertFalse((Object) ex instanceof RuntimeException);
    }

    @Test
    public void testBatteryDepletedExceptionMessageAndCheckedBehavior() {
        BatteryDepletedException ex = assertThrows(BatteryDepletedException.class, () -> {
            throw new BatteryDepletedException("Battery reached reserve limit");
        });
        assertEquals("Battery reached reserve limit", ex.getMessage());
        assertTrue(ex instanceof Exception);
        assertFalse((Object) ex instanceof RuntimeException);
    }

    @Test
    public void testPolymorphismAndAutoDisconnectedBehavior() {
        SmartHome home = new SmartHome(new SolarPanel(), new BatteryBank(), new GridConnection());
        Appliance crit = new CriticalAppliance("C-1", "Medical Pump", 0.50);
        Appliance nonCrit = new NonCriticalAppliance("N-1", "Heater", 2.00);
        crit.turnOn();
        nonCrit.turnOn();

        home.addAppliance(crit);
        home.addAppliance(nonCrit);

        ArrayList<Appliance> list = home.getAppliances();
        assertEquals(2, list.size());
        assertTrue(list.get(0).isCritical());
        assertFalse(list.get(1).isCritical());
        assertEquals(0.50, list.get(0).consumePowerKw(), 1e-6);
        assertEquals(2.00, list.get(1).getCurrentPowerKw(), 1e-6);
        assertEquals(2.50, home.getTotalLoadKw(), 1e-6);

        nonCrit.setAutoDisconnected(true);
        assertEquals(0.0, nonCrit.consumePowerKw(), 1e-6);
        assertEquals(0.50, home.getTotalLoadKw(), 1e-6);
    }

    @Test
    public void testComparableAndEcoModeShedsHeaviestNonCritical() {
        SmartHome home = SmartHome.createDefaultHome();

        Appliance first = home.applyEcoMode();
        assertNotNull(first);
        assertEquals("NONCRIT-3", first.getId());
        assertFalse(first.isActive());

        Appliance second = home.applyEcoMode();
        assertNotNull(second);
        assertEquals("NONCRIT-1", second.getId());
        assertFalse(second.isActive());

        Appliance third = home.applyEcoMode();
        assertNotNull(third);
        assertEquals("NONCRIT-2", third.getId());
        assertFalse(third.isActive());

        assertNull(home.applyEcoMode());
        assertTrue(home.findApplianceById("CRIT-1").isActive());
        assertTrue(home.findApplianceById("CRIT-2").isActive());
        assertTrue(home.findApplianceById("CRIT-3").isActive());

        ArrayList<Appliance> sortable = home.getAppliances();
        Collections.sort(sortable);
        for (int i = 1; i < sortable.size(); i++) {
            assertTrue(sortable.get(i - 1).getRatedPowerKw() <= sortable.get(i).getRatedPowerKw());
        }
    }

    @Test
    public void testCloneablePerformsDeepCopyOfDate() {
        SmartHome home = SmartHome.createDefaultHome();
        Appliance original = home.findApplianceById("NONCRIT-1");
        Date originalDate = original.getDateAdded();
        assertNotNull(originalDate);

        Appliance cloned = home.cloneAppliance("NONCRIT-1");
        assertNotSame(original, cloned);
        assertEquals(original.getRatedPowerKw(), cloned.getRatedPowerKw(), 1e-6);
        assertFalse(cloned.isActive());
        assertNotSame(originalDate, cloned.getDateAdded());

        Date shifted = new Date(originalDate.getTime() + 86_400_000L);
        cloned.setDateAdded(shifted);
        assertNotEquals(shifted.getTime(), original.getDateAdded().getTime());
    }

    @Test
    public void testSolarPanelDayNightMathAndValidation() {
        SolarPanel panel = new SolarPanel("SOL-1", "Rooftop Solar", 4.0, 0.85);
        assertEquals(0.0, panel.previewPowerKw(0, Weather.SUNNY), 1e-6);
        assertEquals(0.0, panel.previewPowerKw(6, Weather.SUNNY), 1e-6);
        assertEquals(0.0, panel.previewPowerKw(18, Weather.SUNNY), 1e-6);
        assertEquals(3.40, panel.generatePowerKw(12, Weather.SUNNY), 1e-6);
        assertEquals(1.53, panel.previewPowerKw(12, Weather.CLOUDY), 1e-6);
        assertEquals(0.51, panel.previewPowerKw(12, Weather.RAINY), 1e-6);

        assertThrows(IllegalArgumentException.class, () -> panel.previewPowerKw(-1, Weather.SUNNY));
        assertThrows(IllegalArgumentException.class, () -> panel.previewPowerKw(24, Weather.SUNNY));
        assertThrows(IllegalArgumentException.class, () -> panel.previewPowerKw(12, "WINDY"));
        assertThrows(IllegalArgumentException.class, () -> panel.previewPowerKw(12, null));
    }

    @Test
    public void testBatteryBankReserveProtectionEmergencyAndValidation() {
        BatteryBank battery = new BatteryBank("BAT-1", "Home Battery", 10.0, 50.0, 4.0, 4.0, 40.0, 1.0);

        double normalDelivered = battery.discharge(2.0, false);
        assertEquals(1.0, normalDelivered, 1e-6);
        assertEquals(4.0, battery.getCurrentChargeKwh(), 1e-6);
        assertEquals(BatteryBank.STATUS_RESERVE_LIMIT, battery.getStatus());
        assertEquals(0.0, battery.discharge(1.0, false), 1e-6);

        double emergencyDelivered = battery.discharge(5.0, true);
        assertEquals(4.0, emergencyDelivered, 1e-6);
        assertEquals(0.0, battery.getCurrentChargeKwh(), 1e-6);
        assertEquals(BatteryBank.STATUS_DEPLETED, battery.getStatus());

        assertThrows(IllegalArgumentException.class, () -> battery.charge(-1.0));
        assertThrows(IllegalArgumentException.class, () -> battery.charge(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> battery.discharge(-0.5, false));
        assertThrows(IllegalArgumentException.class, () -> battery.discharge(Double.NaN, true));
    }

    @Test
    public void testGridConnectionDrawPowerAndOverloadException() throws OverloadException {
        GridConnection grid = new GridConnection(5.0, 2.5);
        double cost = grid.drawPower(3.0);
        assertEquals(7.5, cost, 1e-6);
        assertEquals(3.0, grid.getTotalGridUsedKwh(), 1e-6);
        assertEquals(3.0, grid.getCurrentImportKw(), 1e-6);

        OverloadException limitEx = assertThrows(OverloadException.class, () -> grid.drawPower(6.0));
        assertEquals(1.0, limitEx.getExcessLoadKw(), 1e-6);

        grid.setAvailable(false);
        assertThrows(OverloadException.class, () -> grid.drawPower(1.0));
    }

    @Test
    public void testTwentyFourHourSimulationTracksSolarSavingsAndCo2() throws Exception {
        SmartHome home = SmartHome.createDefaultHome();
        home.setCurrentWeather(Weather.SUNNY);

        for (int i = 0; i < 24; i++) {
            HourlySnapshot snapshot = home.simulateHour();
            assertNotNull(snapshot);
        }

        assertEquals(24, home.getTotalSimulatedHours());
        assertEquals(2, home.getDayNumber());
        assertEquals(0, home.getCurrentHour());
        assertEquals(24, home.getHourlyHistory().size());

        assertTrue(home.getTotalSolarProducedKwh() > 0.0);
        assertTrue(home.getCleanEnergyPercentage() > 0.0);
        assertTrue(home.getTotalCostSavedEgp() > 0.0);
        assertTrue(home.getCo2PreventedKg() > 0.0);
    }

    @Test
    public void testToggleApplianceThrowsOverloadException() {
        SmartHome home = SmartHome.createDefaultHome();
        Appliance megaLoad = new NonCriticalAppliance("APP-MEGA", "EV Fast Charger", 10.0);
        home.addAppliance(megaLoad);

        OverloadException ex = assertThrows(OverloadException.class,
                () -> home.toggleAppliance("APP-MEGA", true));
        assertTrue(ex.getExcessLoadKw() > 0.0);
        assertFalse(megaLoad.isActive());
    }

    @Test
    public void testNightBlackoutLoadSheddingAndBatteryDepletion() {
        SmartHome home = new SmartHome(
                new SolarPanel("SOL-1", "Solar", 4.0, 0.85),
                new BatteryBank("BAT-1", "Battery", 2.0, 100.0, 3.0, 2.0, 40.0, 0.95),
                new GridConnection(8.0, 2.0)
        );

        CriticalAppliance fridge = new CriticalAppliance("C-FRIDGE", "Fridge", 0.38);
        fridge.turnOn();
        NonCriticalAppliance heater = new NonCriticalAppliance("N-HEAT", "Heater", 2.50);
        heater.turnOn();
        home.addAppliance(fridge);
        home.addAppliance(heater);

        home.triggerBlackout(true);
        assertTrue(home.isBlackoutMode());
        assertTrue(heater.isAutoDisconnected());
        assertFalse(fridge.isAutoDisconnected());
        assertEquals(SmartHome.STATUS_LOAD_SHEDDING, home.getStatus());

        assertThrows(BatteryDepletedException.class, () -> {
            for (int i = 0; i < 8; i++) {
                home.simulateHour();
            }
        });
        assertEquals(SmartHome.STATUS_TOTAL_SHUTDOWN, home.getStatus());

        home.triggerBlackout(false);
        assertFalse(home.isBlackoutMode());
        assertEquals(SmartHome.STATUS_NORMAL, home.getStatus());
    }

    @Test
    public void testSaveAndLoadStateRoundTrip(@TempDir Path tempDir) throws Exception {
        SmartHome savedHome = SmartHome.createDefaultHome();
        savedHome.updateSettings(5.0, 0.90, 10.0, 30.0, 3.5, 2.5, 9.0, 2.50, 0.45);
        savedHome.setCurrentWeather(Weather.CLOUDY);
        savedHome.simulateHour();
        savedHome.simulateHour();
        savedHome.getSolarPanel().turnOff();

        Appliance heater = savedHome.findApplianceById("NONCRIT-3");
        heater.setAutoDisconnected(true);
        Appliance washer = savedHome.findApplianceById("NONCRIT-2");
        washer.turnOff();

        File saveFile = tempDir.resolve("roundtrip_home.txt").toFile();
        HomeFileManager.saveState(savedHome, saveFile);

        SmartHome loadedHome = new SmartHome();
        HomeFileManager.loadState(loadedHome, saveFile);

        assertEquals(5.0, loadedHome.getSolarPanel().getMaxCapacityKw(), 0.001);
        assertEquals(0.90, loadedHome.getSolarPanel().getEfficiency(), 0.001);
        assertFalse(loadedHome.getSolarPanel().isActive());
        assertEquals(10.0, loadedHome.getBatteryBank().getCapacityKwh(), 0.001);
        assertEquals(savedHome.getBatteryBank().getCurrentChargeKwh(),
                loadedHome.getBatteryBank().getCurrentChargeKwh(), 0.001);
        assertEquals(30.0, loadedHome.getBatteryBank().getReservePercentage(), 0.001);
        assertEquals(3.5, loadedHome.getBatteryBank().getMaxOutputKw(), 0.001);
        assertEquals(2.5, loadedHome.getBatteryBank().getMaxChargeRateKw(), 0.001);
        assertEquals(0.95, loadedHome.getBatteryBank().getEfficiency(), 0.001);
        assertEquals(9.0, loadedHome.getGridConnection().getMaxMeterLoadKw(), 0.001);
        assertEquals(2.50, loadedHome.getGridConnection().getPricePerKwh(), 0.001);
        assertEquals(Weather.CLOUDY, loadedHome.getCurrentWeather());
        assertEquals(savedHome.getCurrentHour(), loadedHome.getCurrentHour());
        assertEquals(savedHome.getDayNumber(), loadedHome.getDayNumber());
        assertEquals(2, loadedHome.getTotalSimulatedHours());
        assertEquals(0.45, loadedHome.getCo2FactorKgPerKwh(), 0.001);
        assertEquals(savedHome.getTotalGridImportedKwh(), loadedHome.getTotalGridImportedKwh(), 0.001);

        ArrayList<Appliance> appliances = loadedHome.getAppliances();
        assertEquals(6, appliances.size());
        assertInstanceOf(CriticalAppliance.class, loadedHome.findApplianceById("CRIT-1"));
        assertTrue(loadedHome.findApplianceById("CRIT-1").isActive());
        assertInstanceOf(NonCriticalAppliance.class, loadedHome.findApplianceById("NONCRIT-3"));
        assertTrue(loadedHome.findApplianceById("NONCRIT-3").isAutoDisconnected());
        assertFalse(loadedHome.findApplianceById("NONCRIT-2").isActive());
    }

    @Test
    public void testLoadStateRejectsCorruptedHeaderWithoutMutatingHome(@TempDir Path tempDir) throws IOException {
        File badFile = tempDir.resolve("corrupted_home.txt").toFile();
        try (PrintWriter out = new PrintWriter(badFile, "UTF-8")) {
            out.println("# WRONG-HEADER");
            out.println("WEATHER=RAINY");
        }

        SmartHome home = SmartHome.createDefaultHome();
        int originalCount = home.getAppliances().size();
        assertThrows(IOException.class, () -> HomeFileManager.loadState(home, badFile));
        assertEquals(Weather.SUNNY, home.getCurrentWeather());
        assertEquals(originalCount, home.getAppliances().size());
    }

    @Test
    public void testLoadStateRejectsOutOfRangeValuesWithoutMutatingHome(@TempDir Path tempDir) throws IOException {
        File badFile = tempDir.resolve("invalid_values.txt").toFile();
        try (PrintWriter out = new PrintWriter(badFile, "UTF-8")) {
            out.println(HomeFileManager.SAVE_HEADER);
            out.println("WEATHER=RAINY");
            out.println("SOLAR_EFFICIENCY=2.5");
            out.println("APPLIANCE|CRITICAL|CRIT-9|Test|0.20|true|false");
        }

        SmartHome home = SmartHome.createDefaultHome();
        int originalCount = home.getAppliances().size();
        assertThrows(IOException.class, () -> HomeFileManager.loadState(home, badFile));
        assertEquals(Weather.SUNNY, home.getCurrentWeather());
        assertEquals(originalCount, home.getAppliances().size());
        assertNull(home.findApplianceById("CRIT-9"));
    }

    @Test
    public void testDefaultHomeDataFileLoadsCleanly() throws IOException {
        File defaultFile = new File("home_data.txt");
        assertTrue(defaultFile.isFile());

        SmartHome loaded = new SmartHome();
        HomeFileManager.loadState(loaded, defaultFile);

        assertEquals(4.0, loaded.getSolarPanel().getMaxCapacityKw(), 0.001);
        assertEquals(0.85, loaded.getSolarPanel().getEfficiency(), 0.001);
        assertEquals(8.0, loaded.getBatteryBank().getCapacityKwh(), 0.001);
        assertEquals(80.0, loaded.getBatteryBank().getChargePercentage(), 0.001);
        assertEquals(40.0, loaded.getBatteryBank().getReservePercentage(), 0.001);
        assertEquals(8.0, loaded.getGridConnection().getMaxMeterLoadKw(), 0.001);
        assertEquals(2.0, loaded.getGridConnection().getPricePerKwh(), 0.001);
        assertEquals(12, loaded.getCurrentHour());
        assertEquals(1, loaded.getDayNumber());
        assertEquals(Weather.SUNNY, loaded.getCurrentWeather());
        assertEquals(8, loaded.getAppliances().size());
        assertEquals(1.95, loaded.getTotalLoadKw(), 0.001);
    }

    @Test
    public void testExportSdgReportIncludesMetricsAndSkipsAutoDisconnected(@TempDir Path tempDir) throws IOException {
        SmartHome home = new SmartHome();
        home.updateSettings(4.0, 0.85, 8.0, 40.0, 3.0, 2.0, 8.0, 2.00, 0.50);
        CriticalAppliance fridge = new CriticalAppliance("CRIT-1", "Refrigerator", 0.18);
        fridge.turnOn();
        NonCriticalAppliance shedAc = new NonCriticalAppliance("NONCRIT-1", "Air Conditioner", 1.50);
        shedAc.turnOn();
        shedAc.setAutoDisconnected(true);
        home.addAppliance(fridge);
        home.addAppliance(shedAc);

        File reportFile = tempDir.resolve("sdg7_test_report.txt").toFile();
        HomeFileManager.exportSdgReport(home, reportFile);

        assertTrue(reportFile.exists() && reportFile.length() > 0);
        String text = Files.readString(reportFile.toPath());
        assertTrue(text.contains("UN SDG 7"));
        assertTrue(text.contains("2.00 EGP/kWh"));
        assertTrue(text.contains("0.50 kg CO2/kWh"));
        assertTrue(text.contains("Refrigerator"));
        assertFalse(text.contains("Air Conditioner"));
        assertTrue(text.contains("Active Appliance Count: 1"));
        assertTrue(text.contains("Total Active Load: 0.18 kW"));
    }
}
