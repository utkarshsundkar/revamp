import mongoose, { Schema } from "mongoose";

const partnerRequestSchema = new mongoose.Schema(
  {
    fromUser: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
    },
    toUser: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
    },
    status: {
      type: String,
      enum: ["pending", "accepted", "rejected"],
      default: "pending",
    },
    message: {
      type: String,
      default: "",
    },
  },
  {
    timestamps: true,
  }
);

partnerRequestSchema.index({ fromUser: 1, toUser: 1 }, { unique: true });

export const PartnerRequest = mongoose.model("PartnerRequest", partnerRequestSchema);
