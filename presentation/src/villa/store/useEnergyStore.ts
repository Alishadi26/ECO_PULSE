// Stand-in for gui-3d's store: the copied house models read the same fields, but here the
// values come from fixed, real scenarios instead of the Java WebBridgeServer.
import { create } from 'zustand';
import type { ApplianceState, CameraPresetId, EnergyAlert, EnergyState, FlowSnapshot } from '../types/energy';

interface EnergyStore {
  state: EnergyState | null;
  cameraPreset: CameraPresetId;
  cutaway: boolean;
  continuousHour: number;
  hoveredApplianceId: string | null;
  activeAlert: EnergyAlert | null;
  shedFlashIds: string[];
  setHoveredApplianceId: (id: string | null) => void;
  toggleAppliance: (id: string, active: boolean) => Promise<void>;
}

const flow = (f: Partial<FlowSnapshot>): FlowSnapshot => ({
  homeLoadKw: 0,
  solarProducedKw: 0,
  solarToHomeKw: 0,
  solarToBatteryKw: 0,
  batteryToHomeKw: 0,
  gridToHomeKw: 0,
  gridToBatteryKw: 0,
  curtailedSolarKw: 0,
  status: 'Normal',
  statusMessage: '',
  ...f,
});

const app = (id: string, name: string, kw: number, critical: boolean, active: boolean, autoDisconnected = false): ApplianceState => ({
  id,
  name,
  ratedPowerKw: kw,
  critical,
  active,
  autoDisconnected,
});

function baseState(): EnergyState {
  return {
    backendMode: 'standalone',
    dayNumber: 1,
    currentHour: 12,
    totalSimulatedHours: 0,
    weather: 'SUNNY',
    blackoutMode: false,
    status: 'Normal',
    co2FactorKgPerKwh: 0.5,
    solar: { ratedCapacityKw: 4, efficiency: 0.85, active: true, currentOutputKw: 3.4 },
    battery: {
      capacityKwh: 8,
      currentChargeKwh: 6.4,
      socPercent: 80,
      reservePercent: 40,
      maxChargeRateKw: 2,
      maxOutputKw: 3,
      efficiency: 0.95,
      status: 'Idle',
      currentPowerKw: 0,
    },
    grid: { available: true, maxLoadKw: 8, rateEgpPerKwh: 2, currentImportKw: 0, totalGridUsedKwh: 0 },
    flow: flow({}),
    totals: {
      solarProducedKwh: 0, solarToHomeKwh: 0, solarToBatteryKwh: 0, batteryToHomeKwh: 0, gridToHomeKwh: 0,
      gridToBatteryKwh: 0, curtailedSolarKwh: 0, cleanEnergyDeliveredKwh: 0, totalHomeEnergyDeliveredKwh: 0,
      cleanEnergyPercentage: 0, totalGridImportedKwh: 0, gridImportCostEgp: 0, billBeforeSolarEgp: 0,
      totalCostSavedEgp: 0, projectedMonthlySavingsEgp: 0, co2PreventedKg: 0, co2EmittedKg: 0,
    },
    appliances: [],
    eventLog: [],
    alert: null,
    shedApplianceIds: [],
  };
}

export const useEnergyStore = create<EnergyStore>((set) => ({
  state: null,
  cameraPreset: 'overview',
  cutaway: false,
  continuousHour: 12,
  hoveredApplianceId: null,
  activeAlert: null,
  shedFlashIds: [],
  setHoveredApplianceId: (id) => set({ hoveredApplianceId: id }),
  // Clicking an appliance in the house switches it locally (no backend in the slides).
  toggleAppliance: async (id, active) =>
    set((s) =>
      s.state ? { state: { ...s.state, appliances: s.state.appliances.map((a) => (a.id === id ? { ...a, active } : a)) } } : {},
    ),
}));

/* ───────── Real scenarios used by the slides ───────── */

/** home_data.txt / sdg7-energy-report.txt: Day 1, 12:00, sunny, 1.95 kW load, solar 3.40 kW. */
export function showSunnyNoon() {
  const st = baseState();
  st.appliances = [
    app('CRIT-1', 'Refrigerator', 0.18, true, true),
    app('CRIT-2', 'Lighting', 0.15, true, true),
    app('CRIT-3', 'Wi-Fi Router', 0.02, true, true),
    app('NONCRIT-1', 'Television', 0.1, false, true),
    app('NONCRIT-2', 'Air Conditioner', 1.5, false, true),
    app('NONCRIT-3', 'Water Heater', 2.0, false, false),
    app('NONCRIT-4', 'Washing Machine', 0.5, false, false),
    app('NONCRIT-5', 'Microwave', 1.2, false, false),
  ];
  // calculateFlow(): solar 3.40 → home 1.95, surplus 1.45 → battery (below 2.0 kW charge rate)
  st.flow = flow({ homeLoadKw: 1.95, solarProducedKw: 3.4, solarToHomeKw: 1.95, solarToBatteryKw: 1.45 });
  st.battery.status = 'Charging';
  useEnergyStore.setState({ state: st, continuousHour: 12, activeAlert: null, shedFlashIds: [], cutaway: false });
}

/**
 * SmartHome.createDefaultHome() at 00:00, battery 80%. Steps match the blackout slide:
 * 0 grid online · 1 blackout starts · 2 Water Heater shed · 3 Air Conditioner shed · 4 result
 */
export function showBlackoutStep(step: number) {
  const st = baseState();
  st.currentHour = 0;
  st.solar.currentOutputKw = 0;
  const heaterShed = step >= 2;
  const acShed = step >= 3;
  // ids chosen so gui-3d's matchKind() picks the model by name
  st.appliances = [
    app('BO-REF', 'Refrigerator', 0.25, true, true),
    app('BO-WIFI', 'Wi-Fi Router & Security', 0.1, true, true),
    app('BO-LGT', 'Essential Lighting', 0.2, true, true),
    app('BO-AC', 'Air Conditioner', 1.8, false, true, acShed),
    app('BO-WM', 'Washing Machine', 1.2, false, true),
    app('BO-WH', 'Water Heater', 2.0, false, true, heaterShed),
  ];
  const load = step >= 3 ? 1.75 : step >= 2 ? 3.55 : 5.55;
  if (step === 0) {
    // grid online at night: battery gives up to 3.0 kW above the 40% reserve, grid the rest
    st.flow = flow({ homeLoadKw: load, batteryToHomeKw: 3.0, gridToHomeKw: 2.55 });
  } else {
    st.blackoutMode = true;
    st.grid.available = false;
    st.status = step >= 2 ? 'Load Shedding' : 'Blackout Active';
    st.flow = flow({ homeLoadKw: load, batteryToHomeKw: Math.min(3.0, load), status: st.status });
  }
  st.battery.status = 'Discharging';
  useEnergyStore.setState({
    state: st,
    continuousHour: 0,
    activeAlert: step >= 2 && step <= 3 ? { type: 'LOAD_SHEDDING', title: 'Load Shedding', message: '', excessLoadKw: 0 } : step === 1 ? { type: 'BLACKOUT', title: 'Blackout', message: '', excessLoadKw: 0 } : null,
    shedFlashIds: step === 2 ? ['BO-WH'] : step === 3 ? ['BO-AC'] : [],
  });
}
