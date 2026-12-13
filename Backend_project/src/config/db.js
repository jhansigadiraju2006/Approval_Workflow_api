const mongoose = require('mongoose');

const connectDB = async (uri) => {
  mongoose.set('strictQuery', true);
  await mongoose.connect(uri);

  // Make sure every registered model has its indexes built. The unique partial
  // indexes are what guarantee the "one active slot per candidate" rule even
  // under concurrent requests.
  await Promise.all(Object.values(mongoose.models).map((model) => model.init()));

  console.log(`MongoDB connected: ${mongoose.connection.host}/${mongoose.connection.name}`);
};

module.exports = connectDB;
