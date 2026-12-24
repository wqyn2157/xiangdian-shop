import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

const apiTarget = process.env.VITE_API_TARGET || 'http://127.0.0.1:8080';

const proxyRules = {
  '/api': { target: apiTarget, changeOrigin: true },
  '/doc.html': { target: apiTarget, changeOrigin: true },
  '/v3/api-docs': { target: apiTarget, changeOrigin: true },
  '/webjars': { target: apiTarget, changeOrigin: true },
  '/swagger-ui': { target: apiTarget, changeOrigin: true }
};

export default defineConfig({
  plugins: [vue()],
  base: './',
  server: {
    host: '127.0.0.1',
    port: 5173,
    allowedHosts: true,
    proxy: proxyRules
  },
  preview: {
    host: '127.0.0.1',
    port: 4173,
    allowedHosts: true,
    proxy: proxyRules
  }
});
