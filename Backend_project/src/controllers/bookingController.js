const mongoose = require('mongoose');
const Booking = require('../models/Booking');
const Slot = require('../models/Slot');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { completePastBookings } = require('../services/bookingService');
const { SLOT_STATUS, BOOKING_STATUS } = require('../utils/constants');

const ACTIVE_RULE_MESSAGE =
  'You already have an active interview slot. Cancel it before booking another one.';

const populateBooking = (query) =>
  query
    .populate('slot', 'title notes startTime endTime status')
    .populate('recruiter', 'name email')
    .populate('candidate', 'name email');

// POST /api/bookings  { slotId }
const createBooking = asyncHandler(async (req, res) => {
  const { slotId } = req.body || {};
  if (!mongoose.isValidObjectId(slotId)) throw new ApiError(400, 'A valid slotId is required');

  const candidateId = req.user._id;
  await completePastBookings({ candidate: candidateId });

  // 1. Business rule: reject if the candidate already has an active booking.
  if (await Booking.exists({ candidate: candidateId, status: BOOKING_STATUS.ACTIVE })) {
    throw new ApiError(409, ACTIVE_RULE_MESSAGE);
  }

  // 2. Atomically claim the slot (only one request can flip AVAILABLE -> BOOKED).
  const slot = await Slot.findOneAndUpdate(
    { _id: slotId, status: SLOT_STATUS.AVAILABLE, startTime: { $gt: new Date() } },
    { status: SLOT_STATUS.BOOKED, bookedBy: candidateId },
    { new: true }
  );
  if (!slot) {
    const exists = await Slot.exists({ _id: slotId });
    if (!exists) throw new ApiError(404, 'Slot not found');
    throw new ApiError(409, 'Slot is not available for booking');
  }

  // 3. Create the booking. The unique partial index on { candidate } protects against
  //    two parallel requests from the same candidate slipping past step 1.
  let booking;
  try {
    booking = await Booking.create({
      candidate: candidateId,
      recruiter: slot.recruiter,
      slot: slot._id,
      slotEndTime: slot.endTime,
    });
  } catch (err) {
    // Roll back the slot claim so it becomes available again.
    await Slot.updateOne(
      { _id: slot._id, bookedBy: candidateId },
      { status: SLOT_STATUS.AVAILABLE, bookedBy: null }
    );
    if (err.code === 11000) throw new ApiError(409, ACTIVE_RULE_MESSAGE);
    throw err;
  }

  booking = await populateBooking(Booking.findById(booking._id));
  res.status(201).json({ success: true, message: 'Slot booked successfully', booking });
});

// GET /api/bookings/my  – all bookings of the logged-in candidate
const getMyBookings = asyncHandler(async (req, res) => {
  await completePastBookings({ candidate: req.user._id });
  const bookings = await populateBooking(
    Booking.find({ candidate: req.user._id }).sort({ createdAt: -1 })
  );
  res.json({ success: true, count: bookings.length, bookings });
});

// GET /api/bookings/my/active – current booking status (null when none)
const getMyActiveBooking = asyncHandler(async (req, res) => {
  await completePastBookings({ candidate: req.user._id });
  const booking = await populateBooking(
    Booking.findOne({ candidate: req.user._id, status: BOOKING_STATUS.ACTIVE })
  );
  res.json({ success: true, hasActiveBooking: Boolean(booking), booking: booking || null });
});

// PATCH /api/bookings/:id/cancel
const cancelBooking = asyncHandler(async (req, res) => {
  const { id } = req.params;
  if (!mongoose.isValidObjectId(id)) throw new ApiError(400, 'Invalid booking id');

  await completePastBookings({ candidate: req.user._id });

  const booking = await Booking.findOneAndUpdate(
    { _id: id, candidate: req.user._id, status: BOOKING_STATUS.ACTIVE },
    { status: BOOKING_STATUS.CANCELLED, cancelledAt: new Date() },
    { new: true }
  );

  if (!booking) {
    const existing = await Booking.findOne({ _id: id, candidate: req.user._id });
    if (!existing) throw new ApiError(404, 'Booking not found');
    throw new ApiError(409, `Booking is already ${existing.status.toLowerCase()}`);
  }

  // Free the slot so other candidates can book it.
  await Slot.updateOne(
    { _id: booking.slot, bookedBy: req.user._id },
    { status: SLOT_STATUS.AVAILABLE, bookedBy: null }
  );

  const populated = await populateBooking(Booking.findById(booking._id));
  res.json({ success: true, message: 'Booking cancelled', booking: populated });
});

// GET /api/bookings  – RECRUITER: all bookings made on their slots (?status= optional)
const getRecruiterBookings = asyncHandler(async (req, res) => {
  await completePastBookings({ recruiter: req.user._id });

  const filter = { recruiter: req.user._id };
  if (req.query.status) {
    const status = String(req.query.status).toUpperCase();
    if (!Object.values(BOOKING_STATUS).includes(status)) {
      throw new ApiError(400, `status must be one of: ${Object.values(BOOKING_STATUS).join(', ')}`);
    }
    filter.status = status;
  }

  const bookings = await populateBooking(Booking.find(filter).sort({ createdAt: -1 }));
  res.json({ success: true, count: bookings.length, bookings });
});

module.exports = {
  createBooking,
  getMyBookings,
  getMyActiveBooking,
  cancelBooking,
  getRecruiterBookings,
};
