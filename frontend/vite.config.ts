import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true, proxy: { '/api': 'http://localhost:8080' } },
  test: {
    environment: 'happy-dom',
    setupFiles: './src/test-setup.ts',
    coverage: {
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/generated/**', 'src/test-setup.ts', 'src/**/*.test.{ts,tsx}'],
      thresholds: { lines: 100, branches: 100 },
    },
  },
});
