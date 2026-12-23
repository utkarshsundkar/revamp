package com.example.poseexercise.data.plan

import android.content.Context
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.poseexercise.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Object containing constants related to exercise data and Cloudflare R2 image URLs
 */
object Constants {
    private const val R2_BASE_URL = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/cards/"

    fun getExerciseList(): List<Exercise> {
        val cardsBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/cards/"
        val pilatesBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/pilates-cards/"
        return listOf(
            Exercise(
                id = 1,
                name = "Push up",
                image = R.drawable.card_r2_pushup1,
                calorie = 3.2,
                level = "Intermediate",
                imageUrl = "${cardsBase}pushup.png"
            ),
            Exercise(
                id = 2,
                name = "Lunge",
                image = R.drawable.card_r2_lunges2,
                calorie = 3.0,
                level = "Beginner",
                imageUrl = "${cardsBase}Lunges2.png"
            ),
            Exercise(
                id = 3,
                name = "Squat",
                image = R.drawable.card_r2_squat2,
                calorie = 3.8,
                level = "Beginner",
                imageUrl = "${cardsBase}squat2.png"
            ),
            Exercise(
                id = 4,
                name = "Crunches",
                image = R.drawable.card_r2_crunches1,
                calorie = 5.0,
                level = "Advance",
                imageUrl = "${cardsBase}Crunches1.png"
            ),
            Exercise(
                id = 5,
                name = "Jumping Jacks",
                image = R.drawable.card_r2_pushup1,
                calorie = 3.5,
                level = "Beginner",
                imageUrl = "${cardsBase}jj1.png"
            ),
            Exercise(
                id = 6,
                name = "Glute Bridge",
                image = R.drawable.card_r2_pushup1,
                calorie = 4.5,
                level = "Beginner",
                imageUrl = "${cardsBase}GB1.png"
            ),
            Exercise(
                id = 7,
                name = "Mountain Climbers",
                image = R.drawable.card_r2_pushup1,
                calorie = 6.0,
                level = "Intermediate",
                imageUrl = "${pilatesBase}mountainclimbers1.png"
            ),
            Exercise(
                id = 8,
                name = "High Knees",
                image = R.drawable.card_r2_pushup1,
                calorie = 5.5,
                level = "Intermediate",
                imageUrl = "${cardsBase}HN1.png"
            ),
            Exercise(
                id = 9,
                name = "Froggers",
                image = R.drawable.card_r2_pushup1,
                calorie = 6.5,
                level = "Intermediate",
                imageUrl = "${cardsBase}Froggers1.png"
            ),
            Exercise(
                id = 10,
                name = "Cat-Cow",
                image = R.drawable.card_r2_pushup1,
                calorie = 2.5,
                level = "Beginner",
                imageUrl = "${pilatesBase}Cat-Cow1.png"
            ),
            Exercise(
                id = 11,
                name = "Plank",
                image = R.drawable.card_r2_pushup1,
                calorie = 4.0,
                level = "Beginner",
                imageUrl = "${cardsBase}Plank.png"
            ),
            Exercise(
                id = 12,
                name = "Shoulder Press",
                image = R.drawable.card_shoulder_press,
                calorie = 5.5,
                level = "Intermediate"
            ),
            Exercise(
                id = 13,
                name = "Tree Yoga",
                image = R.drawable.card_tree_yoga,
                calorie = 2.5,
                level = "Beginner"
            )
        )
    }

    /**
     * Preloads and disk-caches all exercise card images (including slideshow variants) at once so they load instantly.
     */
    fun preloadExerciseImages(context: Context) {
        val appContext = context.applicationContext
        val cardsBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/cards/"
        val pilatesBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/pilates-cards/"
        val allUrls = listOf(
            "${cardsBase}pushup.png", "${cardsBase}Pushup2.png",
            "${cardsBase}Lunges1.png", "${cardsBase}Lunges2.png",
            "${cardsBase}squat1.png", "${cardsBase}squat2.png",
            "${cardsBase}Crunches1.png", "${cardsBase}Crunches2.png",
            "${cardsBase}jj1.png", "${cardsBase}jj2.png",
            "${cardsBase}GB1.png", "${cardsBase}GB2.png",
            "${pilatesBase}mountainclimbers1.png", "${pilatesBase}mountainclimbers2.png",
            "${cardsBase}Froggers1.png", "${cardsBase}Froggers2.png",
            "${pilatesBase}Cat-Cow1.png", "${pilatesBase}Cat-Cow2.png",
            "${cardsBase}Plank.png"
        )
        CoroutineScope(Dispatchers.IO).launch {
            allUrls.forEach { url ->
                try {
                    Glide.with(appContext)
                        .downloadOnly()
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .load(url)
                        .submit()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}