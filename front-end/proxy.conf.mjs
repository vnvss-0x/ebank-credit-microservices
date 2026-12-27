export default {
  '/api/**': {
    target: 'http://127.0.0.1:9080',
    changeOrigin: true,
    rewrite: (requestPath) => requestPath.replace(/^\/api(?=\/|$)/, ''),
  },
};
