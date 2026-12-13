import { resolve } from 'path';

import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv } from 'vite';

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
	const env = loadEnv(mode, process.cwd(), '');
	return {
		plugins: [react()],
		resolve: {
			alias: { '@': resolve(__dirname, 'src') },
		},
		server: {
			port: Number(env.VITE_PORT) || 5173,
			// The app calls /api; in development that is forwarded to the Spring backend.
			proxy: {
				'/api': {
					target: env.VITE_BACKEND_URL || 'http://localhost:8080',
					changeOrigin: true,
				},
			},
		},
		build: {
			outDir: 'build',
			sourcemap: true,
			rollupOptions: {
				output: {
					manualChunks: {
						react: ['react', 'react-dom', 'react-router-dom'],
						mui: ['@mui/material', '@mui/icons-material', '@emotion/react', '@emotion/styled'],
						redux: ['@reduxjs/toolkit', 'react-redux'],
					},
				},
			},
		},
		test: {
			globals: true,
			environment: 'jsdom',
			setupFiles: './src/setupTests.js',
			include: ['src/**/*.test.{js,jsx}'],
		},
	};
});
