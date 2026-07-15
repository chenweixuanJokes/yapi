import './application/api'; // 最先加载：把 axios 拦截器挂到默认实例
import './styles/common.scss';
import './styles/theme.less';
import { ConfigProvider, App as AntdApp } from 'antd';
import './plugin';
import React from 'react';
import { createRoot } from 'react-dom/client';
import App from './Application';
import { Provider } from 'react-redux';
import createStore from './reducer/create';

// antd 5 中文化（替代 LocaleProvider）
import zhCN from 'antd/locale/zh_CN';

const store = createStore();
const container = document.getElementById('yapi');
const root = createRoot(container);

// 临时 ErrorBoundary：捕获 React 渲染错误并显示在 DOM（验收调试用）
class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, error: null, info: null };
  }
  static getDerivedStateFromError(error) {
    return { hasError: true, error };
  }
  componentDidCatch(error, info) {
    this.setState({ info });
    // eslint-disable-next-line no-console
    console.error('[ErrorBoundary]', error, info);
  }
  render() {
    if (this.state.hasError) {
      return (
        <div style={{ padding: 24, color: 'red', whiteSpace: 'pre-wrap', fontFamily: 'monospace' }}>
          <h2>React 渲染错误</h2>
          <div>{String(this.state.error && this.state.error.message)}</div>
          <div>{String(this.state.error && this.state.error.stack)}</div>
          <div>{String(this.state.info && this.state.info.componentStack)}</div>
        </div>
      );
    }
    return this.props.children;
  }
}

root.render(
  <Provider store={store}>
    <ErrorBoundary>
      <ConfigProvider locale={zhCN}>
        <AntdApp>
          <App />
        </AntdApp>
      </ConfigProvider>
    </ErrorBoundary>
  </Provider>
);
