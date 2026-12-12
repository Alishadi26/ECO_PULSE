import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { Villa } from '../villa/Villa';
import { showSunnyNoon } from '../villa/store/useEnergyStore';
import { useFrame } from '@react-three/fiber';
import { Line } from '@react-three/drei';
import * as THREE from 'three';
import {
  C,
  Floor,
  Float,
  GlowBox,
  Label,
  Spin,
  type V3,
} from './common';
import { setStore, useStore } from '../store';
import { UML_NODES, UML_EDGES } from '../data';

export type SceneProps = { active: boolean };

/* ───────────── 1 & 15. Energy orb ───────────── */
export function EnergyOrb(_props: SceneProps) {
  const core = useRef<THREE.Mesh>(null);
  useFrame(({ clock }) => {
    if (core.current) core.current.scale.setScalar(1 + Math.sin(clock.elapsedTime * 2) * 0.05);
  });
  const rings: { color: string; rot: V3; r: number; speed: number }[] = [
    { color: C.solar, rot: [Math.PI / 2.2, 0, 0], r: 2.6, speed: 0.6 },
    { color: C.green, rot: [Math.PI / 3, Math.PI / 4, 0], r: 3.0, speed: -0.45 },
    { color: C.blue, rot: [-Math.PI / 3, -Math.PI / 5, 0], r: 3.4, speed: 0.35 },
  ];
  return (
    <group>
      <mesh ref={core}>
        <sphereGeometry args={[1.05, 32, 32]} />
        <meshStandardMaterial color={C.solar} emissive={C.solar} emissiveIntensity={1.4} toneMapped={false} />
      </mesh>
      <pointLight color={C.solar} intensity={30} distance={12} />
      <Spin speed={0.15}>
        <mesh>
          <icosahedronGeometry args={[1.8, 1]} />
          <meshBasicMaterial color={C.green} wireframe transparent opacity={0.45} />
        </mesh>
      </Spin>
      {rings.map((r, i) => (
        <group key={i} rotation={r.rot}>
          <Spin speed={r.speed} axis="z">
            <mesh>
              <torusGeometry args={[r.r, 0.02, 8, 96]} />
              <meshBasicMaterial color={r.color} transparent opacity={0.6} />
            </mesh>
            {[0, 1, 2].map((k) => {
              const a = (k / 3) * Math.PI * 2;
              return (
                <mesh key={k} position={[Math.cos(a) * r.r, Math.sin(a) * r.r, 0]}>
                  <sphereGeometry args={[0.12, 12, 12]} />
                  <meshBasicMaterial color={r.color} toneMapped={false} />
                </mesh>
              );
            })}
          </Spin>
        </group>
      ))}
    </group>
  );
}

/* ───────────── 2. Solar output curve (real SolarPanel.previewPowerKw) ───────────── */
// maxCapacityKw * efficiency * weatherMultiplier * sin(PI * (hour-6)/12), 0 outside 6..17
export function solarKw(hour: number, mult = 1) {
  if (hour < 6 || hour >= 18) return 0;
  return 4.0 * 0.85 * mult * Math.sin((Math.PI * (hour - 6)) / 12);
}

export function SolarCurveScene({ active }: SceneProps) {
  const [hour, setHour] = useState(12);
  const t = useRef(12);
  const grow = useRef(0);
  const bars = useRef<(THREE.Mesh | null)[]>([]);
  const sun = useRef<THREE.Group>(null);
  const SCALE = 0.9; // 1 kW -> 0.9 units

  useFrame((_, dt) => {
    grow.current = Math.min(1, grow.current + dt * (active ? 0.8 : 0));
    t.current = (t.current + dt * 1.4) % 24;
    const h = Math.floor(t.current);
    if (h !== hour) setHour(h);
    bars.current.forEach((m, i) => {
      if (!m) return;
      const kw = solarKw(i);
      const hgt = Math.max(0.03, kw * SCALE * grow.current);
      m.scale.y = hgt;
      m.position.y = -2 + hgt / 2;
      const mat = m.material as THREE.MeshStandardMaterial;
      mat.emissiveIntensity = i === h ? 1.6 : 0.35;
    });
    if (sun.current) {
      const ratio = (t.current - 6) / 12;
      const up = ratio >= 0 && ratio <= 1;
      const x = -4.6 + (t.current / 23) * 9.2;
      const y = up ? 1.6 + Math.sin(Math.PI * ratio) * 1.8 : 0.2;
      sun.current.position.set(x, y, -1.5);
      sun.current.scale.setScalar(up ? 1 : 0.45);
    }
  });

  const kwNow = solarKw(hour);
  return (
    <group>
      <Floor y={-2} size={14} />
      <group ref={sun}>
        <mesh>
          <sphereGeometry args={[0.45, 24, 24]} />
          <meshBasicMaterial color={C.solar} toneMapped={false} />
        </mesh>
        <pointLight color={C.solar} intensity={12} distance={8} />
      </group>
      {Array.from({ length: 24 }, (_, i) => (
        <mesh key={i} ref={(m) => (bars.current[i] = m)} position={[-4.6 + i * 0.4, -2, 0]}>
          <boxGeometry args={[0.28, 1, 0.28]} />
          <meshStandardMaterial
            color={solarKw(i) > 0 ? C.solar : C.blue}
            emissive={solarKw(i) > 0 ? C.solar : C.blue}
            emissiveIntensity={0.35}
          />
        </mesh>
      ))}
      <Label show={active} position={[0, -2.6, 0.4]} color={C.steel} size="sm">
        hour 0 → 23 · SolarPanel.previewPowerKw(hour, "SUNNY")
      </Label>
      <Label show={active} position={[-4.6 + hour * 0.4, -1.55 + Math.max(0.05, kwNow * 0.9), 0.3]} color={C.solar}>
        {String(hour).padStart(2, '0')}:00 → {kwNow.toFixed(2)} kW
      </Label>
    </group>
  );
}

/* ───────────── 3. System overview: the real EcoPulse 3D house from gui-3d ───────────── */
export function SystemScene({ active, labels = true }: SceneProps & { labels?: boolean }) {
  useEffect(() => {
    showSunnyNoon();
  }, [active]);
  const show = active && labels;
  return (
    <group position={[0, -1.4, 0]} scale={0.34}>
      <Villa />
      <Label show={show} position={[-0.5, 6.2, 0]} color={C.solar}>SolarPanel · 3.40 kW now</Label>
      <Label show={show} position={[6.6, 3.4, 1.2]} color={C.green}>BatteryBank · 80%</Label>
      <Label show={show} position={[10.2, 7.3, -4.6]} color={C.blue}>GridConnection</Label>
      <Label show={show} position={[0, 0.6, 6.2]} color={C.white}>SmartHome · 1.95 kW load</Label>
    </group>
  );
}

/** Title and thank-you slides: the gui-3d villa at noon, turning slowly. */
export function HeroVillaScene({ active }: SceneProps) {
  useEffect(() => {
    if (active) showSunnyNoon();
  }, [active]);
  return (
    <Spin speed={0.12}>
      <group position={[0, -1.6, 0]} scale={0.36}>
        <Villa />
      </group>
    </Spin>
  );
}

/* ───────────── 4. Interactive 3D UML ───────────── */
function UmlNode({ id, position, color, kind, active }: { id: string; position: V3; color: string; kind: string; active: boolean }) {
  const selected = useStore((s) => s.umlSelected) === id;
  const [hover, setHover] = useState(false);
  const ref = useRef<THREE.Group>(null);
  useFrame((_, dt) => {
    if (!ref.current) return;
    const target = selected ? 1.15 : hover ? 1.08 : 1;
    const s = THREE.MathUtils.damp(ref.current.scale.x, target, 8, dt);
    ref.current.scale.setScalar(s);
  });
  const isInterface = kind === 'interface';
  const isAbstract = kind === 'abstract class';
  return (
    <group
      ref={ref}
      position={position}
      onPointerOver={(e) => {
        e.stopPropagation();
        setHover(true);
        document.body.style.cursor = 'pointer';
      }}
      onPointerOut={() => {
        setHover(false);
        document.body.style.cursor = '';
      }}
      onClick={(e) => {
        e.stopPropagation();
        setStore({ umlSelected: id });
      }}
    >
      <mesh>
        <boxGeometry args={[2.5, 0.72, 0.4]} />
        <meshStandardMaterial
          color={color}
          emissive={color}
          emissiveIntensity={selected ? 0.9 : hover ? 0.6 : 0.25}
          transparent
          opacity={isInterface ? 0.35 : isAbstract ? 0.6 : 0.85}
          wireframe={false}
        />
      </mesh>
      <lineSegments>
        <edgesGeometry args={[new THREE.BoxGeometry(2.5, 0.72, 0.4)]} />
        <lineBasicMaterial color={selected ? '#ffffff' : color} />
      </lineSegments>
      <Label show={active} position={[0, 0, 0.25]} color="#ffffff" size="md">
        <span className="uml-kind">{isInterface ? '«interface»' : isAbstract ? '«abstract»' : kind === 'final class' ? '«final»' : ''}</span>
        <b className={isAbstract ? 'italic' : ''}>{id}</b>
      </Label>
    </group>
  );
}

export function UmlScene({ active }: SceneProps) {
  const byId = useMemo(() => Object.fromEntries(UML_NODES.map((n) => [n.id, n])), []);
  return (
    <group>
      {UML_EDGES.map((e, i) => {
        const a = byId[e.from].pos;
        const b = byId[e.to].pos;
        const color = e.type === 'extends' ? C.white : e.type === 'implements' ? C.solar : C.steel;
        return (
          <Line
            key={i}
            points={
              e.type === 'has'
                ? [[a[0], a[1], a[2] - 0.8], [b[0], b[1], b[2] - 0.8]]
                : [a, [a[0], (a[1] + b[1]) / 2, (a[2] + b[2]) / 2], [b[0], (a[1] + b[1]) / 2, (a[2] + b[2]) / 2], b]
            }
            color={color}
            lineWidth={e.type === 'has' ? 1.2 : 2}
            dashed={e.type !== 'extends'}
            dashSize={0.18}
            gapSize={0.12}
            transparent
            opacity={e.type === 'has' ? 0.4 : 0.9}
          />
        );
      })}
      {UML_NODES.map((n) => (
        <Float key={n.id} amp={0.06} speed={0.8}>
          <UmlNode id={n.id} position={n.pos} color={n.color} kind={n.kind} active={active} />
        </Float>
      ))}
    </group>
  );
}

/* ───────────── 5. Encapsulation ───────────── */
const PROBES: { label: string; ok: boolean; y: number; delay: number }[] = [
  { label: 'setRatedPowerKw(1.5) ✓', ok: true, y: 1.1, delay: 0 },
  { label: 'setRatedPowerKw(-2) ✗', ok: false, y: -0.2, delay: 1.2 },
  { label: 'setRatedPowerKw(NaN) ✗', ok: false, y: 0.6, delay: 2.4 },
  { label: 'setRatedPowerKw(1200) ✗', ok: false, y: -1.1, delay: 3.6 },
];

function Probe({ label, ok, y, delay, active }: { label: string; ok: boolean; y: number; delay: number; active: boolean }) {
  const ref = useRef<THREE.Group>(null);
  useFrame(({ clock }) => {
    if (!ref.current) return;
    const period = 4.8;
    const t = ((clock.elapsedTime + period - delay) % period) / period; // 0..1
    let x: number;
    let s = 1;
    if (ok) {
      x = 6.5 - t * 6.5; // flies all the way to the core
      if (t > 0.85) s = (1 - t) / 0.15;
    } else {
      if (t < 0.5) x = 6.5 - (t / 0.5) * 4.3; // reach the shield at r=2.2
      else x = 2.2 + ((t - 0.5) / 0.5) * 5; // bounce back
      if (t > 0.8) s = (1 - t) / 0.2;
    }
    ref.current.position.set(x, y * Math.min(1, x / 2.2), 0.3);
    ref.current.scale.setScalar(Math.max(0.001, s));
  });
  const col = ok ? C.green : C.red;
  return (
    <group ref={ref}>
      <mesh>
        <sphereGeometry args={[0.16, 14, 14]} />
        <meshBasicMaterial color={col} toneMapped={false} />
      </mesh>
      <Label show={active} position={[0, 0.42, 0]} color={col} size="sm">
        {label}
      </Label>
    </group>
  );
}

export function EncapsulationScene({ active }: SceneProps) {
  return (
    <group>
      <mesh>
        <sphereGeometry args={[0.85, 32, 32]} />
        <meshStandardMaterial color={C.solar} emissive={C.solar} emissiveIntensity={1.1} toneMapped={false} />
      </mesh>
      <pointLight color={C.solar} intensity={10} distance={8} />
      <Spin speed={0.2}>
        <mesh>
          <icosahedronGeometry args={[2.2, 1]} />
          <meshBasicMaterial color={C.green} wireframe transparent opacity={0.55} />
        </mesh>
      </Spin>
      <mesh>
        <sphereGeometry args={[2.15, 32, 32]} />
        <meshStandardMaterial color={C.green} transparent opacity={0.07} side={THREE.DoubleSide} />
      </mesh>
      <Label show={active} position={[0, -1.25, 0.9]} color={C.solar}>private double ratedPowerKw</Label>
      <Label show={active} position={[0, 2.75, 0]} color={C.green}>validateRatedPower(): &gt; 0 and ≤ 1000 kW</Label>
      {PROBES.map((p) => (
        <Probe key={p.label} {...p} active={active} />
      ))}
    </group>
  );
}

/* ───────────── 6. Inheritance tower ───────────── */
function DropIn({ delay, active, children }: { delay: number; active: boolean; children: ReactNode }) {
  const ref = useRef<THREE.Group>(null);
  const t = useRef(0);
  useFrame((_, dt) => {
    if (!ref.current) return;
    t.current = active ? t.current + dt : 0;
    const k = THREE.MathUtils.clamp((t.current - delay) / 0.7, 0, 1);
    const e = 1 - Math.pow(1 - k, 3);
    ref.current.position.y = (1 - e) * 4;
    ref.current.scale.setScalar(Math.max(0.001, e));
  });
  return <group ref={ref}>{children}</group>;
}

export function InheritanceScene({ active }: SceneProps) {
  const blocks: { label: string; sub: string; pos: V3; size: V3; color: string; delay: number }[] = [
    { label: 'EnergyDevice', sub: 'id · name · active · dateAdded', pos: [0, -1.7, 0], size: [8.6, 0.6, 2.2], color: C.blue, delay: 0.2 },
    { label: 'Appliance', sub: 'ratedPowerKw · autoDisconnected', pos: [-2.2, -0.75, 0], size: [4, 0.6, 1.8], color: C.solar, delay: 0.9 },
    { label: 'SolarPanel', sub: 'generatePowerKw()', pos: [1.55, -0.75, 0], size: [1.9, 0.6, 1.6], color: C.green, delay: 1.3 },
    { label: 'BatteryBank', sub: 'charge() · discharge()', pos: [3.55, -0.75, 0], size: [1.9, 0.6, 1.6], color: C.green, delay: 1.6 },
    { label: 'CriticalAppliance', sub: 'isCritical() → true', pos: [-3.2, 0.2, 0], size: [1.9, 0.6, 1.5], color: C.green, delay: 2.2 },
    { label: 'NonCriticalAppliance', sub: 'isCritical() → false', pos: [-1.2, 0.2, 0], size: [1.9, 0.6, 1.5], color: C.red, delay: 2.5 },
  ];
  return (
    <group position={[0, 0.2, 0]}>
      <Floor y={-2.05} size={14} />
      {blocks.map((b) => (
        <DropIn key={b.label} delay={b.delay} active={active}>
          <GlowBox position={b.pos} size={b.size} color={b.color} opacity={0.75} emissive={0.4} />
          <Label show={active} position={[b.pos[0], b.pos[1], b.pos[2] + b.size[2] / 2 + 0.05]} color="#ffffff" size="sm">
            <b>{b.label}</b>
          </Label>
        </DropIn>
      ))}
      <Label show={active} position={[0, -2.6, 1.2]} color={C.blue} size="sm">
        Every class above inherits id, name, turnOn(), turnOff(), equals() from EnergyDevice
      </Label>
    </group>
  );
}

/* ───────────── 7. Polymorphism: one ArrayList<Appliance> ───────────── */
// The 8 appliances in the committed home_data.txt (type | name | kW | active)
export const HOME_APPLIANCES = [
  { name: 'Refrigerator', kw: 0.18, critical: true, on: true },
  { name: 'Lighting', kw: 0.15, critical: true, on: true },
  { name: 'Wi-Fi Router', kw: 0.02, critical: true, on: true },
  { name: 'Television', kw: 0.1, critical: false, on: true },
  { name: 'Air Conditioner', kw: 1.5, critical: false, on: true },
  { name: 'Water Heater', kw: 2.0, critical: false, on: false },
  { name: 'Washing Machine', kw: 0.5, critical: false, on: false },
  { name: 'Microwave', kw: 1.2, critical: false, on: false },
];

export function PolymorphismScene({ active }: SceneProps) {
  const [idx, setIdx] = useState(0);
  const timer = useRef(0);
  const ring = useRef<THREE.Group>(null);
  useFrame((_, dt) => {
    timer.current += dt;
    if (timer.current > 1.1) {
      timer.current = 0;
      setIdx((i) => (i + 1) % HOME_APPLIANCES.length);
    }
    if (ring.current) {
      const target = -(idx / HOME_APPLIANCES.length) * Math.PI * 2;
      let cur = ring.current.rotation.y;
      // shortest path
      let diff = target - cur;
      diff = Math.atan2(Math.sin(diff), Math.cos(diff));
      cur += diff * Math.min(1, dt * 4);
      ring.current.rotation.y = cur;
    }
  });
  const R = 3.3;
  const sum = HOME_APPLIANCES.slice(0, idx + 1).reduce((s, a) => s + (a.on ? a.kw : 0), 0);
  return (
    <group position={[0, -0.6, 0]}>
      <Floor y={-1.3} size={12} />
      <group ref={ring}>
        {HOME_APPLIANCES.map((a, i) => {
          const ang = (i / HOME_APPLIANCES.length) * Math.PI * 2;
          const x = Math.sin(ang) * R;
          const z = Math.cos(ang) * R;
          const h = 0.35 + a.kw * 1.2;
          const col = a.critical ? C.green : C.solar;
          const focus = i === idx;
          return (
            <group key={a.name} position={[x, -1.3, z]}>
              <mesh position={[0, h / 2, 0]}>
                <boxGeometry args={[0.6, h, 0.6]} />
                <meshStandardMaterial
                  color={col}
                  emissive={col}
                  emissiveIntensity={a.on ? (focus ? 1.3 : 0.35) : focus ? 0.4 : 0.05}
                  transparent
                  opacity={a.on ? 0.95 : 0.15}
                  depthWrite={a.on}
                />
              </mesh>
              {!a.on && (
                <lineSegments position={[0, h / 2, 0]}>
                  <edgesGeometry args={[new THREE.BoxGeometry(0.6, h, 0.6)]} />
                  <lineBasicMaterial color={col} transparent opacity={focus ? 1 : 0.5} />
                </lineSegments>
              )}
              {focus && (
                <mesh position={[0, 0.02, 0]} rotation={[-Math.PI / 2, 0, 0]}>
                  <ringGeometry args={[0.5, 0.62, 32]} />
                  <meshBasicMaterial color="#ffffff" />
                </mesh>
              )}
            </group>
          );
        })}
      </group>
      <Label show={active} position={[0, 2.7, R]} color={HOME_APPLIANCES[idx].critical ? C.green : C.solar}>
        <div className="poly-card">
          <b>{HOME_APPLIANCES[idx].name}</b>
          <span>
            {HOME_APPLIANCES[idx].critical ? 'CriticalAppliance' : 'NonCriticalAppliance'} · {HOME_APPLIANCES[idx].on ? 'ON' : 'OFF'}
          </span>
          <code>isCritical() → {String(HOME_APPLIANCES[idx].critical)}</code>
          <code>consumePowerKw() → {(HOME_APPLIANCES[idx].on ? HOME_APPLIANCES[idx].kw : 0).toFixed(2)} kW</code>
        </div>
      </Label>
      <Label show={active} position={[0, -1.9, R + 0.6]} color={C.blue} size="sm">
        running total = {sum.toFixed(2)} kW {idx === HOME_APPLIANCES.length - 1 ? '= getTotalLoadKw()' : ''}
      </Label>
    </group>
  );
}
