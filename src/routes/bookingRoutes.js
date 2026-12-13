const router = require('express').Router();
const ctrl = require('../controllers/bookingController');
const { protect, authorize } = require('../middleware/auth');
const { ROLES } = require('../utils/constants');

router.use(protect);

// CANDIDATE
router.post('/', authorize(ROLES.CANDIDATE), ctrl.createBooking);
router.get('/my', authorize(ROLES.CANDIDATE), ctrl.getMyBookings);
router.get('/my/active', authorize(ROLES.CANDIDATE), ctrl.getMyActiveBooking);
router.patch('/:id/cancel', authorize(ROLES.CANDIDATE), ctrl.cancelBooking);

// RECRUITER
router.get('/', authorize(ROLES.RECRUITER), ctrl.getRecruiterBookings);

module.exports = router;
