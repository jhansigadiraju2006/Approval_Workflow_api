const env = require('./src/config/env');
const app = require('./src/app');
const connectDB = require('./src/config/db');

const start = async () => {
  await connectDB(env.mongoUri);
  app.listen(env.port, () => {
    console.log(`Server running in ${env.nodeEnv} mode on port ${env.port}`);
  });
};

start().catch((err) => {
  console.error('Failed to start server:', err.message);
  process.exit(1);
});
