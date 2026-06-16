package com.example.data

import kotlinx.coroutines.flow.Flow

class GramoRepository(private val dao: GramoDao) {
    val allPosts: Flow<List<PostEntity>> = dao.getAllPosts()
    val profile: Flow<ProfileEntity?> = dao.getProfile()
    val allFollows: Flow<List<FollowEntity>> = dao.getAllFollows()

    fun getPostById(postId: Int): Flow<PostEntity?> = dao.getPostById(postId)
    fun getCommentsForPost(postId: Int): Flow<List<CommentEntity>> = dao.getCommentsForPost(postId)

    suspend fun followUser(username: String) = dao.insertFollow(FollowEntity(followedUsername = username))
    suspend fun unfollowUser(username: String) = dao.deleteFollow(FollowEntity(followedUsername = username))

    suspend fun insertPost(post: PostEntity) = dao.insertPost(post)
    suspend fun updatePost(post: PostEntity) = dao.updatePost(post)
    suspend fun deletePost(post: PostEntity) = dao.deletePost(post)

    suspend fun addComment(comment: CommentEntity) = dao.insertComment(comment)
    suspend fun updateProfile(profile: ProfileEntity) = dao.insertProfile(profile)

    val allCallLogs: Flow<List<CallLogEntity>> = dao.getAllCallLogs()
    suspend fun insertCallLog(callLog: CallLogEntity) = dao.insertCallLog(callLog)
    suspend fun clearAllCallLogs() = dao.clearAllCallLogs()
}
