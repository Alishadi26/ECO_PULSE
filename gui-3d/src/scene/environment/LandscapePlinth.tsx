import { useEffect, useMemo, useRef } from 'react';
import { useFrame } from '@react-three/fiber';
import * as THREE from 'three';
import { useEnergyStore } from '../../store/useEnergyStore';
import { WeatherType } from '../../types/energy';
import { getPbrTextures } from '../textures/pbrTextures';
import { ArchitecturalTrees } from './ArchitecturalTrees';
import { GardenPlantersAndFoliage } from './GardenPlantersAndFoliage';
import { createLawnFoundationAoTexture, LAWN_BOUNDS } from './lawnLayout';
import { PerimeterAndLighting } from './PerimeterAndLighting';
import { RealisticLawnGrass } from './RealisticLawnGrass';
import { mergeStaticGeometries, transformGeometry } from './mergeGeometries';

export function LandscapePlinth() {
  const textures = useMemo(() => getPbrTextures(), []);
  const weather = useEnergyStore((s) => s.state?.weather ?? 'SUNNY');
  const outerGroundMatRef = useRef<THREE.MeshStandardMaterial>(null);

  const groundScratch = useMemo(
    () => ({
      day: new THREE.Color('#CFD5DA'),
      golden: new THREE.Color('#B8A392'),
      rainy: new THREE.Color('#727D87'),
      night: new THREE.Color('#131D2B'),
      target: new THREE.Color('#CFD5DA'),
    }),
    [],
  );

  const { hollowCurbGeo, steppingPaversGeo, pebbleDrainageGeo, lawnGeo } = useMemo(() => {
    const curbParts: THREE.BufferGeometry[] = [];
    const paverParts: THREE.BufferGeometry[] = [];
    const pebbleParts: THREE.BufferGeometry[] = [];

    const mat = new THREE.Matrix4();
    const q = new THREE.Quaternion();
    const p = new THREE.Vector3();
    const s = new THREE.Vector3();

    const addBox = (
      target: THREE.BufferGeometry[],
      x: number,
      y: number,
      z: number,
      w: number,
      h: number,
      d: number,
    ) => {
      const box = new THREE.BoxGeometry(w, h, d);
      p.set(x, y, z);
      q.identity();
      s.set(1, 1, 1);
      mat.compose(p, q, s);
      target.push(transformGeometry(box, mat));
    };

    // 1. Hollow 4-sided perimeter concrete curb (top at y = 0.09m, leaving interior lawn exposed!)
    // North curb (Z = -8.20, X: -11.30..+12.30)
    addBox(curbParts, 0.5, 0.045, -8.2, 23.6, 0.09, 0.22);
    // West curb (X = -11.20, Z: -8.30..+8.90)
    addBox(curbParts, -11.2, 0.045, 0.3, 0.22, 0.09, 17.2);
    // East curb (X = +12.20, Z: -8.30..+8.90)
    addBox(curbParts, 12.2, 0.045, 0.3, 0.22, 0.09, 17.2);
    // South-West curb segment (X: -11.30..-2.35)
    addBox(curbParts, -6.825, 0.045, 8.8, 8.95, 0.09, 0.22);
    // Flush walkway threshold across front entry (X: -2.35..+0.15, top at y = 0.062m)
    addBox(curbParts, -1.1, 0.031, 8.8, 2.5, 0.062, 0.22);
    // South-East curb segment (X: +0.15..+12.30)
    addBox(curbParts, 6.225, 0.045, 8.8, 12.15, 0.09, 0.22);

    // 2. Honed warm travertine stepping pavers (intermediate step + 4 front slabs + 4 West stepping stones)
    addBox(paverParts, -1.1, 0.145, 5.95, 2.4, 0.05, 0.44);
    for (const sz of [6.38, 7.06, 7.74, 8.42]) {
      addBox(paverParts, -1.1, 0.0725, sz, 2.25, 0.055, 0.54);
    }
    for (const wz of [3.4, 2.65, 1.9, 1.15]) {
      addBox(paverParts, -7.75, 0.062, wz, 0.85, 0.045, 0.48);
    }

    // 3. Recessed river-pebble entry walkway bed & narrow terrace drainage border
    addBox(pebbleParts, -1.1, 0.064, 7.4, 2.6, 0.014, 2.76);
    // West terrace drainage gravel strip (hugging X = -7.30)
    addBox(pebbleParts, -7.41, 0.064, 0.34, 0.22, 0.016, 10.72);
    // North terrace drainage gravel strip (hugging Z = -4.90)
    addBox(pebbleParts, -0.31, 0.064, -5.01, 14.42, 0.016, 0.22);

    // 4. Lawn slab BoxGeometry with world-space uv1 for 1:1 foundation/paver/planter AO
    const lawnBox = new THREE.BoxGeometry(LAWN_BOUNDS.width, 0.1, LAWN_BOUNDS.depth);
    const posAttr = lawnBox.getAttribute('position') as THREE.BufferAttribute;
    const uv1 = new Float32Array(posAttr.count * 2);
    const halfW = LAWN_BOUNDS.width * 0.5;
    const halfD = LAWN_BOUNDS.depth * 0.5;
    for (let i = 0; i < posAttr.count; i++) {
      const lx = posAttr.getX(i);
      const lz = posAttr.getZ(i);
      uv1[i * 2] = (lx + halfW) / LAWN_BOUNDS.width;
      uv1[i * 2 + 1] = 1.0 - (lz + halfD) / LAWN_BOUNDS.depth;
    }
    lawnBox.setAttribute('uv1', new THREE.BufferAttribute(uv1, 2));

    return {
      hollowCurbGeo: mergeStaticGeometries(curbParts),
      steppingPaversGeo: mergeStaticGeometries(paverParts),
      pebbleDrainageGeo: mergeStaticGeometries(pebbleParts),
      lawnGeo: lawnBox,
    };
  }, []);

  const lawnFoundationAo = useMemo(() => createLawnFoundationAoTexture(), []);

  const lawnMaterial = useMemo(() => {
    const mat = new THREE.MeshStandardMaterial({
      map: textures.turfMap,
      normalMap: textures.turfNormal,
      normalScale: new THREE.Vector2(0.55, 0.55),
      bumpMap: textures.turfBump,
      bumpScale: 0.016,
      roughnessMap: textures.turfRoughness,
      aoMap: lawnFoundationAo,
      aoMapIntensity: 0.92,
      color: '#FFFFFF',
      roughness: 0.96,
      metalness: 0,
    });
    mat.customProgramCacheKey = () => 'ecopulse-lawn-ground-v1';
    mat.onBeforeCompile = (shader) => {
      shader.fragmentShader = shader.fragmentShader.replace(
        '#include <color_fragment>',
        `#include <color_fragment>
#ifdef USE_AOMAP
  float fAo = texture2D( aoMap, vAoMapUv ).r;
  diffuseColor.rgb *= mix( vec3( 0.54, 0.48, 0.39 ), vec3( 1.0 ), fAo );
#endif
`,
      );
    };
    return mat;
  }, [textures, lawnFoundationAo]);

  useEffect(() => {
    lawnMaterial.color.set(weather === 'RAINY' ? '#C4CBB9' : '#FFFFFF');
    lawnMaterial.roughness = weather === 'RAINY' ? 0.62 : 0.96;
  }, [lawnMaterial, weather]);

  useEffect(() => {
    return () => {
      hollowCurbGeo.dispose();
      steppingPaversGeo.dispose();
      pebbleDrainageGeo.dispose();
      lawnGeo.dispose();
      lawnMaterial.dispose();
      lawnFoundationAo.dispose();
    };
  }, [hollowCurbGeo, steppingPaversGeo, pebbleDrainageGeo, lawnGeo, lawnMaterial, lawnFoundationAo]);

  useFrame(() => {
    if (!outerGroundMatRef.current) return;
    const store = useEnergyStore.getState();
    const hour = store.continuousHour;
    const w: WeatherType = store.state?.weather ?? 'SUNNY';
    const elevation = Math.sin(((hour - 6) / 12) * Math.PI);
    const dayFactor = THREE.MathUtils.smoothstep(elevation, -0.09, 0.26);
    const dawnFactor = Math.max(0, 1 - Math.abs(hour - 6.15) / 1.15);
    const sunsetFactor = Math.max(0, 1 - Math.abs(hour - 17.65) / 1.35);
    const twilightFactor = Math.max(dawnFactor, sunsetFactor);

    groundScratch.target.copy(groundScratch.night).lerp(groundScratch.day, dayFactor);
    groundScratch.target.lerp(groundScratch.golden, twilightFactor * 0.45);
    if (w === 'RAINY') {
      groundScratch.target.lerp(groundScratch.rainy, 0.72 * dayFactor);
    } else if (w === 'CLOUDY') {
      groundScratch.target.lerp(groundScratch.rainy, 0.32 * dayFactor);
    }
    outerGroundMatRef.current.color.copy(groundScratch.target);
  });

  const isRainy = weather === 'RAINY';
  const concreteRoughness = isRainy ? 0.22 : 0.78;
  const concreteColor = isRainy ? '#B7B5AF' : '#D9D7D0';
  const travertineRoughness = isRainy ? 0.2 : 0.72;
  const travertineColor = isRainy ? '#CFC6B6' : '#ECE5D8';

  return (
    <group>
      {/* 1. Seamless studio ground plane extending past fog far-plane */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.04, 0]} receiveShadow>
        <circleGeometry args={[122, 64]} />
        <meshStandardMaterial ref={outerGroundMatRef} color="#CFD5DA" roughness={0.95} metalness={0} />
      </mesh>

      {/* 2. Exposed multi-tone Mediterranean ryegrass/olive lawn (top at y = 0.06m) + 3D grass blades */}
      <mesh position={[LAWN_BOUNDS.centerX, 0.01, LAWN_BOUNDS.centerZ]} geometry={lawnGeo} material={lawnMaterial} receiveShadow />
      <RealisticLawnGrass />

      {/* 3. Hollow 4-sided perimeter concrete curb */}
      <mesh geometry={hollowCurbGeo} castShadow receiveShadow>
        <meshStandardMaterial
          map={textures.concreteMap}
          bumpMap={textures.concreteBump}
          bumpScale={0.012}
          color={isRainy ? '#7B7D7E' : '#969896'}
          roughness={isRainy ? 0.32 : 0.84}
        />
      </mesh>

      {/* 4. Elevated main villa honed warm travertine terrace plinth */}
      <mesh position={[-0.2, 0.11, 0.4]} castShadow receiveShadow>
        <boxGeometry args={[14.2, 0.18, 10.6]} />
        <meshStandardMaterial
          map={textures.travertineMap}
          bumpMap={textures.travertineBump}
          roughnessMap={textures.travertineRoughness}
          bumpScale={0.018}
          color={travertineColor}
          roughness={travertineRoughness}
        />
      </mesh>

      {/* 5. Front travertine patio deck extension */}
      <mesh position={[-0.8, 0.12, 4.9]} castShadow receiveShadow>
        <boxGeometry args={[10.8, 0.16, 2.2]} />
        <meshStandardMaterial
          map={textures.travertineMap}
          bumpMap={textures.travertineBump}
          roughnessMap={textures.travertineRoughness}
          bumpScale={0.018}
          color={travertineColor}
          roughness={travertineRoughness}
        />
      </mesh>

      {/* 6. Merged travertine entry & West garden stepping slabs */}
      <mesh geometry={steppingPaversGeo} castShadow receiveShadow>
        <meshStandardMaterial
          map={textures.travertineMap}
          bumpMap={textures.travertineBump}
          roughnessMap={textures.travertineRoughness}
          bumpScale={0.018}
          color={travertineColor}
          roughness={travertineRoughness}
        />
      </mesh>

      {/* 7. Merged recessed river-pebble entry bed & terrace drainage strips */}
      <mesh geometry={pebbleDrainageGeo} receiveShadow>
        <meshStandardMaterial
          map={textures.pebbleMulchMap}
          bumpMap={textures.pebbleMulchBump}
          bumpScale={0.028}
          color={isRainy ? '#9C968E' : '#DED9D0'}
          roughness={isRainy ? 0.26 : 0.9}
        />
      </mesh>

      {/* 8. East technical concrete service apron under battery & utility conduit */}
      <mesh position={[6.55, 0.09, -0.4]} receiveShadow castShadow>
        <boxGeometry args={[2.4, 0.12, 5.2]} />
        <meshStandardMaterial
          map={textures.concreteMap}
          bumpMap={textures.concreteBump}
          bumpScale={0.015}
          color={concreteColor}
          roughness={concreteRoughness}
        />
      </mesh>

      {/* Multi-tier Olive & Cypress trees, layered planters/foliage, and L-shaped perimeter + night uplighting */}
      <ArchitecturalTrees />
      <GardenPlantersAndFoliage />
      <PerimeterAndLighting />
    </group>
  );
}
