import { defineConfig } from "vite";

export default defineConfig({
  esbuild: {
    jsx: "automatic"
  },

  server: {
    port: 5173,
    strictPort: true,

    proxy: {
      "/health": {
        target: "http://127.0.0.1:8081",
        changeOrigin: true
      },

      "/v1": {
        target: "http://127.0.0.1:8081",
        changeOrigin: true
      }
    }
  }
});