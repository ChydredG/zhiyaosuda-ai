module.exports = {
  preset: '@vue/cli-plugin-unit-jest',
  // Element Plus 间接依赖的 VueUse 使用 ESM 发布，测试时需要交给 Babel 转译。
  transformIgnorePatterns: ['/node_modules/(?!(?:@vueuse|element-plus)/)']
}
