import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Villa } from '../villa/Villa';
import { showBlackoutStep, useEnergyStore } from '../villa/store/useEnergyStore';
import { useFrame } from '@react-three/fiber';
import { Line } from '@react-three/drei';
import * as THREE from 'three';
import {
  C,
  FlowParticles,
  Floor,
  Float,
  GlowBox,
  Label,
  SolarPanelModel,
  Spin,
  type V3,
} from './common';
import { setStore, useStore } from '../store';
import { DEFAULT_HOME, TESTS } from '../data';
import { SystemScene, type SceneProps } from './scenesA';

/* ───────────── 8. Abstraction & interfaces ───────────── */
function Plug({ from, to, phase, children }: { from: V3; to: V3; phase: number; children: ReactNode }) {
  const ref = useRef<THREE.Group>(null);
  useFrame(({ clock }) => {
    if (!ref.current) return;
    const k = (Math.sin(clock.elapsedTime * 1.1 + phase) + 1) / 2; // 0..1
    const e = k * k * (3 - 2 * k);
    ref.current.position.set(
      THREE.MathUtils.lerp(from[0], to[0], e),
      THREE.MathUtils.lerp(from[1], to[1], e),
      THREE.MathUtils.lerp(from[2], to[2], e),
    );
  });
  return <group ref={ref}>{children}</group>;
}

export function AbstractionScene({ active }: SceneProps) {
  return (
    <group position={[0, -0.2, 0]}>
      <Floor y={-2.4} size={14} />
      {/* abstract class = a ghost you cannot build */}
      <Float amp={0.12} speed={0.7}>
        <group position={[0, 2.3, 0]}>
          <GlowBox size={[3.2, 1, 1]} color={C.blue} wire opacity={0.8} />
          <Label show={active} position={[0, 0, 0.6]} color={C.blue}>
            <i>«abstract» EnergyDevice</i>
          </Label>
          <Label show={active} position={[0, -0.85, 0.6]} color={C.red} size="sm">
            new EnergyDevice() → compile error
          </Label>
        </group>
      </Float>

      {/* PowerConsumer socket */}
      <group position={[-2.4, -0.8, 0]}>
        <mesh rotation={[0, Math.PI / 2, 0]}>
          <torusGeometry args={[0.75, 0.08, 12, 48]} />
          <meshStandardMaterial color={C.blue} emissive={C.blue} emissiveIntensity={0.9} />
        </mesh>
        <Label show={active} position={[0, -1.25, 0]} color={C.blue} size="sm">
          «interface» PowerConsumer
        </Label>
      </group>
      <Plug from={[-4.4, -0.8, 0]} to={[-2.4, -0.8, 0]} phase={0}>
        <GlowBox size={[0.8, 0.8, 0.8]} color={C.solar} />
        <Label show={active} position={[0, 0.9, 0]} color={C.solar} size="sm">Appliance</Label>
      </Plug>

      {/* PowerProducer socket */}
      <group position={[2.4, -0.8, 0]}>
        <mesh rotation={[0, Math.PI / 2, 0]}>
          <torusGeometry args={[0.75, 0.08, 12, 48]} />
          <meshStandardMaterial color={C.solar} emissive={C.solar} emissiveIntensity={0.9} />
        </mesh>
        <Label show={active} position={[0, -1.25, 0]} color={C.solar} size="sm">
          «interface» PowerProducer
        </Label>
      </group>
      <Plug from={[4.6, -0.8, 0]} to={[2.4, -0.8, 0]} phase={Math.PI}>
        <SolarPanelModel rotation={[1.1, 0, 0]} scale={0.5} />
        <Label show={active} position={[0, 0.9, 0]} color={C.green} size="sm">SolarPanel</Label>
      </Plug>

      <Line points={[[-0.6, 1.75, 0], [-2.4, 0, 0]]} color={C.white} lineWidth={1.5} dashed dashSize={0.2} gapSize={0.12} />
      <Line points={[[0.6, 1.75, 0], [2.4, 0, 0]]} color={C.white} lineWidth={1.5} dashed dashSize={0.2} gapSize={0.12} />
    </group>
  );
}

/* ───────────── 9. Extra OOP features ───────────── */
const SORT_VALUES = [
  { kw: 1.5, n: 'AC' },
  { kw: 0.18, n: 'Fridge' },
  { kw: 2.0, n: 'Heater' },
  { kw: 0.5, n: 'Washer' },
  { kw: 1.2, n: 'Microwave' },
];

function SortingBars({ active }: SceneProps) {
  const [sorted, setSorted] = useState(false);
  const timer = useRef(0);
  const refs = useRef<(THREE.Group | null)[]>([]);
  const order = [...SORT_VALUES].map((v, i) => ({ ...v, i })).sort((a, b) => a.kw - b.kw).map((v) => v.i);
  useFrame((_, dt) => {
    timer.current += dt;
    if (timer.current > 2.6) {
      timer.current = 0;
      setSorted((s) => !s);
    }
    refs.current.forEach((g, i) => {
      if (!g) return;
      const slot = sorted ? order.indexOf(i) : i;
      const x = -1.1 + slot * 0.55;
      g.position.x = THREE.MathUtils.damp(g.position.x, x, 5, dt);
    });
  });
  return (
    <group>
      {SORT_VALUES.map((v, i) => (
        <group key={v.n} ref={(g) => (refs.current[i] = g)} position={[-1.1 + i * 0.55, 0, 0]}>
          <mesh position={[0, -0.8 + (v.kw * 0.8) / 2, 0]}>
            <boxGeometry args={[0.4, v.kw * 0.8, 0.4]} />
            <meshStandardMaterial color={C.solar} emissive={C.solar} emissiveIntensity={0.5} />
          </mesh>
        </group>
      ))}
      <Label show={active} position={[0, 1.25, 0]} color={C.solar}>
        Comparable · compareTo() {sorted ? '→ sorted ✓' : ''}
      </Label>
    </group>
  );
}

function CloneDemo({ active }: SceneProps) {
  const copy = useRef<THREE.Group>(null);
  useFrame(({ clock }) => {
    if (!copy.current) return;
    const k = (Math.sin(clock.elapsedTime * 1.2) + 1) / 2;
    copy.current.position.x = -0.5 + k * 1.3;
    copy.current.rotation.y = k * Math.PI * 0.5;
  });
  return (
    <group>
      <group position={[-0.5, 0, 0]}>
        <GlowBox size={[0.9, 0.9, 0.9]} color={C.green} />
      </group>
      <group ref={copy}>
        <GlowBox size={[0.9, 0.9, 0.9]} color={C.green} opacity={0.45} wire />
      </group>
      <Label show={active} position={[0, 1.25, 0]} color={C.green}>
        Cloneable · clone() deep-copies Date
      </Label>
    </group>
  );
}

function EqualsDemo({ active }: SceneProps) {
  const a = useRef<THREE.Group>(null);
  const b = useRef<THREE.Group>(null);
  const [same, setSame] = useState(false);
  useFrame(({ clock }) => {
    const k = (Math.sin(clock.elapsedTime * 1.0) + 1) / 2;
    if (a.current) a.current.position.x = -1 + k * 0.85;
    if (b.current) b.current.position.x = 1 - k * 0.85;
    const s = k > 0.92;
    if (s !== same) setSame(s);
  });
  return (
    <group>
      <group ref={a}>
        <GlowBox size={[0.8, 0.8, 0.8]} color={C.blue} opacity={0.6} />
      </group>
      <group ref={b}>
        <GlowBox size={[0.8, 0.8, 0.8]} color={C.blue} opacity={0.6} />
      </group>
      <Label show={active} position={[0, -0.85, 0.3]} color={C.blue} size="sm">
        id = "CRIT-1" {same ? '→ equals() true' : ''}
      </Label>
      <Label show={active} position={[0, 1.25, 0]} color={C.blue}>
        equals() / hashCode() by id
      </Label>
    </group>
  );
}

function ExceptionDemo({ active }: SceneProps) {
  const ref = useRef<THREE.Mesh>(null);
  useFrame(({ clock }) => {
    if (!ref.current) return;
    const s = 1 + Math.max(0, Math.sin(clock.elapsedTime * 3)) * 0.2;
    ref.current.scale.setScalar(s);
    ref.current.rotation.y += 0.01;
  });
  return (
    <group>
      <mesh ref={ref}>
        <octahedronGeometry args={[0.65, 0]} />
        <meshStandardMaterial color={C.red} emissive={C.red} emissiveIntensity={0.9} flatShading />
      </mesh>
      <pointLight color={C.red} intensity={4} distance={3} />
      <Label show={active} position={[0, 1.25, 0]} color={C.red}>
        Custom checked exceptions
      </Label>
      <Label show={active} position={[0, -1.05, 0.3]} color={C.red} size="sm">
        OverloadException · BatteryDepletedException
      </Label>
    </group>
  );
}

export function ExtrasScene({ active }: SceneProps) {
  return (
    <group>
      <group position={[-2.7, 1.5, 0]}>
        <SortingBars active={active} />
      </group>
      <group position={[2.7, 1.5, 0]}>
        <CloneDemo active={active} />
      </group>
      <group position={[-2.7, -1.9, 0]}>
        <EqualsDemo active={active} />
      </group>
      <group position={[2.7, -1.9, 0]}>
        <ExceptionDemo active={active} />
      </group>
    </group>
  );
}

/* ───────────── 10. Blackout load shedding ───────────── */
// Real scenario: SmartHome.createDefaultHome() at hour 0 (night), battery 80% of 8 kWh.
// Off-grid limit = solar 0 kW + battery.getDeliverableKwh(true) = min(3.0, 6.4*0.95) = 3.0 kW
// shedExcessLoads(): non-critical sorted Collections.reverseOrder() → Water Heater 2.0, AC 1.8, ...
export const BLACKOUT_STEPS = [
  { dur: 3.2, load: 5.55 },
  { dur: 2.8, load: 5.55 },
  { dur: 2.6, load: 3.55 },
  { dur: 2.6, load: 1.75 },
  { dur: 4.0, load: 1.75 },
];

export function BlackoutScene({ active }: SceneProps) {
  const step = useStore((s) => s.blackoutStep);
  const t = useRef(0);
  useEffect(() => {
    if (active) {
      t.current = 0;
      setStore({ blackoutStep: 0 });
    }
  }, [active]);
  useEffect(() => {
    showBlackoutStep(active ? step : 0);
    useEnergyStore.setState({ cutaway: true });
  }, [active, step]);
  useFrame((_, dt) => {
    if (!active) return;
    t.current += dt;
    const total = BLACKOUT_STEPS.reduce((s, x) => s + x.dur, 0);
    const tt = t.current % total;
    let acc = 0;
    let st = 0;
    for (let i = 0; i < BLACKOUT_STEPS.length; i++) {
      acc += BLACKOUT_STEPS[i].dur;
      if (tt < acc) {
        st = i;
        break;
      }
    }
    if (st !== step) setStore({ blackoutStep: st });
  });

  const blackout = step >= 1;
  const isShed = (name: string) => (name === 'Water Heater' && step >= 2) || (name === 'Air Conditioner' && step >= 3);
  const load = BLACKOUT_STEPS[step].load;

  return (
    <group position={[0, -1.4, 0]} scale={0.46}>
      <Villa night />
      <Label show={active} position={[-0.5, 8.4, -3]} color={blackout ? C.red : C.blue} size="lg">
        <div className="bo-board">
          <div className="bo-head">
            {blackout ? 'BLACKOUT · grid offline' : 'Grid online'} · load {load.toFixed(2)} kW{blackout ? ' · limit 3.00 kW' : ''}
          </div>
          <div className="bo-chips">
            {DEFAULT_HOME.map((a) => {
              const on = !isShed(a.name);
              const col = on ? (a.critical ? C.green : C.solar) : C.red;
              return (
                <span key={a.name} className={on ? 'bo-chip' : 'bo-chip off'} style={{ color: col, borderColor: col }}>
                  {a.name.replace(' & Security', '')} {a.kw.toFixed(2)} kW{on ? '' : ' ✗'}
                </span>
              );
            })}
          </div>
        </div>
      </Label>
    </group>
  );
}

/* ───────────── 11. File I/O ───────────── */
export function FileIOScene({ active }: SceneProps) {
  return (
    <group>
      <Float amp={0.1}>
        <group position={[-3.2, 0, 0]}>
          <Spin speed={0.35}>
            <GlowBox size={[1.6, 1.6, 1.6]} color={C.purple} opacity={0.7} />
          </Spin>
          <Label show={active} position={[0, -1.5, 0]} color={C.purple}>SmartHome</Label>
        </group>
      </Float>
      <group position={[2.6, 0, 0]} rotation={[0, -0.25, 0]}>
        <mesh>
          <boxGeometry args={[2.4, 3.2, 0.08]} />
          <meshStandardMaterial color="#101a30" emissive="#1a2a50" emissiveIntensity={0.5} />
        </mesh>
        <mesh position={[0, 1.25, 0.05]}>
          <boxGeometry args={[1.9, 0.12, 0.01]} />
          <meshBasicMaterial color={C.solar} />
        </mesh>
        {Array.from({ length: 9 }, (_, i) => (
          <mesh key={i} position={[-0.15 + ((i * 37) % 5) * 0.06 - 0.1, 0.9 - i * 0.24, 0.05]}>
            <boxGeometry args={[1.5 - ((i * 13) % 4) * 0.15, 0.06, 0.01]} />
            <meshBasicMaterial color={i >= 6 ? C.green : C.blue} transparent opacity={0.8} />
          </mesh>
        ))}
        <Label show={active} position={[0, 1.95, 0]} color={C.solar} size="sm">home_data.txt</Label>
        <Label show={active} position={[0, -2.05, 0]} color={C.steel} size="sm"># SMART-HOME-SAVE-V1</Label>
      </group>
      <FlowParticles points={[[-2.3, 0.7, 0], [-0.4, 2.2, 0.4], [1.4, 0.9, 0.2]]} color={C.solar} count={10} speed={0.35} />
      <FlowParticles points={[[1.4, -0.9, 0.2], [-0.4, -2.2, 0.4], [-2.3, -0.7, 0]]} color={C.blue} count={10} speed={0.35} />
      <Label show={active} position={[-0.4, 2.55, 0.4]} color={C.solar} size="sm">saveState() · PrintWriter</Label>
      <Label show={active} position={[-0.4, -2.55, 0.4]} color={C.blue} size="sm">loadState() · Scanner</Label>
    </group>
  );
}

/* ───────────── 12. Testing ───────────── */
export function TestingScene({ active }: SceneProps) {
  const [lit, setLit] = useState(0);
  const t = useRef(0);
  useFrame((_, dt) => {
    if (!active) return;
    t.current += dt;
    const n = Math.min(TESTS.length, Math.floor(t.current / 0.28));
    if (t.current > TESTS.length * 0.28 + 3) t.current = 0;
    if (n !== lit) setLit(n);
  });
  return (
    <group>
      {TESTS.map((name, i) => {
        const x = (i % 4) * 1.35 - 2.025;
        const y = 1.9 - Math.floor(i / 4) * 1.35;
        const on = i < lit;
        return (
          <Float key={name} amp={0.05} speed={1.2}>
            <group position={[x, y, 0]}>
              <mesh>
                <boxGeometry args={[1, 1, 1]} />
                <meshStandardMaterial
                  color={on ? C.green : '#2a3550'}
                  emissive={on ? C.green : '#000000'}
                  emissiveIntensity={on ? 0.8 : 0}
                  transparent
                  opacity={on ? 0.9 : 0.5}
                />
              </mesh>
              <lineSegments>
                <edgesGeometry args={[new THREE.BoxGeometry(1, 1, 1)]} />
                <lineBasicMaterial color={on ? '#b6ffd2' : '#4a5a80'} />
              </lineSegments>
            </group>
          </Float>
        );
      })}
      <Label show={active} position={[0, -3.4, 0]} color={C.green} size="lg">
        @Test × {lit} / {TESTS.length}
      </Label>
    </group>
  );
}

/* ───────────── 13. Live demo ───────────── */
export function DemoScene() {
  return (
    <group>
      <Spin speed={0.18}>
        <SystemScene active={false} labels={false} />
      </Spin>
    </group>
  );
}

/* ───────────── 14. Team ───────────── */
export function TeamScene({ active, team }: SceneProps & { team: readonly { member: string; name: string; color: string }[] }) {
  return (
    <group position={[0, -0.6, 0]}>
      <Floor y={-1.6} size={14} />
      {team.map((m, i) => {
        const x = -3.3 + i * 2.2;
        return (
          <group key={m.member} position={[x, 0, Math.abs(i - 1.5) * -0.6]} scale={0.8}>
            <mesh position={[0, -1.1, 0]}>
              <cylinderGeometry args={[0.9, 1.05, 1, 6]} />
              <meshStandardMaterial color="#1a2540" emissive={m.color} emissiveIntensity={0.15} flatShading />
            </mesh>
            <Float amp={0.2} speed={1 + i * 0.15}>
              <Spin speed={0.6 + i * 0.1}>
                <mesh position={[0, 0.6, 0]}>
                  <octahedronGeometry args={[0.7, 0]} />
                  <meshStandardMaterial color={m.color} emissive={m.color} emissiveIntensity={0.9} flatShading />
                </mesh>
              </Spin>
            </Float>
            <pointLight position={[0, 0.6, 0.8]} color={m.color} intensity={3} distance={3} />
            <Label show={active} position={[0, 1.75, 0]} color={m.color} size="sm">
              {m.member}
            </Label>
          </group>
        );
      })}
    </group>
  );
}
