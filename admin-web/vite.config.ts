/// <reference types="vitest/config" />
import { fileURLToPath, URL } from 'node:url';
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  server: {
    // The backend's default CORS_ALLOWED_ORIGINS is http://localhost:5173.
    port: 5173,
    strictPort: true,
  },
  build: {
    sourcemap: false,
    chunkSizeWarningLimit: 900,
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    restoreMocks: true,
    // Above asyncUtilTimeout (src/test/setup.ts), so a missing element fails with its own message.
    testTimeout: 20_000,
    env: { VITE_API_BASE_URL: 'http://api.test', VITE_APP_ENV: 'LOCAL' },
  },
});
