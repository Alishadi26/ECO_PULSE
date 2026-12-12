import type { ComponentType } from 'react';
import { Code } from './ui/Code';
import { Logo } from './ui/Logo';
import { useStore } from './store';
import { COURSE_NAME, LIVE_DEMO_FALLBACK_URL, LIVE_DEMO_URL, PROFESSOR_NAME, SEMESTER, TEAM, UNIVERSITY } from './config';
import { TESTS, UML_NODES } from './data';
import {
  EncapsulationScene,
  HeroVillaScene,
  InheritanceScene,
  PolymorphismScene,
  SolarCurveScene,
  SystemScene,
  UmlScene,
  type SceneProps,
} from './scene/scenesA';
import { AbstractionScene, BlackoutScene, DemoScene, ExtrasScene, FileIOScene, TeamScene, TestingScene } from './scene/scenesB';

export const STATION_GAP = 45;

export type Slide = {
  id: string;
  kicker: string;
  title: string;
  Body: ComponentType;
  Scene: ComponentType<SceneProps>;
  cam?: [number, number, number];
  look?: [number, number, number];
  shift?: number;
  panel?: 'normal' | 'narrow' | 'wide';
  hideCornerLogo?: boolean;
};

/* ───────────── Slide bodies ───────────── */

function TitleBody() {
  return (
    <div className="title-body">
      <Logo size="xl" />
      <p className="uni">{UNIVERSITY}</p>
      <h1 className="hero">
        Eco<span className="grad">Pulse</span>
      </h1>
      <p className="hero-sub">Smart Home Energy &amp; Solar Manager · Java OOP</p>
      <div className="meta">
        <div>
          <span>Course</span>
          {COURSE_NAME} · {SEMESTER}
        </div>
        <div>
          <span>Supervised by</span>
          {PROFESSOR_NAME}
        </div>
        <div>
          <span>Team</span>
          {TEAM.map((m) => m.name).join(' · ')}
        </div>
      </div>
    </div>
  );
}

function ProblemBody() {
  const stats = [
    ['4.00 kW', 'solar max capacity', 'solar'],
    ['3.40 kW', 'solar output at 12:00, sunny', 'solar'],
    ['8.00 kWh', 'battery · 80% charged', 'green'],
    ['40%', 'battery reserve limit', 'green'],
    ['2.00 EGP', 'grid price per kWh', 'blue'],
    ['0.50 kg', 'CO₂ per grid kWh', 'blue'],
  ];
  return (
    <>
      <ul className="bullets">
        <li>Homes pay the grid for every kWh, while the sun on the roof goes unused.</li>
        <li>In a blackout everything goes dark, even the fridge and the lights.</li>
        <li>
          <b className="c-green">UN SDG 7:</b> affordable, reliable, sustainable and modern energy for all.
        </li>
      </ul>
      <p className="src">Our simulated home · from sdg7-energy-report.txt</p>
      <div className="stats">
        {stats.map(([v, l, c]) => (
          <div key={l} className={`stat c-${c}`}>
            <b>{v}</b>
            <span>{l}</span>
          </div>
        ))}
      </div>
    </>
  );
}

function OverviewBody() {
  return (
    <>
      <div className="chips">
        <span className="chip c-solar">SolarPanel produces</span>
        <span className="chip c-green">BatteryBank stores</span>
        <span className="chip c-blue">GridConnection imports</span>
        <span className="chip c-white">Appliances consume</span>
      </div>
      <p className="lead">
        Each hour, <code>SmartHome.simulateHour()</code> sends energy in this order:
      </p>
      <ol className="steps">
        <li><b className="c-solar">Solar → home</b> first</li>
        <li><b className="c-solar">Extra solar → battery</b> (max 2.0 kW charge rate)</li>
        <li><b className="c-green">Battery → home</b>, but only above the 40% reserve</li>
        <li><b className="c-blue">Grid → home</b> for the rest (8.0 kW meter limit)</li>
      </ol>
      <p className="small">
        Every hour is saved as an <code>HourlySnapshot</code>. You can run it from the console (<code>MainApp</code>, 12 menu options) or
        from the EcoPulse 3D GUI through <code>WebBridgeServer</code>.
      </p>
    </>
  );
}

function UmlBody() {
  const sel = useStore((s) => s.umlSelected);
  const node = UML_NODES.find((n) => n.id === sel) ?? UML_NODES[0];
  return (
    <>
      <p className="lead">12 classes in <code>com.smarthome.model</code>. <b className="c-solar">Click a box</b> to see the class.</p>
      <div className="legend">
        <span><i className="ln solid" /> extends</span>
        <span><i className="ln dash-y" /> implements</span>
        <span><i className="ln dash-g" /> has / uses</span>
      </div>
      <div className="uml-card" style={{ borderColor: node.color }}>
        <div className="uml-card-kind" style={{ color: node.color }}>{node.kind}</div>
        <pre className="uml-card-head">{node.header}</pre>
        <ul>
          {node.members.map((m) => (
            <li key={m}>{m}</li>
          ))}
        </ul>
        <p>{node.note}</p>
      </div>
    </>
  );
}

function EncapsulationBody() {
  return (
    <>
      <p className="lead">Every field is <code>private</code>. The only way in is a method that checks the value first.</p>
      <Code
        file="Appliance.java"
        mark={[4, 9]}
        src={`
private double ratedPowerKw;

public void setRatedPowerKw(double ratedPowerKw) {
    validateRatedPower(ratedPowerKw);
    this.ratedPowerKw = ratedPowerKw;
}

private void validateRatedPower(double powerKw) {
    if (Double.isNaN(powerKw) || powerKw <= 0 || powerKw > MAX_RATED_POWER_KW) {
        throw new IllegalArgumentException(...);
    }
}`}
      />
      <ul className="bullets small">
        <li><code>getDateAdded()</code> returns <code>new Date(dateAdded.getTime())</code>, a copy, so no one can change our date from outside.</li>
        <li>SolarPanel, BatteryBank and GridConnection check every value the same way.</li>
      </ul>
    </>
  );
}

function InheritanceBody() {
  return (
    <>
      <p className="lead">We write shared code once in the parent and every child reuses it.</p>
      <Code
        file="Appliance.java · CriticalAppliance.java"
        mark={[1, 5, 11]}
        src={`
public abstract class Appliance extends EnergyDevice
        implements PowerConsumer, Comparable<Appliance>, Cloneable {

    public Appliance(String id, String name, double ratedPowerKw) {
        super(id, name);
        setRatedPowerKw(ratedPowerKw);
    }
}

public class CriticalAppliance extends Appliance {
    @Override
    public boolean isCritical() {
        return true;
    }
}`}
      />
      <ul className="bullets small">
        <li><b className="c-blue">EnergyDevice</b> gives id, name, active, turnOn(), turnOff() to Appliance, SolarPanel and BatteryBank.</li>
        <li>The two appliance subclasses only override <code>isCritical()</code>. <code>super(...)</code> chains the constructors.</li>
      </ul>
    </>
  );
}

function PolymorphismBody() {
  return (
    <>
      <p className="lead">
        One <code>ArrayList&lt;Appliance&gt;</code> holds different object types. Java calls the right method for each one at runtime.
      </p>
      <Code
        file="SmartHome.java"
        mark={[4, 11]}
        src={`
public double getTotalLoadKw() {
    double total = 0.0;
    for (Appliance a : appliances) {
        total += a.consumePowerKw();
    }
    return total;
}

for (Appliance a : appliances) {          // in shedExcessLoads()
    if (a.isActive() && !a.isAutoDisconnected()) {
        if (a.isCritical()) critical.add(a);
        else nonCritical.add(a);
    }
}`}
      />
      <ul className="bullets small">
        <li><code>consumePowerKw()</code> returns 0 when an appliance is off or auto-disconnected.</li>
        <li>With home_data.txt the total is <b className="c-blue">1.95 kW</b>, the value checked in <code>testDefaultHomeDataFileLoadsCleanly</code>.</li>
      </ul>
    </>
  );
}

function AbstractionBody() {
  return (
    <>
      <p className="lead">We say <b>what</b> a thing can do and hide <b>how</b> it does it.</p>
      <Code
        file="EnergyDevice.java · PowerConsumer.java · PowerProducer.java"
        mark={[2, 6, 10]}
        src={`
public abstract class EnergyDevice {
    public abstract double getCurrentPowerKw();
}

public interface PowerConsumer {
    double consumePowerKw();
}

public interface PowerProducer {
    double generatePowerKw(int hour, String weather);
}

public class SolarPanel extends EnergyDevice implements PowerProducer { ... }`}
      />
      <ul className="bullets small">
        <li><code>EnergyDevice</code> and <code>Appliance</code> are abstract, so <code>new EnergyDevice()</code> will not compile.</li>
        <li>Interfaces are contracts. An Appliance <i>consumes</i> power and a SolarPanel <i>produces</i> it.</li>
        <li><code>Weather</code> is a <code>final</code> utility class with a private constructor.</li>
      </ul>
    </>
  );
}

function ExtrasBody() {
  const cards = [
    ['Comparable', 'compareTo() sorts appliances by ratedPowerKw. applyEcoMode() and blackout shedding use it.', 'solar'],
    ['Cloneable', 'clone() copies an appliance and gives it its own Date. cloneAppliance() names it "-COPY1".', 'green'],
    ['equals / hashCode', 'Two devices are equal when their id is equal. hashCode() = Objects.hash(id).', 'blue'],
    ['Custom exceptions', 'OverloadException (keeps excessLoadKw) and BatteryDepletedException are checked exceptions.', 'red'],
  ];
  return (
    <>
      <div className="cards4">
        {cards.map(([t, d, c]) => (
          <div key={t} className={`card4 c-${c}`}>
            <b>{t}</b>
            <span>{d}</span>
          </div>
        ))}
      </div>
      <Code
        file="Appliance.java · OverloadException.java"
        src={`
public int compareTo(Appliance other) {
    return Double.compare(this.ratedPowerKw, other.ratedPowerKw);
}

public class OverloadException extends Exception {
    private final double excessLoadKw;
}`}
      />
    </>
  );
}

function BlackoutBody() {
  const step = useStore((s) => s.blackoutStep);
  const steps = [
    <>Grid online. All 6 appliances of <code>createDefaultHome()</code> are on: <b>5.55 kW</b>.</>,
    <><code>triggerBlackout(true)</code> at 00:00. Limit = 0 kW solar + 3.00 kW battery = <b>3.00 kW</b>.</>,
    <>Non-critical appliances are sorted biggest first. <b className="c-red">Water Heater 2.0 kW</b> is shed → 3.55 kW.</>,
    <>Still over the limit, so <b className="c-red">Air Conditioner 1.8 kW</b> is shed → 1.75 kW. It fits now ✓</>,
    <><b className="c-green">Critical appliances stay on.</b> The washing machine fits too. Status: "Load Shedding".</>,
  ];
  return (
    <>
      <ol className="timeline">
        {steps.map((s, i) => (
          <li key={i} className={i === step ? 'now' : i < step ? 'done' : ''}>
            {s}
          </li>
        ))}
      </ol>
      <Code
        file="SmartHome.shedExcessLoads()"
        src={`
Collections.sort(nonCritical, Collections.reverseOrder());
for (Appliance a : nonCritical) {
    if (currentLoad <= offGridLimitKw + EPSILON) break;
    a.setAutoDisconnected(true);
    currentLoad -= a.getRatedPowerKw();
}`}
      />
    </>
  );
}

function FileIOBody() {
  return (
    <>
      <ul className="bullets small">
        <li><code>HomeFileManager.saveState()</code> writes the whole home to <b>home_data.txt</b>: settings, clock, energy totals and one line per appliance.</li>
        <li><code>loadState()</code> checks the header and every value. A bad file throws <code>IOException</code> and the home is not changed.</li>
        <li><code>exportSdgReport()</code> writes <b>sdg7-energy-report.txt</b>.</li>
      </ul>
      <Code
        file="HomeFileManager.java"
        mark={[2]}
        src={`
public static void saveState(SmartHome home, File file) throws IOException {
    try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
        out.println(SAVE_HEADER);   // "# SMART-HOME-SAVE-V1"
        ...
}`}
      />
      <pre className="filebox">{`# SMART-HOME-SAVE-V1
SOLAR_MAX_CAPACITY_KW=4.0
BATTERY_RESERVE_PERCENT=40.0
WEATHER=SUNNY
APPLIANCE|CRITICAL|CRIT-1|Refrigerator|0.18|true|false
APPLIANCE|NON_CRITICAL|NONCRIT-2|Air Conditioner|1.5|true|false`}</pre>
    </>
  );
}

function TestingBody() {
  return (
    <>
      <p className="lead">
        <b className="c-green">16 JUnit 5 tests</b> in <code>SmartHomeTest</code>. Run them with <code>mvn clean test</code>.
      </p>
      <ul className="testlist">
        {TESTS.map((t) => (
          <li key={t}>{t.replace(/^test/, '')}</li>
        ))}
      </ul>
      <p className="small">
        <code>assertThrows</code> checks the exceptions and <code>@TempDir</code> gives the file tests a safe temporary folder.
      </p>
    </>
  );
}

function DemoBody() {
  return (
    <>
      <a className="demo-btn" href={LIVE_DEMO_URL} target="_blank" rel="noreferrer">
        <span className="play">▶</span> Open EcoPulse 3D
      </a>
      <p className="small">
        Not loading? Try <a href={LIVE_DEMO_FALLBACK_URL} target="_blank" rel="noreferrer">{LIVE_DEMO_FALLBACK_URL}</a>
      </p>
      <p className="lead">
        Start it first by double-clicking <code>run-3d.bat</code> (Windows). It starts <code>WebBridgeServer</code> on port 8080 and the 3D app on
        port 5173.
      </p>
      <ul className="bullets small">
        <li>Turn appliances on and off, and change the weather</li>
        <li>Simulate one hour or a full day, then start a blackout</li>
        <li>Eco mode, save/load and the SDG 7 report</li>
      </ul>
    </>
  );
}

function TeamBody() {
  return (
    <div className="team">
      {TEAM.map((m) => (
        <div key={m.member} className="member" style={{ borderColor: m.color }}>
          <div className="member-head" style={{ color: m.color }}>
            {m.member} · {m.role}
          </div>
          <b>{m.name}</b>
          <span className="handle">
            @{m.handle} · {m.branch}
          </span>
          <p>{m.built.join(' · ')}</p>
        </div>
      ))}
    </div>
  );
}

function ThanksBody() {
  return (
    <div className="title-body">
      <Logo size="xl" />
      <h1 className="hero">
        Thank <span className="grad">you</span>
      </h1>
      <p className="hero-sub">Questions?</p>
      <div className="meta">
        <div>
          <span>Team</span>
          {TEAM.map((m) => m.name).join(' · ')}
        </div>
        <div>
          <span>Code</span>
          github.com/Alishadi26/ECO_PULSE
        </div>
      </div>
    </div>
  );
}

const TeamScene3D = ({ active }: SceneProps) => <TeamScene active={active} team={TEAM} />;

/* ───────────── The deck ───────────── */
export const SLIDES: Slide[] = [
  { id: 'title', kicker: '', title: '', Body: TitleBody, Scene: HeroVillaScene, cam: [0, 3.4, 12.5], look: [0, 0.2, 0], shift: 4.4, hideCornerLogo: true },
  { id: 'problem', kicker: 'The problem · UN SDG 7', title: 'Clean energy that is affordable and reliable', Body: ProblemBody, Scene: SolarCurveScene, cam: [0, 0.8, 12.5], shift: 4.4 },
  { id: 'overview', kicker: 'System overview', title: 'How EcoPulse works', Body: OverviewBody, Scene: SystemScene, cam: [7.2, 6.6, 12.8], look: [0.4, -0.5, 0], shift: 5.6 },
  { id: 'uml', kicker: 'Design', title: 'Class hierarchy', Body: UmlBody, Scene: UmlScene, cam: [0, 0.2, 18], look: [0.2, 0, 0], shift: 5.4, panel: 'narrow' },
  { id: 'encapsulation', kicker: 'OOP pillar 1', title: 'Encapsulation', Body: EncapsulationBody, Scene: EncapsulationScene, cam: [0, 0.6, 12.5], shift: 5.3 },
  { id: 'inheritance', kicker: 'OOP pillar 2', title: 'Inheritance', Body: InheritanceBody, Scene: InheritanceScene, cam: [0, 2.4, 13.5], look: [0, -0.6, 0], shift: 4.9 },
  { id: 'polymorphism', kicker: 'OOP pillar 3', title: 'Polymorphism', Body: PolymorphismBody, Scene: PolymorphismScene, cam: [0, 5, 14.5], look: [0, -0.4, 0], shift: 5 },
  { id: 'abstraction', kicker: 'OOP pillar 4', title: 'Abstraction & interfaces', Body: AbstractionBody, Scene: AbstractionScene, cam: [0, 1, 14], shift: 5.2 },
  { id: 'extras', kicker: 'Beyond the pillars', title: 'More OOP features', Body: ExtrasBody, Scene: ExtrasScene, cam: [0, 0, 13], shift: 4.7 },
  { id: 'blackout', kicker: 'Smart logic', title: 'Blackout load shedding', Body: BlackoutBody, Scene: BlackoutScene, cam: [3, 10, 14], look: [0, 0, 0], shift: 6.3 },
  { id: 'fileio', kicker: 'Persistence', title: 'File I/O & reports', Body: FileIOBody, Scene: FileIOScene, cam: [0, 0.3, 13], shift: 5.1 },
  { id: 'testing', kicker: 'Quality', title: 'Testing', Body: TestingBody, Scene: TestingScene, cam: [0, -0.4, 12.5], look: [0, -0.4, 0], shift: 4.5 },
  { id: 'demo', kicker: 'Live demo', title: 'See it running', Body: DemoBody, Scene: DemoScene, cam: [0, 3, 12], look: [0, 0.4, 0], shift: 4.2 },
  { id: 'team', kicker: 'Who built what', title: 'Team contributions', Body: TeamBody, Scene: TeamScene3D, cam: [0, 1.4, 14], shift: 6.4, panel: 'wide' },
  { id: 'thanks', kicker: '', title: '', Body: ThanksBody, Scene: HeroVillaScene, cam: [0, 3.4, 12.5], look: [0, 0.2, 0], shift: 4.4, hideCornerLogo: true },
];
