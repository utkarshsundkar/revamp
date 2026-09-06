import mongoose from "mongoose";

const workoutSchema = new mongoose.Schema(
    {
        userId: {
            type: mongoose.Schema.Types.ObjectId,
            ref: "User",
            required: true,
        },
        workout_name: {
            type: String,
            required: true,
        },
        total_exercises: {
            type: Number,
            default: 0,
        },
        perfect_exercises: {
            type: Number,
            default: 0,
        },
        is_perfect: {
            type: Boolean,
            default: false,
        },
        duration_seconds: {
            type: Number,
            default: 0,
        },
        calories_burned: {
            type: Number,
            default: 0,
        },
        intensity_score: {
            type: Number,
            default: 0,
            min: 0,
            max: 100,
        },
        origin: {
            type: String,
            enum: ['home', 'partner', 'cards', 'bodyfocus', 'quick', 'custom'],
            default: 'home',
        },
        exercises: [{
            type: mongoose.Schema.Types.ObjectId,
            ref: "Exercise",
        }],
    },
    { timestamps: true }
);

workoutSchema.index({ userId: 1, createdAt: -1 });

const Workout = mongoose.model("Workout", workoutSchema);

export default Workout;
