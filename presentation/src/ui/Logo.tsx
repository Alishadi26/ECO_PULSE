import { useState } from 'react';
import { LOGO_SRC } from '../config';

/** Shows public/aast-logo.png, or a placeholder if the file is not there yet. */
export function Logo({ size = 'sm' }: { size?: 'sm' | 'xl' }) {
  const [missing, setMissing] = useState(false);
  if (missing) {
    return (
      <div className={`logo logo-${size} logo-missing`} title="Put the logo at presentation/public/aast-logo.png">
        AASTMT
        <small>logo</small>
      </div>
    );
  }
  return <img className={`logo logo-${size}`} src={LOGO_SRC} alt="Arab Academy for Science, Technology & Maritime Transport logo" onError={() => setMissing(true)} />;
}
