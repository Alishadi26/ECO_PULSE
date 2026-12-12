import { useEffect } from 'react';
import { EcoPulseCanvas } from './scene/EcoPulseCanvas';
import { useEnergyStore } from './store/useEnergyStore';
import { ApplianceControlDrawer } from './ui/ApplianceControlDrawer';
import { CameraPresetBar } from './ui/CameraPresetBar';
import { CircularIconRail } from './ui/CircularIconRail';
import { KpiStrip } from './ui/KpiStrip';
import { OverloadAlertBanner } from './ui/OverloadAlertBanner';
import { ProtectionAndIoDrawer } from './ui/ProtectionAndIoDrawer';
import { ReportModal } from './ui/ReportModal';
import { ShowcaseOverlayHud } from './ui/ShowcaseOverlayHud';
import { TimelineScrubberDock } from './ui/TimelineScrubberDock';

export default function App() {
  const initialize = useEnergyStore((s) => s.initialize);
  const state = useEnergyStore((s) => s.state);
  const zenHideUi = useEnergyStore((s) => s.zenHideUi);
  const showKpis = useEnergyStore((s) => s.showKpis);
  const showCameraBar = useEnergyStore((s) => s.showCameraBar);
  const showTimeline = useEnergyStore((s) => s.showTimeline);
  const activeDrawer = useEnergyStore((s) => s.activeDrawer);
  const showcaseMode = useEnergyStore((s) => s.showcaseMode);
  const toggleZenHideUi = useEnergyStore((s) => s.toggleZenHideUi);
  const requestStopShowcase = useEnergyStore((s) => s.requestStopShowcase);

  useEffect(() => {
    void initialize();
  }, [initialize]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      const currentShowcase = useEnergyStore.getState().showcaseMode;
      if (e.key === 'Escape' && currentShowcase !== 'idle') {
        e.preventDefault();
        requestStopShowcase(false);
        return;
      }
      if (currentShowcase !== 'idle') return;

      const target = e.target as HTMLElement | null;
      const tag = target?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || target?.isContentEditable) {
        return;
      }
      if (e.key === 'h' || e.key === 'H') {
        e.preventDefault();
        toggleZenHideUi();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [toggleZenHideUi, requestStopShowcase]);

  return (
    <div style={{ position: 'relative', width: '100vw', height: '100vh', overflow: 'hidden' }}>
      {/* Hero 3D Architectural Scene */}
      <div style={{ position: 'absolute', inset: 0 }}>
        <EcoPulseCanvas />
      </div>

      {/* Minimal Left-Edge Circular Icon Rail (Master Menu remains visible in Zen Mode) */}
      <CircularIconRail />

      {/* Conditional Non-Zen Architectural Overlays */}
      {!zenHideUi && showcaseMode === 'idle' && (
        <div
          style={{
            position: 'absolute',
            inset: 0,
            zIndex: 20,
            pointerEvents: 'none',
            padding: 14,
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            gap: 10,
          }}
        >
          {/* Top Region: KPI Strip (offset below top-left status pill) & Alert Banner */}
          <div
            style={{
              display: 'flex',
              flexDirection: 'column',
              gap: 8,
              paddingLeft: 52,
              paddingTop: 46,
            }}
          >
            {showKpis && (
              <div style={{ pointerEvents: 'auto' }}>
                <KpiStrip />
              </div>
            )}
            <div style={{ pointerEvents: 'auto', maxWidth: 'min(920px, 100%)', alignSelf: 'center' }}>
              <OverloadAlertBanner />
            </div>
          </div>

          {/* Middle Region: Single Mutually-Exclusive Drawer beside Left Circular Rail */}
          <div
            style={{
              flex: 1,
              minHeight: 0,
              display: 'flex',
              alignItems: 'flex-start',
              paddingLeft: 52,
            }}
          >
            {state && activeDrawer === 'appliances' && (
              <div style={{ pointerEvents: 'auto', maxHeight: '100%', display: 'flex' }}>
                <ApplianceControlDrawer />
              </div>
            )}
            {state && activeDrawer === 'protection' && (
              <div style={{ pointerEvents: 'auto', maxHeight: '100%', display: 'flex' }}>
                <ProtectionAndIoDrawer />
              </div>
            )}
          </div>

          {/* Bottom Region: Optional Camera Presets & Time/Weather Dock */}
          <div
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              gap: 8,
            }}
          >
            {showCameraBar && (
              <div style={{ pointerEvents: 'auto' }}>
                <CameraPresetBar />
              </div>
            )}
            {state && showTimeline && (
              <div style={{ pointerEvents: 'auto', width: 'min(940px, calc(100% - 70px))' }}>
                <TimelineScrubberDock />
              </div>
            )}
          </div>
        </div>
      )}

      <ShowcaseOverlayHud />
      <ReportModal />
    </div>
  );
}
