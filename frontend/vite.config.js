import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

const repositoryRoot = fileURLToPath(new URL('../', import.meta.url))
// n100 build: static files on Cloudflare Pages call the API on its own subdomain (CORS-enabled).
const N100_API = 'https://simrecrut-api.petitlang.fyi'

function apiBase(mode, env) {
  if (mode === 'n100') return env.VITE_APP_N100_BASE_API || N100_API
  if (mode === 'production') return env.VITE_APP_PRODUCTION_BASE_API || '/prod-api'
  return env.VITE_APP_BASE_API || '/dev-api'
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, repositoryRoot, ['VITE_', 'JAVA_PORT'])
  return {
    envDir: repositoryRoot,
    envPrefix: 'VITE_',
    define: {
      'import.meta.env.VITE_APP_DEMO_MODE': JSON.stringify(mode === 'demo' ? 'true'
        : mode === 'connected' || mode === 'n100' ? 'false'
          : env.VITE_APP_DEMO_MODE || (mode === 'development' ? 'true' : 'false')),
      'import.meta.env.VITE_APP_BASE_API': JSON.stringify(apiBase(mode, env)),
    },
    plugins: [vue()],
    // Preserve the shared RuoYi API imports and local backend proxy.
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    server: {
      proxy: {
        '/dev-api': {
          target: env.VITE_BACKEND_TARGET || `http://127.0.0.1:${env.JAVA_PORT || '8081'}`,
          changeOrigin: true,
          rewrite: path => path.replace(/^\/dev-api/, ''),
        },
      },
    },
    css: {
      postcss: {
        plugins: [{
          postcssPlugin: 'simrecrut-font-family',
          Declaration: {
            // Element Plus includes a localized font name in its default CSS.
            '--el-font-family': (declaration) => {
              declaration.value = '"Segoe UI", Arial, sans-serif'
            },
          },
        }],
      },
    },
  }
})
