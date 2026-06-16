package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [PostEntity::class, CommentEntity::class, ProfileEntity::class, FollowEntity::class, CallLogEntity::class], version = 3, exportSchema = false)
abstract class GramoDatabase : RoomDatabase() {
    abstract fun gramoDao(): GramoDao

    companion object {
        @Volatile
        private var INSTANCE: GramoDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): GramoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GramoDatabase::class.java,
                    "gramo_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(GramoDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class GramoDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.gramoDao())
                }
            }
        }

        suspend fun populateDatabase(dao: GramoDao) {
            // Seed a default profile
            dao.insertProfile(
                ProfileEntity(
                    id = 1,
                    username = "pixel_stylist",
                    displayName = "Sienna Stone",
                    bio = "🎨 Creator & Digital Storyteller\n✈️ Spreading aesthetics through code\n🖤 Gramo is my favorite sandbox app!",
                    avatarSeed = 75,
                    followersCount = 2840,
                    followingCount = 492
                )
            )

            val baseTime = System.currentTimeMillis()

            // Seed 4 outstanding visual posts using generated images
            val post1 = PostEntity(
                id = 1,
                authorName = "neon_nomad",
                authorSubtitle = "Shibuya City, Tokyo",
                authorAvatarSeed = 12,
                caption = "Rainy Shibuya neon nights. Reflecting on a futuristic city skyline from the coffee shop alley. 🌧️☕✨\n#cyberpunk #tokyo #gramo #vibe",
                timestamp = baseTime - 120_000, // 2 mins ago
                imageResName = "img_feed_travel_1781632206577",
                filterType = "Original",
                likesCount = 89,
                isLiked = true,
                location = "Tokyo, Japan"
            )

            val post2 = PostEntity(
                id = 2,
                authorName = "sienna_designs",
                authorSubtitle = "Contemporary Art Space",
                authorAvatarSeed = 75,
                caption = "Clean geometric arcs and pastels. Today's mood is soft, curves and quiet gallery walks. 🌸🎨🏛️\n#minimalist #abstract #interior #artinspiration",
                timestamp = baseTime - (15 * 60 * 1000), // 15 mins ago
                imageResName = "img_feed_art_1781632311803",
                filterType = "Warm Amber",
                likesCount = 42,
                isLiked = false,
                location = "Art Gallery"
            )

            val post3 = PostEntity(
                id = 3,
                authorName = "kai.streetwear",
                authorSubtitle = "Industrial district",
                authorAvatarSeed = 56,
                caption = "High contrast, drop shoulders, cold concrete. Black and white street aesthetics for the winter line drop. ⛓️👕💨\n#streetstyle #ootd #urbanoutfit #monochrome",
                timestamp = baseTime - (2 * 60 * 60 * 1000), // 2 hours ago
                imageResName = "img_feed_fashion_1781632296185",
                filterType = "Noir",
                likesCount = 128,
                isLiked = false,
                location = "Concrete Paradise"
            )

            val post4 = PostEntity(
                id = 4,
                authorName = "nature_zen",
                authorSubtitle = "Sunset cove",
                authorAvatarSeed = 89,
                caption = "A quiet sunset escape on empty shores. Warm trade winds and palm leaves swaying silently. 🌴🌅🍃\n#paradise #sunset #naturephotography #goldenhour",
                timestamp = baseTime - (12 * 60 * 60 * 1000), // 12 hours ago
                imageResName = "img_feed_nature_1781632280970",
                filterType = "Warm Amber",
                likesCount = 245,
                isLiked = false,
                location = "Maldives Beach"
            )

            // Seed comments
            dao.insertPost(post1)
            dao.insertPost(post2)
            dao.insertPost(post3)
            dao.insertPost(post4)

            // Seed initial follows
            dao.insertFollow(FollowEntity(followerId = 1, followedUsername = "neon_nomad"))
            dao.insertFollow(FollowEntity(followerId = 1, followedUsername = "sienna_designs"))

            dao.insertComment(CommentEntity(postId = 1, commenterName = "wanderlust_jen", commenterAvatarSeed = 3, commentText = "This neon is unreal! What camera did you use?", timestamp = baseTime - 60_000))
            dao.insertComment(CommentEntity(postId = 1, commenterName = "cyber_shane", commenterAvatarSeed = 8, commentText = "Feels straight out of a movie! 🔥", timestamp = baseTime - 30_000))

            dao.insertComment(CommentEntity(postId = 2, commenterName = "architect_vince", commenterAvatarSeed = 21, commentText = "Love the pastel color scheme, highly aesthetic!", timestamp = baseTime - 400_000))

            dao.insertComment(CommentEntity(postId = 4, commenterName = "travel_bug", commenterAvatarSeed = 66, commentText = "Literal heaven. Adding this cove to my bucket list NOW.", timestamp = baseTime - 1000_000))

            // Seed Call Logs (with video calls and voice calls)
            dao.insertCallLog(CallLogEntity(opponentUsername = "sienna_designs", isVideo = true, isIncoming = true, duration = "02:18", timestamp = baseTime - 3600_000))
            dao.insertCallLog(CallLogEntity(opponentUsername = "neon_nomad", isVideo = true, isIncoming = false, duration = "Missed", timestamp = baseTime - 10800_000))
            dao.insertCallLog(CallLogEntity(opponentUsername = "nature_zen", isVideo = false, isIncoming = true, duration = "05:40", timestamp = baseTime - 18000_000))
        }
    }
}
