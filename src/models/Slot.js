const mongoose = require('mongoose');
const { SLOT_STATUS } = require('../utils/constants');

const slotSchema = new mongoose.Schema(
  {
    recruiter: { type: mongoose.Schema.Types.ObjectId, ref: 'User', required: true, index: true },
    title: { type: String, trim: true, maxlength: 150, default: 'Interview' },
    notes: { type: String, trim: true, maxlength: 500, default: '' },
    startTime: { type: Date, required: [true, 'startTime is required'] },
    endTime: { type: Date, required: [true, 'endTime is required'] },
    status: { type: String, enum: Object.values(SLOT_STATUS), default: SLOT_STATUS.AVAILABLE },
    bookedBy: { type: mongoose.Schema.Types.ObjectId, ref: 'User', default: null },
  },
  { timestamps: true }
);

slotSchema.index({ status: 1, startTime: 1 });

module.exports = mongoose.model('Slot', slotSchema);
