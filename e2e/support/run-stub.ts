/**
 * mock window.crossRequest（运行页发请求依赖的浏览器扩展，E2E 环境无）。
 * postmanLib.js 的 success 回调签名：success(res.body, res.header, data)，resolve 判定 data.res.status。
 */
export const RUN_STUB = `
window.crossRequest = function(options) {
  setTimeout(function() {
    var res = {
      status: 200,
      statusText: 'OK',
      header: { 'content-type': 'application/json' },
      body: '{"code":0,"msg":"e2e mock response"}'
    };
    if (typeof options.success === 'function') {
      options.success(res.body, res.header, { res: res });
    }
  }, 50);
};
`;
