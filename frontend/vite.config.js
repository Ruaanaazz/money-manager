import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

const apiTarget = process.env.PREVIEW_API_TARGET || 'http://localhost:8080';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: { '/api/v1.0': apiTarget },
  },
  preview: {
    allowedHosts: process.env.PREVIEW_HOSTNAME ? [process.env.PREVIEW_HOSTNAME] : [],
    proxy: { '/api/v1.0': apiTarget },
  },
});
