const router = require('express').Router();
const ctrl = require('../controllers/slotController');
const { protect, authorize } = require('../middleware/auth');
const { ROLES } = require('../utils/constants');

router.use(protect);

router.get('/', ctrl.listSlots); // both roles, behaviour depends on role
router.get('/:id', ctrl.getSlot); // both roles

router.post('/', authorize(ROLES.RECRUITER), ctrl.createSlot);
router.put('/:id', authorize(ROLES.RECRUITER), ctrl.updateSlot);
router.delete('/:id', authorize(ROLES.RECRUITER), ctrl.deleteSlot);

module.exports = router;
