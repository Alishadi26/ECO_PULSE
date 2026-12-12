import { useMemo, useRef, type ReactNode } from 'react';
import { useFrame } from '@react-three/fiber';
import { Html } from '@react-three/drei';
import * as THREE from 'three';

export const C = {
  solar: '#ffc83d',
  green: '#3ddc84',
  blue: '#38bdf8',
  red: '#ff4d5e',
  purple: '#c084fc',
  white: '#e8f0ff',
  dim: '#2a3550',
  steel: '#8794b0',
};

export type V3 = [number, number, number];

/** Small DOM label that sits in 3D space. Only rendered on the active slide. */
export function Label({
  position,
  children,
  color = C.white,
  size = 'md',
  show = true,
}: {
  position: V3;
  children: ReactNode;
  color?: string;
  size?: 'sm' | 'md' | 'lg';
  show?: boolean;
}) {
  if (!show) return null;
  return (
    <Html position={position} center zIndexRange={[5, 0]} style={{ pointerEvents: 'none' }}>
      <div className={`label3d label3d-${size}`} style={{ color, borderColor: color }}>
        {children}
      </div>
    </Html>
  );
}

/** Glowing dots that travel along a curve: our "energy flow". */
export function FlowParticles({
  points,
  color,
  count = 10,
  speed = 0.25,
  size = 0.09,
  active = true,
  tube = true,
}: {
  points: V3[];
  color: string;
  count?: number;
  speed?: number;
  size?: number;
  active?: boolean;
  tube?: boolean;
}) {
  const curve = useMemo(
    () => new THREE.CatmullRomCurve3(points.map((p) => new THREE.Vector3(...p))),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [JSON.stringify(points)],
  );
  const ref = useRef<THREE.InstancedMesh>(null);
  const dummy = useMemo(() => new THREE.Object3D(), []);
  const t = useRef(Math.random());

  useFrame((_, dt) => {
    if (!ref.current) return;
    if (active) t.current = (t.current + dt * speed) % 1;
    for (let i = 0; i < count; i++) {
      const u = (t.current + i / count) % 1;
      curve.getPointAt(u, dummy.position);
      const s = active ? size * (0.7 + 0.3 * Math.sin(u * Math.PI)) : 0.0001;
      dummy.scale.setScalar(s);
      dummy.updateMatrix();
      ref.current.setMatrixAt(i, dummy.matrix);
    }
    ref.current.instanceMatrix.needsUpdate = true;
  });

  return (
    <group>
      {tube && (
        <mesh>
          <tubeGeometry args={[curve, 40, 0.025, 6, false]} />
          <meshBasicMaterial color={active ? color : C.dim} transparent opacity={active ? 0.35 : 0.25} />
        </mesh>
      )}
      <instancedMesh ref={ref} args={[undefined, undefined, count]}>
        <sphereGeometry args={[1, 10, 10]} />
        <meshBasicMaterial color={color} toneMapped={false} />
      </instancedMesh>
    </group>
  );
}

/** Slowly spins its children. */
export function Spin({ speed = 0.3, axis = 'y', children }: { speed?: number; axis?: 'x' | 'y' | 'z'; children: ReactNode }) {
  const ref = useRef<THREE.Group>(null);
  useFrame((_, dt) => {
    if (ref.current) ref.current.rotation[axis] += dt * speed;
  });
  return <group ref={ref}>{children}</group>;
}

/** Gentle up/down float. */
export function Float({ amp = 0.15, speed = 1, children }: { amp?: number; speed?: number; children: ReactNode }) {
  const ref = useRef<THREE.Group>(null);
  const seed = useMemo(() => Math.random() * 10, []);
  useFrame(({ clock }) => {
    if (ref.current) ref.current.position.y = Math.sin(clock.elapsedTime * speed + seed) * amp;
  });
  return <group ref={ref}>{children}</group>;
}

/** Glass-like rounded box used as a 3D "class card". */
export function GlowBox({
  size,
  color,
  position = [0, 0, 0],
  opacity = 0.9,
  emissive = 0.35,
  wire = false,
}: {
  size: V3;
  color: string;
  position?: V3;
  opacity?: number;
  emissive?: number;
  wire?: boolean;
}) {
  return (
    <group position={position}>
      <mesh>
        <boxGeometry args={size} />
        <meshStandardMaterial
          color={color}
          emissive={color}
          emissiveIntensity={emissive}
          transparent
          opacity={opacity}
          roughness={0.35}
          metalness={0.2}
          wireframe={wire}
        />
      </mesh>
      {!wire && (
        <lineSegments>
          <edgesGeometry args={[new THREE.BoxGeometry(...size)]} />
          <lineBasicMaterial color={color} />
        </lineSegments>
      )}
    </group>
  );
}

/** Flat grid "floor" under each station. */
export function Floor({ y = -2.2, size = 18 }: { y?: number; size?: number }) {
  return <gridHelper args={[size, size, '#1d3557', '#12203a']} position={[0, y, 0]} />;
}

/** A simple solar panel: tilted frame with cell grid. */
export function SolarPanelModel({ position = [0, 0, 0], rotation = [-0.6, 0, 0], scale = 1 }: { position?: V3; rotation?: V3; scale?: number }) {
  return (
    <group position={position} rotation={rotation} scale={scale}>
      <mesh>
        <boxGeometry args={[2.4, 0.06, 1.4]} />
        <meshStandardMaterial color="#0c2a5c" emissive="#1b4fa8" emissiveIntensity={0.5} metalness={0.6} roughness={0.25} />
      </mesh>
      {[-0.8, -0.4, 0, 0.4, 0.8].map((x) => (
        <mesh key={x} position={[x, 0.035, 0]}>
          <boxGeometry args={[0.015, 0.01, 1.36]} />
          <meshBasicMaterial color={C.blue} />
        </mesh>
      ))}
      {[-0.35, 0.35].map((z) => (
        <mesh key={z} position={[0, 0.035, z]}>
          <boxGeometry args={[2.36, 0.01, 0.015]} />
          <meshBasicMaterial color={C.blue} />
        </mesh>
      ))}
    </group>
  );
}

/** Battery: a cylinder with a fill level. level 0..1 */
export function BatteryModel({ position = [0, 0, 0], level = 0.8, color = C.green, height = 1.6 }: { position?: V3; level?: number; color?: string; height?: number }) {
  const fillH = Math.max(0.02, height * level);
  return (
    <group position={position}>
      <mesh>
        <cylinderGeometry args={[0.5, 0.5, height, 24, 1, true]} />
        <meshStandardMaterial color="#9fb3d1" transparent opacity={0.18} side={THREE.DoubleSide} />
      </mesh>
      <mesh position={[0, -height / 2 + fillH / 2, 0]}>
        <cylinderGeometry args={[0.44, 0.44, fillH, 24]} />
        <meshStandardMaterial color={color} emissive={color} emissiveIntensity={0.6} />
      </mesh>
      <mesh position={[0, height / 2 + 0.08, 0]}>
        <cylinderGeometry args={[0.18, 0.18, 0.16, 16]} />
        <meshStandardMaterial color="#cfd8e8" metalness={0.8} roughness={0.3} />
      </mesh>
    </group>
  );
}

/** Utility pole for the grid. */
export function GridPole({ position = [0, 0, 0], online = true }: { position?: V3; online?: boolean }) {
  const col = online ? C.blue : C.red;
  return (
    <group position={position}>
      <mesh position={[0, 0, 0]}>
        <cylinderGeometry args={[0.08, 0.1, 4, 8]} />
        <meshStandardMaterial color="#5b6b86" />
      </mesh>
      <mesh position={[0, 1.7, 0]}>
        <boxGeometry args={[1.4, 0.08, 0.08]} />
        <meshStandardMaterial color="#5b6b86" />
      </mesh>
      {[-0.6, 0, 0.6].map((x) => (
        <mesh key={x} position={[x, 1.8, 0]}>
          <sphereGeometry args={[0.07, 10, 10]} />
          <meshBasicMaterial color={col} toneMapped={false} />
        </mesh>
      ))}
    </group>
  );
}

/** Simple low-poly house with an optional glow inside. */
export function HouseModel({ position = [0, 0, 0], glow = C.solar, lit = true, scale = 1 }: { position?: V3; glow?: string; lit?: boolean; scale?: number }) {
  return (
    <group position={position} scale={scale}>
      <mesh position={[0, 0, 0]}>
        <boxGeometry args={[3, 2, 2.4]} />
        <meshStandardMaterial color="#1a2540" transparent opacity={0.55} roughness={0.6} />
      </mesh>
      <lineSegments>
        <edgesGeometry args={[new THREE.BoxGeometry(3, 2, 2.4)]} />
        <lineBasicMaterial color="#5f7bb0" />
      </lineSegments>
      <mesh position={[0, 1.6, 0]} rotation={[0, Math.PI / 4, 0]}>
        <coneGeometry args={[2.35, 1.2, 4, 1]} />
        <meshStandardMaterial color="#26355a" roughness={0.7} flatShading />
      </mesh>
      {lit && <pointLight position={[0, 0, 0]} color={glow} intensity={6} distance={5} />}
      {/* windows */}
      {[-0.8, 0.8].map((x) => (
        <mesh key={x} position={[x, 0.2, 1.21]}>
          <planeGeometry args={[0.6, 0.6]} />
          <meshBasicMaterial color={lit ? glow : '#0d1326'} toneMapped={false} />
        </mesh>
      ))}
      <mesh position={[0, -0.5, 1.21]}>
        <planeGeometry args={[0.55, 1]} />
        <meshBasicMaterial color="#0d1326" />
      </mesh>
    </group>
  );
}
