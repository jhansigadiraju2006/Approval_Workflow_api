const Booking = require('../models/Booking');
const { BOOKING_STATUS } = require('../utils/constants');

// An ACTIVE booking whose slot has already ended is no longer "active":
// mark it COMPLETED so the candidate can book again.
const completePastBookings = (filter = {}) =>
  Booking.updateMany(
    { ...filter, status: BOOKING_STATUS.ACTIVE, slotEndTime: { $lte: new Date() } },
    { status: BOOKING_STATUS.COMPLETED }
  );

module.exports = { completePastBookings };
