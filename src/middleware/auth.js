const jwt = require('jsonwebtoken');
const User = require('../models/User');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { jwtSecret } = require('../config/env');

// Verifies the JWT and loads the user from the database.
const protect = asyncHandler(async (req, res, next) => {
  const header = req.headers.authorization || '';
  const [scheme, token] = header.split(' ');

  if (scheme !== 'Bearer' || !token) {
    throw new ApiError(401, 'Authentication required. Provide a Bearer token.');
  }

  const decoded = jwt.verify(token, jwtSecret); // JsonWebTokenError handled globally
  const user = await User.findById(decoded.id);
  if (!user) throw new ApiError(401, 'User belonging to this token no longer exists');

  req.user = user;
  next();
});

// Role-based access control. Must be used after `protect`.
const authorize = (...roles) => (req, res, next) => {
  if (!req.user || !roles.includes(req.user.role)) {
    return next(new ApiError(403, `Access denied. Allowed role(s): ${roles.join(', ')}`));
  }
  next();
};

module.exports = { protect, authorize };
