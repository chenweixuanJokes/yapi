import React from 'react';
import { connect } from 'react-redux';
import PropTypes from 'prop-types';
import { Spin } from 'antd';
import { changeMenuItem } from '../reducer/modules/menu';

export function requireAuthentication(Component) {
  return @connect(
    state => {
      return {
        isAuthenticated: state.user.isLogin
      };
    },
    {
      changeMenuItem
    }
  )
  class AuthenticatedComponent extends React.PureComponent {
    constructor(props) {
      super(props);
    }
    static propTypes = {
      isAuthenticated: PropTypes.bool,
      location: PropTypes.object,
      dispatch: PropTypes.func,
      history: PropTypes.object,
      changeMenuItem: PropTypes.func
    };
    UNSAFE_componentWillMount() {
      this.checkAuth();
    }
    UNSAFE_componentWillReceiveProps() {
      this.checkAuth();
    }
    checkAuth() {
      if (!this.props.isAuthenticated) {
        // 有 token 但 isLogin 还未确定（checkLoginState 异步），先不跳转，等 isLogin 更新
        if (typeof localStorage !== 'undefined' && localStorage.getItem('token')) {
          return;
        }
        this.props.history.push('/');
        this.props.changeMenuItem('/');
      }
    }
    render() {
      if (this.props.isAuthenticated) {
        return <div><Component {...this.props} /></div>;
      }
      // 有 token 等 checkLoginState；无 token 已跳转
      return <div style={{ textAlign: 'center', paddingTop: 100 }}><Spin /></div>;
    }
  };
}
