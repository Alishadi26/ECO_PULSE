import { Suspense, useMemo, useRef } from 'react';
import { Canvas, useFrame, useThree } from '@react-three/fiber';
import * as THREE from 'three';
import { SLIDES, STATION_GAP } from '../slides';

function stationPos(i: number) {
  return new THREE.Vector3(i * STATION_GAP, 0, 0);
}

/** Flies the camera smoothly to the current slide's station. */
function CameraRig({ index }: { index: number }) {
  const { camera, size } = useThree();
  const look = useRef(new THREE.Vector3(0, 0, 0));
  const tmpPos = useMemo(() => new THREE.Vector3(), []);
  const tmpLook = useMemo(() => new THREE.Vector3(), []);

  useFrame((state, dt) => {
    const s = SLIDES[index];
    const base = stationPos(index);
    // Slides are framed for 16:9. On narrower screens (16:10, 4:3) pull the camera back
    // so the visible width stays the same and the 3D never slides under the text.
    const aspect = size.width / size.height;
    const shift = s.shift ?? 3.6;
    const cam = s.cam ?? [0, 1.4, 12];
    const lookAt = s.look ?? [0, 0, 0];
    const zoom = Math.max(1, 1.78 / aspect);
    // gentle idle sway so the scene feels alive
    const t = state.clock.elapsedTime;
    const sway = 0.25;
    tmpPos.set(base.x + cam[0] * zoom - shift + Math.sin(t * 0.25) * sway, base.y + cam[1] * zoom + Math.sin(t * 0.33) * sway * 0.5, base.z + cam[2] * zoom);
    tmpLook.set(base.x + lookAt[0] - shift, base.y + lookAt[1], base.z + lookAt[2]);
    const k = 1 - Math.exp(-dt * 2.6);
    camera.position.lerp(tmpPos, k);
    look.current.lerp(tmpLook, k);
    camera.lookAt(look.current);
  });
  return null;
}

/** Cheap background star field spread along the whole slide path. */
function Stars() {
  const geo = useMemo(() => {
    const n = 1800;
    const arr = new Float32Array(n * 3);
    const span = SLIDES.length * STATION_GAP + 60;
    for (let i = 0; i < n; i++) {
      arr[i * 3] = Math.random() * span - 30;
      arr[i * 3 + 1] = (Math.random() - 0.3) * 60;
      arr[i * 3 + 2] = -20 - Math.random() * 60;
    }
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(arr, 3));
    return g;
  }, []);
  return (
    <points geometry={geo}>
      <pointsMaterial size={0.12} color="#8fb4ff" transparent opacity={0.7} sizeAttenuation />
    </points>
  );
}

export default function Stage({ index }: { index: number }) {
  return (
    <Canvas
      className="stage"
      dpr={[1, 1.5]}
      gl={{ antialias: true, powerPreference: 'high-performance' }}
      camera={{ fov: 45, near: 0.1, far: 400, position: [0, 1.4, 12] }}
    >
      <color attach="background" args={['#060b18']} />
      <fog attach="fog" args={['#060b18', 22, 70]} />
      <ambientLight intensity={0.45} />
      <directionalLight position={[5, 8, 6]} intensity={1.1} />
      <hemisphereLight args={['#5b8cff', '#0b1020', 0.4]} />
      <Stars />
      <CameraRig index={index} />
      <Suspense fallback={null}>
        {SLIDES.map((s, i) =>
          // Only mount the current slide and its neighbours: keeps the GPU cool.
          Math.abs(i - index) <= 1 ? (
            <group key={s.id} position={stationPos(i).toArray()}>
              <s.Scene active={i === index} />
            </group>
          ) : null,
        )}
      </Suspense>
    </Canvas>
  );
}
