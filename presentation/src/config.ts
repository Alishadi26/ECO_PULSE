// ─────────────────────────────────────────────────────────────
//  EDIT THIS FILE to fill in the placeholders before the defense.
// ─────────────────────────────────────────────────────────────

export const COURSE_NAME = 'CCS2303 · Object-Oriented Programming';
export const PROFESSOR_NAME = 'Dr. Faheema Maghraby';
export const UNIVERSITY = 'Arab Academy for Science, Technology & Maritime Transport (AASTMT)';
export const SEMESTER = 'Fall 2026';

/** Launches the standalone EcoPulse 3D Windows Desktop App via the ecopulse:// protocol. */
export const LIVE_DEMO_URL = 'ecopulse://launch';
export const LIVE_DEMO_FALLBACK_URL = 'http://localhost:5173';

/** Put the logo file at presentation/public/aast-logo.png */
export const LOGO_SRC = '/aast-logo.png';

/** Names and handles come from `git log --all`. Fix spelling if needed. */
export const TEAM = [
  {
    member: 'Member 1',
    name: 'Ali Shadi',
    handle: 'Alishadi26',
    branch: 'alis-appliance-lab',
    color: '#ffc83d',
    role: 'Device & appliance hierarchy',
    built: ['EnergyDevice (abstract)', 'Appliance (abstract)', 'CriticalAppliance', 'NonCriticalAppliance', 'PowerConsumer'],
  },
  {
    member: 'Member 2',
    name: 'Adham Aamer',
    handle: 'Adhm-Aamer',
    branch: 'Aamer_branch',
    color: '#3ddc84',
    role: 'Energy sources',
    built: ['SolarPanel', 'BatteryBank', 'GridConnection', 'PowerProducer', 'Weather'],
  },
  {
    member: 'Member 3',
    name: 'Youssef Sherif',
    handle: 'yousseffozdok',
    branch: 'fozdoksbranch',
    color: '#38bdf8',
    role: 'Simulation engine & console app',
    built: ['SmartHome', 'HourlySnapshot', 'Launcher', 'MainApp (12-option menu)', 'pom.xml (Maven, JUnit 5)'],
  },
  {
    member: 'Member 4',
    name: 'Ahmed Antar',
    handle: 'ahmedantarAi',
    branch: 'ahmed-antar',
    color: '#c084fc',
    role: 'Exceptions, file I/O, tests & 3D GUI',
    built: ['OverloadException', 'BatteryDepletedException', 'HomeFileManager', 'SmartHomeTest (16 tests)', 'WebBridgeServer + gui-3d'],
  },
] as const;
