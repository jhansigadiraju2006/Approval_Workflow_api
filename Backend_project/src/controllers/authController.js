const bcrypt = require('bcryptjs');
const User = require('../models/User');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { signToken } = require('../utils/token');
const { ROLES } = require('../utils/constants');

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const register = asyncHandler(async (req, res) => {
  const { name, email, password, role } = req.body || {};

  if (typeof name !== 'string' || !name.trim()) throw new ApiError(400, 'Name is required');
  if (typeof email !== 'string' || !EMAIL_REGEX.test(email.trim())) {
    throw new ApiError(400, 'A valid email is required');
  }
  if (typeof password !== 'string' || password.length < 6) {
    throw new ApiError(400, 'Password must be at least 6 characters');
  }
  const normalizedRole = typeof role === 'string' ? role.trim().toUpperCase() : '';
  if (!Object.values(ROLES).includes(normalizedRole)) {
    throw new ApiError(400, `Role must be one of: ${Object.values(ROLES).join(', ')}`);
  }

  const normalizedEmail = email.trim().toLowerCase();
  if (await User.exists({ email: normalizedEmail })) {
    throw new ApiError(409, 'Email is already registered');
  }

  const hashed = await bcrypt.hash(password, 10);
  const user = await User.create({
    name: name.trim(),
    email: normalizedEmail,
    password: hashed,
    role: normalizedRole,
  });

  res.status(201).json({ success: true, token: signToken(user), user });
});

const login = asyncHandler(async (req, res) => {
  const { email, password } = req.body || {};
  if (typeof email !== 'string' || typeof password !== 'string' || !email || !password) {
    throw new ApiError(400, 'Email and password are required');
  }

  const user = await User.findOne({ email: email.trim().toLowerCase() }).select('+password');
  const valid = user && (await bcrypt.compare(password, user.password));
  if (!valid) throw new ApiError(401, 'Invalid email or password');

  res.json({ success: true, token: signToken(user), user });
});

const getMe = asyncHandler(async (req, res) => {
  res.json({ success: true, user: req.user });
});

module.exports = { register, login, getMe };
