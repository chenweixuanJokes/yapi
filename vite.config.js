import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { nodePolyfills } from 'vite-plugin-node-polyfills';
import { transformSync } from '@babel/core';
import path from 'path';

// Vite 构建配置（替代原 ykit 0.6.2 / webpack 2）
// - alias：保留 common / client（与原 webpack.alias.js 一致）
// - dev proxy：/api /ws /mock 转发到 Java 后端 :3000
// - jsAsJsx：原项目所有组件用 .js 写 JSX，Vite 默认不对 .js 解析 JSX，
//   本插件在 transform 阶段把 client/ common/ 下含 JSX 的 .js 当 jsx 转换
export default defineConfig({
  root: '.',
  plugins: [
    // plugin-react 仅处理 .jsx；.js 的 JSX + legacy decorator 由下方 js-as-jsx 用 babel 处理
    react(),
    // polyfill node 内置模块（buffer/process/stream 等）——老库（jsrsasign/swagger-client 等）在浏览器 require('buffer') 等
    nodePolyfills({
      globals: { Buffer: true, global: true, process: true },
    }),
    {
      name: 'js-as-jsx',
      // 业务代码大量用 .js 写 JSX + legacy decorator（@autobind 等）。
      // esbuild 的 decorator 是 stage 3，与 legacy 不兼容；这里用 babel 转换，
      // 配 legacy decorator + class-properties + preset-react。
      enforce: 'pre',
      transform(code, id) {
        if (!id.endsWith('.js')) return null;
        const inScope = /\/(client|common)\//.test(id)
          || /node_modules\/(json-schema-editor-visual|json-schema-editor)/.test(id);
        if (!inScope) return null;
        // 含 JSX 或 decorator 才转
        if (!code.includes('<') && !code.includes('@')) return null;
        try {
          const result = transformSync(code, {
            filename: id,
            babelrc: false,
            configFile: false,
            presets: [
              ['@babel/preset-react', { runtime: 'classic' }],
            ],
            plugins: [
              ['@babel/plugin-proposal-decorators', { legacy: true }],
              ['@babel/plugin-proposal-class-properties', { loose: true }],
              '@babel/plugin-proposal-object-rest-spread',
            ],
            sourceMaps: true,
          });
          if (!result) return null;
          return { code: result.code, map: result.map };
        } catch (e) {
          // 非 JSX/decorator 语法，原样返回
          return null;
        }
      },
    },
  ],
  resolve: {
    alias: {
      common: path.resolve(__dirname, 'common'),
      client: path.resolve(__dirname, 'client'),
      // ykit 把 client/ 作为 context 根，业务代码用裸 'components/X' / 'containers/X' 引用
      components: path.resolve(__dirname, 'client/components'),
      containers: path.resolve(__dirname, 'client/containers'),
      reducer: path.resolve(__dirname, 'client/reducer'),
      application: path.resolve(__dirname, 'client/application'),
      styles: path.resolve(__dirname, 'client/styles'),
    },
    // 允许 import 时省略 .js 扩展名（原项目大量 import './X' 无扩展名）
    extensions: ['.mjs', '.js', '.jsx', '.ts', '.tsx', '.json'],
  },
  esbuild: {
    jsxFactory: 'React.createElement',
    jsxFragment: 'React.Fragment',
  },
  css: {
    preprocessorOptions: {
      less: {
        javascriptEnabled: true,
      },
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:3000', changeOrigin: true },
      '/mock': { target: 'http://localhost:3000', changeOrigin: true },
      '/ws': { target: 'ws://localhost:3000', ws: true, changeOrigin: true },
      '/image': { target: 'http://localhost:3000', changeOrigin: true },
    },
  },
  build: {
    outDir: 'client/dist',
    emptyOutDir: true,
    sourcemap: false,
    chunkSizeWarningLimit: 2000,
    commonjsOptions: {
      // 业务代码 + node_modules 的 CJS 都需处理（React 18 仍是 CJS main）
      include: [/client\/.*\.js$/, /common\/.*\.js$/, /exts\/.*\.js$/, /node_modules/],
      requireReturnsDefault: 'preferred',
      transformMixedEsModules: true,
    },
    rollupOptions: {
      input: path.resolve(__dirname, 'index.html'),
      output: {
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom', 'redux', 'react-redux', 'redux-promise'],
          antd: ['antd', '@ant-design/icons'],
          vendor: ['axios', 'mockjs', 'moment', 'recharts', 'brace'],
        },
      },
    },
  },
});
