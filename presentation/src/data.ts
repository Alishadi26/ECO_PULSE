import type { V3 } from './scene/common';

// Every fact here is taken from src/main/java/com/smarthome/model/*.java

export type UmlKind = 'interface' | 'abstract class' | 'class' | 'final class';

export const UML_NODES: {
  id: string;
  kind: UmlKind;
  pos: V3;
  color: string;
  header: string;
  members: string[];
  note: string;
}[] = [
  {
    id: 'EnergyDevice',
    kind: 'abstract class',
    pos: [0, 3.2, 0],
    color: '#38bdf8',
    header: 'public abstract class EnergyDevice',
    members: ['- id, name : String', '- active : boolean', '- dateAdded : Date', '+ turnOn() / turnOff()', '+ abstract getCurrentPowerKw()', '+ equals() / hashCode() by id'],
    note: 'Root of the device hierarchy. Cannot be instantiated.',
  },
  {
    id: 'PowerConsumer',
    kind: 'interface',
    pos: [-5.4, 3.2, -0.6],
    color: '#ffc83d',
    header: 'public interface PowerConsumer',
    members: ['double consumePowerKw()'],
    note: 'Anything that draws power. Implemented by Appliance.',
  },
  {
    id: 'PowerProducer',
    kind: 'interface',
    pos: [5.4, 3.2, -0.6],
    color: '#ffc83d',
    header: 'public interface PowerProducer',
    members: ['double generatePowerKw(int hour, String weather)'],
    note: 'Anything that produces power. Implemented by SolarPanel.',
  },
  {
    id: 'Appliance',
    kind: 'abstract class',
    pos: [-3, 1, 0],
    color: '#ffc83d',
    header: 'abstract class Appliance extends EnergyDevice\n  implements PowerConsumer, Comparable<Appliance>, Cloneable',
    members: ['- ratedPowerKw : double', '- autoDisconnected : boolean', '+ consumePowerKw()', '+ abstract isCritical()', '+ compareTo() · clone()'],
    note: 'Shared behaviour of every appliance in the home.',
  },
  {
    id: 'SolarPanel',
    kind: 'class',
    pos: [2.3, 1, 0],
    color: '#3ddc84',
    header: 'class SolarPanel extends EnergyDevice implements PowerProducer',
    members: ['- maxCapacityKw = 4.0', '- efficiency = 0.85', '+ previewPowerKw(hour, weather)', '+ generatePowerKw(hour, weather)'],
    note: 'Produces power between 06:00 and 18:00 on a sine curve.',
  },
  {
    id: 'BatteryBank',
    kind: 'class',
    pos: [5.6, 1, 0.6],
    color: '#3ddc84',
    header: 'class BatteryBank extends EnergyDevice',
    members: ['- capacityKwh = 8.0', '- reservePercentage = 40.0', '+ charge(inputKwh)', '+ discharge(kwh, emergency)', '+ getDeliverableKwh(emergency)'],
    note: 'Stores solar surplus and protects a reserve floor.',
  },
  {
    id: 'CriticalAppliance',
    kind: 'class',
    pos: [-4.7, -1.2, 0.5],
    color: '#3ddc84',
    header: 'class CriticalAppliance extends Appliance',
    members: ['+ isCritical() → true'],
    note: 'Kept on during a blackout (fridge, lights, router).',
  },
  {
    id: 'NonCriticalAppliance',
    kind: 'class',
    pos: [-1.5, -1.2, 0.5],
    color: '#ff4d5e',
    header: 'class NonCriticalAppliance extends Appliance',
    members: ['+ isCritical() → false'],
    note: 'Shed first when off-grid power is not enough.',
  },
  {
    id: 'Weather',
    kind: 'final class',
    pos: [2.6, -1.2, -0.6],
    color: '#8794b0',
    header: 'public final class Weather',
    members: ['SUNNY 1.0 · CLOUDY 0.45 · RAINY 0.15', '- private Weather() {}', '+ static getMultiplier(weather)'],
    note: 'Utility class: constants only, no objects.',
  },
  {
    id: 'GridConnection',
    kind: 'class',
    pos: [5.6, -1.2, 0],
    color: '#38bdf8',
    header: 'public class GridConnection',
    members: ['- maxMeterLoadKw = 8.0', '- pricePerKwh = 2.0 EGP', '+ drawPower(kw) throws OverloadException'],
    note: 'The utility grid. Can go offline in a blackout.',
  },
  {
    id: 'SmartHome',
    kind: 'class',
    pos: [0, -3.5, 1],
    color: '#c084fc',
    header: 'public class SmartHome',
    members: ['- solarPanel, batteryBank, gridConnection', '- ArrayList<Appliance> appliances', '+ simulateHour() · triggerBlackout()', '+ applyEcoMode() · cloneAppliance()'],
    note: 'The controller. Composes all parts and runs the hourly simulation.',
  },
  {
    id: 'HourlySnapshot',
    kind: 'class',
    pos: [3.6, -3.5, 1],
    color: '#c084fc',
    header: 'public class HourlySnapshot',
    members: ['16 private final fields', 'hour · weather · solarToHomeKwh …', 'shedApplianceNames'],
    note: 'Immutable record of one simulated hour.',
  },
];

export const UML_EDGES: { from: string; to: string; type: 'extends' | 'implements' | 'has' }[] = [
  { from: 'Appliance', to: 'EnergyDevice', type: 'extends' },
  { from: 'SolarPanel', to: 'EnergyDevice', type: 'extends' },
  { from: 'BatteryBank', to: 'EnergyDevice', type: 'extends' },
  { from: 'CriticalAppliance', to: 'Appliance', type: 'extends' },
  { from: 'NonCriticalAppliance', to: 'Appliance', type: 'extends' },
  { from: 'Appliance', to: 'PowerConsumer', type: 'implements' },
  { from: 'SolarPanel', to: 'PowerProducer', type: 'implements' },
  { from: 'SolarPanel', to: 'Weather', type: 'has' },
  { from: 'SmartHome', to: 'SolarPanel', type: 'has' },
  { from: 'SmartHome', to: 'GridConnection', type: 'has' },
  { from: 'SmartHome', to: 'HourlySnapshot', type: 'has' },
  { from: 'SmartHome', to: 'BatteryBank', type: 'has' },
  { from: 'SmartHome', to: 'Appliance', type: 'has' },
];

export const TESTS = [
  'testOverloadExceptionMessageAndExcessLoad',
  'testBatteryDepletedExceptionMessageAndCheckedBehavior',
  'testPolymorphismAndAutoDisconnectedBehavior',
  'testComparableAndEcoModeShedsHeaviestNonCritical',
  'testCloneablePerformsDeepCopyOfDate',
  'testSolarPanelDayNightMathAndValidation',
  'testBatteryBankReserveProtectionEmergencyAndValidation',
  'testGridConnectionDrawPowerAndOverloadException',
  'testTwentyFourHourSimulationTracksSolarSavingsAndCo2',
  'testToggleApplianceThrowsOverloadException',
  'testNightBlackoutLoadSheddingAndBatteryDepletion',
  'testSaveAndLoadStateRoundTrip',
  'testLoadStateRejectsCorruptedHeaderWithoutMutatingHome',
  'testLoadStateRejectsOutOfRangeValuesWithoutMutatingHome',
  'testDefaultHomeDataFileLoadsCleanly',
  'testExportSdgReportIncludesMetricsAndSkipsAutoDisconnected',
];

// SmartHome.createDefaultHome() — all six are turned on by addOn()
export const DEFAULT_HOME = [
  { name: 'Refrigerator', kw: 0.25, critical: true },
  { name: 'Wi-Fi Router & Security', kw: 0.1, critical: true },
  { name: 'Essential Lighting', kw: 0.2, critical: true },
  { name: 'Air Conditioner', kw: 1.8, critical: false },
  { name: 'Washing Machine', kw: 1.2, critical: false },
  { name: 'Water Heater', kw: 2.0, critical: false },
];
