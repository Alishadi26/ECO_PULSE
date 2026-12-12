import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Port 5180 so it never collides with the EcoPulse 3D app on 5173.
export default defineConfig({
  plugins: [react()],
  server: { host: '127.0.0.1', port: 5180, strictPort: true },
  preview: { host: '127.0.0.1', port: 5180, strictPort: true },
});
