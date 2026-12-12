import { Environment, Lightformer } from '@react-three/drei';
import { ModernVilla } from './scene/architecture/ModernVilla';
import { BatteryInverterWall } from './scene/architecture/BatteryInverterWall';
import { UtilityGridPole } from './scene/architecture/UtilityGridPole';
import { RoomFurnishings } from './scene/interior/RoomFurnishings';
import { AppliancesGroup } from './scene/interior/AppliancesGroup';
import { EnergyFlowConduits } from './scene/flows/EnergyFlowConduits';
import { LandscapePlinth } from './scene/environment/LandscapePlinth';

/**
 * The EcoPulse 3D house from gui-3d (built by Member 4), reused unchanged except for the
 * fixed-scenario store in ./store. Light rig values are copied from gui-3d SkyAndLighting.
 */
export function Villa({ night = false, landscape = true }: { night?: boolean; landscape?: boolean }) {
  return (
    <group>
      <hemisphereLight args={[night ? '#5c74a8' : '#D6E8F8', night ? '#1a1a26' : '#7C7467', night ? 0.35 : 0.78]} />
      <directionalLight position={[14, 22, 8]} intensity={night ? 0.55 : 2.4} color={night ? '#9db4ff' : '#fff6e6'} />
      <Environment resolution={128} frames={1}>
        <Lightformer form="ring" intensity={night ? 0.35 : 1.1} color="#9CC5EB" position={[0, 18, 0]} rotation={[Math.PI / 2, 0, 0]} scale={[32, 32, 1]} />
        <Lightformer form="rect" intensity={night ? 0.5 : 2.4} color="#FFF7E6" position={[12, 14, 9]} scale={[16, 7, 1]} target={[0, 0, 0]} />
        <Lightformer form="rect" intensity={night ? 0.4 : 1.35} color="#C8DCF0" position={[-14, 10, -10]} scale={[18, 9, 1]} target={[0, 0, 0]} />
        <Lightformer form="ring" intensity={0.5} color="#DFD9CE" position={[0, -6, 0]} rotation={[-Math.PI / 2, 0, 0]} scale={[24, 24, 1]} />
      </Environment>
      {landscape && <LandscapePlinth />}
      <ModernVilla />
      <BatteryInverterWall />
      <UtilityGridPole />
      <RoomFurnishings />
      <AppliancesGroup />
      <EnergyFlowConduits />
    </group>
  );
}
