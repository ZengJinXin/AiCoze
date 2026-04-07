import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const base = env.VITE_PUBLIC_BASE || '/'

  return {
    plugins: [vue()],
    base,
    build: {
      /** 不使用 dist，便于 Tomcat webapps/aicoze/ 识别 */
      outDir: 'aicoze',
      emptyOutDir: true,
    },
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: 'http://localhost:9092',
          changeOrigin: true,
        },
        /** 与生产一致时可在 .env.development 设 VITE_API_BASE=/aicoze-svc */
        '/aicoze-svc': {
          target: 'http://localhost:9092',
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/aicoze-svc/, '/api'),
        },
      },
    },
    test: {
      environment: 'node',
      include: ['src/**/*.spec.ts'],
    },
  }
})
