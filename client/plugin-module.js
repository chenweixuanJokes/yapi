// 注册内置导入/导出插件到 plugin hooks（纯 CJS 链，vite commonjs include exts 转）。
// import-postman/har/yapi-json 含 ESM import + nested require(generate-schema)，暂不注册（混合模块兼容性）。
module.exports = {
  'import-swagger': { module: require('../exts/yapi-plugin-import-swagger/client.js') },
  'export-data': { module: require('../exts/yapi-plugin-export-data/client.js') },
  'export-swagger2-data': { module: require('../exts/yapi-plugin-export-swagger2-data/client.js') },
};
