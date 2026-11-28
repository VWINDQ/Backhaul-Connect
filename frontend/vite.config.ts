import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwind from '@tailwindcss/vite';

export default defineConfig(({ mode }) => {
  const environment = loadEnv(mode, process.cwd(), 'BACKHAUL_');
  return {
    plugins: [react(), tailwind()],
    server: {
      host: '127.0.0.1',
      proxy: {
        '/api': {
          target: environment.BACKHAUL_API_ORIGIN || 'http://127.0.0.1:8081',
          changeOrigin: false,
        },
      },
    },
  };
});
