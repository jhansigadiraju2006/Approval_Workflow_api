const ROLES = Object.freeze({
  CANDIDATE: 'CANDIDATE',
  RECRUITER: 'RECRUITER',
});

const SLOT_STATUS = Object.freeze({
  AVAILABLE: 'AVAILABLE',
  BOOKED: 'BOOKED',
});

const BOOKING_STATUS = Object.freeze({
  ACTIVE: 'ACTIVE',
  CANCELLED: 'CANCELLED',
  COMPLETED: 'COMPLETED',
});

module.exports = { ROLES, SLOT_STATUS, BOOKING_STATUS };
