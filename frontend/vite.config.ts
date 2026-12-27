import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

const service = (port: number) => `http://localhost:${port}`;

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api/identity': service(8081),
      '/api/content': service(8082),
      '/api/engagement': service(8083),
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    restoreMocks: true,
  },
});
