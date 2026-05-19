import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import path from 'path'

// Strip React version strings from production bundle
function stripReactVersion() {
  return {
    name: 'strip-react-version',
    renderChunk(code) {
      return code
        .replace(/version:"18\.\d+\.\d+[^"]*"/g, 'version:""')
        .replace(/reconcilerVersion:"18\.\d+\.\d+[^"]*"/g, 'reconcilerVersion:""')
        .replace(/rendererPackageName:"react-dom"/g, 'rendererPackageName:""')
        .replace(/\.version="18\.\d+\.\d+[^"]*"/g, '.version=""')   // ← ADD THIS
    }
  }
}

// https://vitejs.dev/config/
export default defineConfig({
  base: '/qprep/web/',
  plugins: [
    react(),
    stripReactVersion(),   // ← strips version metadata from final bundle
  ],
  define: {
    'process.env.NODE_ENV': JSON.stringify('production'),
  },
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
      '@common': path.resolve(__dirname, './src/common'),
      '@modules': path.resolve(__dirname, './src/modules'),
      '@qpr': path.resolve(__dirname, './src/modules/qpr'),
      // Legacy aliases for backward compatibility (can be removed after full migration)
      '@components': path.resolve(__dirname, './src/common/components'),
      '@screens': path.resolve(__dirname, './src/modules/qpr/screens'),
      '@store': path.resolve(__dirname, './src/modules/qpr/store'),
      '@utils': path.resolve(__dirname, './src/modules/qpr/utils'),
      '@types': path.resolve(__dirname, './src/modules/qpr/types'),
    },
  },
  server: {
    port: 3000,
    open: true,
    // proxy: {
    // '/api': {
    //     target: 'http://localhost:8077', 
    //     changeOrigin: true,
    //     secure: false,
    //     rewrite: (path) => path.replace(/^\/api/, ''),
    //   },
    // },
    //   '/api': {
    //     target: 'https://172.16.69.85:8082',
    //     changeOrigin: true,
    //     secure: false,
    //   },
    //   '/ldap': {
    //     target: 'https://172.16.69.85:8082',
    //     changeOrigin: true,
    //     secure: false,
    //   },
    //   '/admin/api': {
    //     target: 'https://172.16.69.85:8082',
    //     changeOrigin: true,
    //     secure: false,
    //   },
    // },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    minify: 'terser',
    terserOptions: {
      compress: {
        drop_console: false,
        pure_funcs: ['console.log'],
        drop_debugger: true,
      },
      format: {
        comments: false,
      },
    },
    rollupOptions: {
      output: {
        manualChunks: {
          vendor: ['react', 'react-dom'],
          primereact: ['primereact'],
          router: ['react-router-dom'],
        },
      },
    },
  },
  css: {
    preprocessorOptions: {
      scss: {
        // Add src directory to includePaths so we can use relative imports from src
        includePaths: [path.resolve(__dirname, './src')],
      },
    },
  },
})