const mongoose = require('mongoose');
const Slot = require('../models/Slot');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { ROLES, SLOT_STATUS } = require('../utils/constants');

const parseDateField = (value, field) => {
  if (typeof value !== 'string' && typeof value !== 'number') {
    throw new ApiError(400, `${field} is required (ISO 8601 date-time, e.g. 2026-12-20T10:00:00+05:30)`);
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) throw new ApiError(400, `${field} is not a valid date-time`);
  return date;
};

const assertValidId = (id) => {
  if (!mongoose.isValidObjectId(id)) throw new ApiError(400, 'Invalid slot id');
};

const assertValidRange = (start, end) => {
  if (start <= new Date()) throw new ApiError(400, 'startTime must be in the future');
  if (end <= start) throw new ApiError(400, 'endTime must be after startTime');
};

// A recruiter cannot have two overlapping slots.
const assertNoOverlap = async (recruiterId, start, end, excludeId = null) => {
  const query = {
    recruiter: recruiterId,
    startTime: { $lt: end },
    endTime: { $gt: start },
  };
  if (excludeId) query._id = { $ne: excludeId };
  if (await Slot.exists(query)) {
    throw new ApiError(409, 'This slot overlaps with one of your existing slots');
  }
};

const createSlot = asyncHandler(async (req, res) => {
  const { title, notes } = req.body || {};
  const startTime = parseDateField(req.body?.startTime, 'startTime');
  const endTime = parseDateField(req.body?.endTime, 'endTime');
  assertValidRange(startTime, endTime);
  await assertNoOverlap(req.user._id, startTime, endTime);

  const slot = await Slot.create({
    recruiter: req.user._id,
    title: typeof title === 'string' && title.trim() ? title : undefined,
    notes: typeof notes === 'string' ? notes : undefined,
    startTime,
    endTime,
  });

  res.status(201).json({ success: true, slot });
});

// CANDIDATE: upcoming AVAILABLE slots (computed live from the DB).
// RECRUITER: all of their own slots, optionally filtered by ?status=
const listSlots = asyncHandler(async (req, res) => {
  let filter;
  let query;

  if (req.user.role === ROLES.CANDIDATE) {
    filter = { status: SLOT_STATUS.AVAILABLE, startTime: { $gt: new Date() } };
    query = Slot.find(filter).populate('recruiter', 'name email');
  } else {
    filter = { recruiter: req.user._id };
    if (req.query.status) {
      const status = String(req.query.status).toUpperCase();
      if (!Object.values(SLOT_STATUS).includes(status)) {
        throw new ApiError(400, `status must be one of: ${Object.values(SLOT_STATUS).join(', ')}`);
      }
      filter.status = status;
    }
    query = Slot.find(filter).populate('bookedBy', 'name email');
  }

  const slots = await query.sort({ startTime: 1 });
  res.json({ success: true, count: slots.length, slots });
});

const getSlot = asyncHandler(async (req, res) => {
  assertValidId(req.params.id);
  const slot = await Slot.findById(req.params.id)
    .populate('recruiter', 'name email')
    .populate('bookedBy', 'name email');
  if (!slot) throw new ApiError(404, 'Slot not found');

  if (req.user.role === ROLES.RECRUITER) {
    if (!slot.recruiter._id.equals(req.user._id)) throw new ApiError(404, 'Slot not found');
  } else {
    const isOwnBooking = slot.bookedBy && slot.bookedBy._id.equals(req.user._id);
    if (slot.status !== SLOT_STATUS.AVAILABLE && !isOwnBooking) {
      throw new ApiError(404, 'Slot not found');
    }
    // Candidates must not see other people's details.
    slot.bookedBy = undefined;
  }

  res.json({ success: true, slot });
});

// Loads a slot owned by the logged-in recruiter or throws 404.
const getOwnedSlot = async (id, recruiterId) => {
  assertValidId(id);
  const slot = await Slot.findOne({ _id: id, recruiter: recruiterId });
  if (!slot) throw new ApiError(404, 'Slot not found');
  return slot;
};

const updateSlot = asyncHandler(async (req, res) => {
  const slot = await getOwnedSlot(req.params.id, req.user._id);
  if (slot.status !== SLOT_STATUS.AVAILABLE) {
    throw new ApiError(409, 'A booked slot cannot be modified');
  }

  const body = req.body || {};
  const startTime = body.startTime !== undefined ? parseDateField(body.startTime, 'startTime') : slot.startTime;
  const endTime = body.endTime !== undefined ? parseDateField(body.endTime, 'endTime') : slot.endTime;
  assertValidRange(startTime, endTime);
  await assertNoOverlap(req.user._id, startTime, endTime, slot._id);

  const update = { startTime, endTime };
  if (typeof body.title === 'string' && body.title.trim()) update.title = body.title;
  if (typeof body.notes === 'string') update.notes = body.notes;

  // Atomic: only update if the slot is still AVAILABLE (nobody booked it meanwhile).
  const updated = await Slot.findOneAndUpdate(
    { _id: slot._id, status: SLOT_STATUS.AVAILABLE },
    update,
    { new: true, runValidators: true }
  );
  if (!updated) throw new ApiError(409, 'Slot was booked in the meantime and cannot be modified');

  res.json({ success: true, slot: updated });
});

const deleteSlot = asyncHandler(async (req, res) => {
  const slot = await getOwnedSlot(req.params.id, req.user._id);
  if (slot.status !== SLOT_STATUS.AVAILABLE) {
    throw new ApiError(409, 'A booked slot cannot be deleted');
  }

  const result = await Slot.deleteOne({ _id: slot._id, status: SLOT_STATUS.AVAILABLE });
  if (result.deletedCount === 0) {
    throw new ApiError(409, 'Slot was booked in the meantime and cannot be deleted');
  }

  res.json({ success: true, message: 'Slot deleted' });
});

module.exports = { createSlot, listSlots, getSlot, updateSlot, deleteSlot };
