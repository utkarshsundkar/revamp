import { Router } from "express";
import {
  loginUser,
  logoutUser,
  registerUser,
  refreshAccessToken,
  changeCurrentPassword,
  getCurrentUser,
  updateAccountDetails,
  mojoAuthLogin,
  checkEmailExists,
  getLeaderboard,
  activateFreeTrial,
  fixTrialUsers,
  deleteAccount,
  sendPartnerRequest,
  acceptPartnerRequest,
  rejectPartnerRequest,
  getPartnerRequests,
  getPartnerStatus,
  unlinkPartner,
  requestOtp,
  googleAuth
} from "../controllers/user.controller.js";
import { verifyJWT } from "../middlewares/auth.middleware.js";

const router = Router();

router.route("/register").post(registerUser);
router.route("/login").post(loginUser);
router.route("/request-otp").post(requestOtp);
router.route("/auth-mojo").post(mojoAuthLogin);
router.route("/google-auth").post(googleAuth);
router.route("/check-email").post(checkEmailExists);
router.route("/change-password").post(changeCurrentPassword);
router.route("/leaderboard").get(getLeaderboard); // Public leaderboard

//secured routes
router.route("/logout").post(verifyJWT, logoutUser);
router.route("/refresh-token").post(verifyJWT, refreshAccessToken);
router.route("/current-user").get(verifyJWT, getCurrentUser);
router.route("/update-account").patch(verifyJWT, updateAccountDetails);
router.route("/activate-trial").post(verifyJWT, activateFreeTrial);
router.route("/fix-trial-users").post(verifyJWT, fixTrialUsers); // Temporary fix endpoint
router.route("/delete-account").delete(verifyJWT, deleteAccount);
router.route("/:id").delete(verifyJWT, deleteAccount);

// Partner routes
router.route("/send-partner-request").post(verifyJWT, sendPartnerRequest);
router.route("/accept-partner-request/:requestId").post(verifyJWT, acceptPartnerRequest);
router.route("/reject-partner-request/:requestId").post(verifyJWT, rejectPartnerRequest);
router.route("/partner-requests").get(verifyJWT, getPartnerRequests);
router.route("/partner-status").get(verifyJWT, getPartnerStatus);
router.route("/unlink-partner").post(verifyJWT, unlinkPartner);

export default router;
