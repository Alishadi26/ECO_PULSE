package com.smarthome;

import com.smarthome.exceptions.BatteryDepletedException;
import com.smarthome.exceptions.OverloadException;
import com.smarthome.io.HomeFileManager;
import com.smarthome.model.Appliance;
import com.smarthome.model.CriticalAppliance;
import com.smarthome.model.NonCriticalAppliance;
import com.smarthome.model.SmartHome;
import com.smarthome.model.Weather;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Unit tests for custom exceptions and HomeFileManager
public class SmartHomeTest {

    @Test
    public void testOverloadExceptionMessageAndExcessLoad() {
        OverloadException ex = assertThrows(OverloadException.class, () -> {
            throw new OverloadException("Grid limit exceeded", 1.75);
        });
        assertEquals("Grid limit exceeded", ex.getMessage());
        assertEquals(1.75, ex.getExcessLoadKw(), 0.0001);
        assertTrue(ex instanceof Exception);
        // Cast to Object so javac allows checking it is not a RuntimeException
        assertFalse((Object) ex instanceof RuntimeException);
    }

    @Test
    public void testBatteryDepletedExceptionMessageAndCheckedBehavior() {
        BatteryDepletedException ex = assertThrows(BatteryDepletedException.class, () -> {
            throw new BatteryDepletedException("Battery reached reserve limit");
        });
        assertEquals("Battery reached reserve limit", ex.getMessage());
        assertTrue(ex instanceof Exception);
        // Cast to Object so javac allows checking it is not a RuntimeException
        assertFalse((Object) ex instanceof RuntimeException);
    }

    @Test
    public void testSaveAndLoadStateRoundTrip(@TempDir Path tempDir) throws IOException {
        SmartHome savedHome = new SmartHome();
        savedHome.getSolarPanel().setRatedCapacityKw(4.0);
        savedHome.getSolarPanel().setEfficiency(0.85);
        savedHome.getBatteryBank().setCapacityKwh(8.0);
        savedHome.getBatteryBank().setSocPercent(80.0);
        savedHome.getBatteryBank().setReservePercent(40.0);
        savedHome.getGridConnection().setMaxLoadKw(8.0);
        savedHome.getGridConnection().setRateEgpPerKwh(2.00);
        savedHome.setWeather(Weather.SUNNY);
        savedHome.setCurrentHour(12);
        savedHome.setTotalSolarKwh(6.50);
        savedHome.setTotalGridImportKwh(1.25);
        savedHome.setTotalCostEgp(2.50);
        savedHome.setTotalCo2EmittedKg(0.63);
        savedHome.setTotalCo2SavedKg(3.25);
        savedHome.clearAppliances();
        CriticalAppliance fridge = new CriticalAppliance("CRIT-1", "Refrigerator", 0.18);
        fridge.turnOn();
        NonCriticalAppliance heater = new NonCriticalAppliance("NONCRIT-3", "Water Heater", 2.00);
        heater.turnOff();
        savedHome.addAppliance(fridge);
        savedHome.addAppliance(heater);

        File saveFile = tempDir.resolve("roundtrip_home.txt").toFile();
        HomeFileManager.saveState(savedHome, saveFile);

        SmartHome loadedHome = new SmartHome();
        HomeFileManager.loadState(loadedHome, saveFile);

        assertEquals(4.0, loadedHome.getSolarPanel().getRatedCapacityKw(), 0.001);
        assertEquals(0.85, loadedHome.getSolarPanel().getEfficiency(), 0.001);
        assertEquals(8.0, loadedHome.getBatteryBank().getCapacityKwh(), 0.001);
        assertEquals(80.0, loadedHome.getBatteryBank().getSocPercent(), 0.001);
        assertEquals(40.0, loadedHome.getBatteryBank().getReservePercent(), 0.001);
        assertEquals(8.0, loadedHome.getGridConnection().getMaxLoadKw(), 0.001);
        assertEquals(2.00, loadedHome.getGridConnection().getRateEgpPerKwh(), 0.001);
        assertEquals(Weather.SUNNY, loadedHome.getWeather());
        assertEquals(12, loadedHome.getCurrentHour());
        assertEquals(6.50, loadedHome.getTotalSolarKwh(), 0.001);
        assertEquals(1.25, loadedHome.getTotalGridImportKwh(), 0.001);
        assertEquals(2.50, loadedHome.getTotalCostEgp(), 0.001);
        assertEquals(0.63, loadedHome.getTotalCo2EmittedKg(), 0.001);
        assertEquals(3.25, loadedHome.getTotalCo2SavedKg(), 0.001);

        List<Appliance> appliances = loadedHome.getAppliances();
        assertEquals(2, appliances.size());
        assertTrue(appliances.get(0) instanceof CriticalAppliance);
        assertEquals("CRIT-1", appliances.get(0).getId());
        assertEquals("Refrigerator", appliances.get(0).getName());
        assertEquals(0.18, appliances.get(0).getRatedPowerKw(), 0.001);
        assertTrue(appliances.get(0).isActive());
        assertTrue(appliances.get(1) instanceof NonCriticalAppliance);
        assertEquals("NONCRIT-3", appliances.get(1).getId());
        assertEquals("Water Heater", appliances.get(1).getName());
        assertEquals(2.00, appliances.get(1).getRatedPowerKw(), 0.001);
        assertFalse(appliances.get(1).isActive());
    }

    @Test
    public void testLoadStateRejectsCorruptedHeader(@TempDir Path tempDir) throws IOException {
        File badFile = tempDir.resolve("corrupted_home.txt").toFile();
        try (PrintWriter out = new PrintWriter(badFile)) {
            out.println("# WRONG-HEADER");
            out.println("WEATHER=SUNNY");
        }

        SmartHome home = new SmartHome();
        assertThrows(IOException.class, () -> HomeFileManager.loadState(home, badFile));
    }

    @Test
    public void testExportSdgReportCreatesNonEmptyFile(@TempDir Path tempDir) throws IOException {
        SmartHome home = new SmartHome();
        home.getSolarPanel().setRatedCapacityKw(4.0);
        home.getSolarPanel().setEfficiency(0.85);
        home.getBatteryBank().setCapacityKwh(8.0);
        home.getBatteryBank().setSocPercent(80.0);
        home.getBatteryBank().setReservePercent(40.0);
        home.getGridConnection().setMaxLoadKw(8.0);
        home.getGridConnection().setRateEgpPerKwh(2.00);
        home.setWeather(Weather.SUNNY);
        home.setCurrentHour(12);
        home.clearAppliances();
        CriticalAppliance fridge = new CriticalAppliance("CRIT-1", "Refrigerator", 0.18);
        fridge.turnOn();
        home.addAppliance(fridge);

        File reportFile = tempDir.resolve("sdg7_test_report.txt").toFile();
        HomeFileManager.exportSdgReport(home, reportFile);

        assertTrue(reportFile.exists());
        assertTrue(reportFile.length() > 0);

        StringBuilder content = new StringBuilder();
        try (Scanner scanner = new Scanner(reportFile)) {
            while (scanner.hasNextLine()) {
                content.append(scanner.nextLine()).append('\n');
            }
        }
        String text = content.toString();
        assertTrue(text.contains("UN SDG 7"));
        assertTrue(text.contains("2.00 EGP/kWh"));
        assertTrue(text.contains("0.50 kg CO2/kWh"));
        assertTrue(text.contains("Refrigerator"));
    }
}
