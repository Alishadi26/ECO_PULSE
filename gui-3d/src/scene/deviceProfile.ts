// Phones and tablets (iPhone Safari especially) run out of GPU memory on the
// full-quality scene and drop the WebGL context, leaving the UI with no 3D view.
// On those devices we render a lighter scene. Add ?quality=high or ?quality=low
// to the URL to force either mode.
function detectLowPower(): boolean {
  if (typeof window === 'undefined' || typeof navigator === 'undefined') return false;

  const forced = new URLSearchParams(window.location.search).get('quality');
  if (forced === 'low') return true;
  if (forced === 'high') return false;

  const ua = navigator.userAgent;
  const isIOS =
    /iPhone|iPad|iPod/.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  const isCoarse = window.matchMedia?.('(pointer: coarse)').matches ?? false;
  const shortSide = Math.min(window.screen.width, window.screen.height);

  return isIOS || (isCoarse && shortSide < 900);
}

export const IS_LOW_POWER = detectLowPower();

// See-through glass makes three.js render the whole scene an extra time each frame.
export const glassTransmission = (value: number) => (IS_LOW_POWER ? 0 : value);
