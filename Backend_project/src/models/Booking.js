const mongoose = require('mongoose');
const { BOOKING_STATUS } = require('../utils/constants');

const bookingSchema = new mongoose.Schema(
  {
    candidate: { type: mongoose.Schema.Types.ObjectId, ref: 'User', required: true },
    recruiter: { type: mongoose.Schema.Types.ObjectId, ref: 'User', required: true, index: true },
    slot: { type: mongoose.Schema.Types.ObjectId, ref: 'Slot', required: true },
    // Denormalised so bookings can be auto-completed with a single updateMany.
    slotEndTime: { type: Date, required: true },
    status: { type: String, enum: Object.values(BOOKING_STATUS), default: BOOKING_STATUS.ACTIVE },
    cancelledAt: { type: Date, default: null },
  },
  { timestamps: true }
);

// CRITICAL BUSINESS RULE enforced at database level:
// a candidate can have only ONE active booking at a time ...
bookingSchema.index(
  { candidate: 1 },
  {
    unique: true,
    partialFilterExpression: { status: BOOKING_STATUS.ACTIVE },
    name: 'one_active_booking_per_candidate',
  }
);
// ... and a slot can have only ONE active booking.
bookingSchema.index(
  { slot: 1 },
  {
    unique: true,
    partialFilterExpression: { status: BOOKING_STATUS.ACTIVE },
    name: 'one_active_booking_per_slot',
  }
);

module.exports = mongoose.model('Booking', bookingSchema);
