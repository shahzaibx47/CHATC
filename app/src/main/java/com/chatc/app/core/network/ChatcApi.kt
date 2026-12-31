
package com.chatc.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

// -----------------------------------------------------------------------------
// Health & Common
// -----------------------------------------------------------------------------

@Serializable
data class HealthResponse(
    val success: Boolean = false,
    val message: String = "",
    val database: String = "",
    val timestamp: String? = null
)

@Serializable
data class AuthResponse(
    val success: Boolean,
    val message: String,
    val user: AuthUserDto
)

@Serializable
data class AuthUserDto(
    val firebaseUid: String,
    val email: String? = null,
    val emailVerified: Boolean = false,
    val name: String? = null
)

@Serializable
data class IceServerDto(
    val urls: List<String> = emptyList(),
    val username: String? = null,
    val credential: String? = null
)

@Serializable
data class IceServersResponse(
    val iceServers: List<IceServerDto> = emptyList()
)

@Serializable
data class ReportRequest(
    val targetId: String? = null,
    val targetType: String? = null,
    val reason: String = "",
    val details: String? = null
)

@Serializable
data class ReportUserRequest(
    val userId: String,
    val reason: String
)

@Serializable
data class ReportGroupRequest(
    val chatId: String,
    val reason: String
)

@Serializable
data class ReportMessageRequest(
    val messageId: String,
    val reason: String
)

// -----------------------------------------------------------------------------
// User & Auth DTOs
// -----------------------------------------------------------------------------

@Serializable
data class PrivacySettingsDto(
    val lastSeen: String = "EVERYONE",
    val online: String = "EVERYONE",
    val profilePhoto: String = "EVERYONE",
    val about: String = "EVERYONE",
    val readReceipts: Boolean = true,
    val allowGroupInvites: String = "EVERYONE",
    val updatesVisibility: String = "CONTACTS"
)

@Serializable
data class UserDto(
    val id: String = "",

    @SerialName("full_name")
    val fullName: String = "",

    val username: String = "",
    val email: String? = null,

    @SerialName("photo_url")
    val photoUrl: String? = null,

    val about: String = "Hey there! I am using CHATC.",

    @SerialName("last_seen_at")
    val lastSeen: String? = null,

    @SerialName("is_online")
    val isOnline: Boolean = false,

    @SerialName("email_verified")
    val emailVerified: Boolean = false,

    @SerialName("created_at")
    val createdAt: String? = null,

    @SerialName("updated_at")
    val updatedAt: String? = null,

    val privacy: PrivacySettingsDto = PrivacySettingsDto()
)

@Serializable
data class ProfileRequest(
    val fullName: String,
    val username: String
)

@Serializable
data class UserProfileResponse(
    val success: Boolean,
    val message: String? = null,
    val user: UserDto
)

// Search response from GET /users/search
@Serializable
data class UserSearchResponse(
    val success: Boolean = false,
    val count: Int = 0,
    val users: List<UserDto> = emptyList()
)

@Serializable
data class UpdateProfileRequest(
    val fullName: String? = null,
    val username: String? = null,
    val about: String? = null,
    val photoUrl: String? = null
)

@Serializable
data class UserSyncRequest(
    val firebaseUid: String,
    val email: String,
    val fullName: String,
    val username: String,
    val photoUrl: String? = null,
    val about: String = "Hey there! I am using CHATC."
)

@Serializable
data class UserBatchRequest(
    val ids: List<String>
)

@Serializable
data class UsernameAvailabilityResponse(
    val available: Boolean
)

@Serializable
data class OnlineStatusRequest(
    val isOnline: Boolean
)

@Serializable
data class FcmTokenRequest(
    val token: String
)

// -----------------------------------------------------------------------------
// Chat DTOs & Requests
// -----------------------------------------------------------------------------

@Serializable
data class ChatDto(
    val id: String,

    @SerialName("chat_type")
    val type: String = "DIRECT",

    val title: String? = null,

    @SerialName("photo_url")
    val photoUrl: String? = null,

    @SerialName("participant_ids")
    val participantIds: List<String> = emptyList(),

    @SerialName("admin_ids")
    val adminIds: List<String> = emptyList(),

    @SerialName("created_by")
    val createdBy: String? = null,

    val description: String? = null,
    val announcement: String? = null,

    @SerialName("invite_code")
    val inviteCode: String? = null,

    @SerialName("last_message_id")
    val lastMessageId: String? = null,

    @SerialName("last_message_preview")
    val lastMessagePreview: String? = null,

    @SerialName("last_message_at")
    val lastMessageAt: String? = null,

    @SerialName("last_message_sender_id")
    val lastMessageSenderId: String? = null,

    @SerialName("last_message_type")
    val lastMessageType: String? = null,

    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,

    @SerialName("typing_user_ids")
    val typingUserIds: List<String> = emptyList(),

    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class ChatResponse(
    val success: Boolean = false,
    val message: String? = null,
    val chat: ChatDto
)
@Serializable
data class CreateDirectChatRequest(
    val otherUserId: String
)

@Serializable
data class CreateGroupRequest(
    val name: String,
    val description: String,
    val participantIds: List<String>,
    val photoUrl: String? = null
)

@Serializable
data class UpdateGroupInfoRequest(
    val name: String? = null,
    val description: String? = null,
    val photoUrl: String? = null
)

@Serializable
data class UpdateAnnouncementRequest(
    val text: String
)

@Serializable
data class AddParticipantsRequest(
    val userIds: List<String>
)

@Serializable
data class SetAdminRequest(
    val userId: String,
    val isAdmin: Boolean
)

@Serializable
data class SetPinnedRequest(
    val pinned: Boolean
)

@Serializable
data class SetArchivedRequest(
    val archived: Boolean
)

@Serializable
data class SetMutedRequest(
    val muted: Boolean
)

@Serializable
data class SetTypingRequest(
    val isTyping: Boolean
)

@Serializable
data class InviteCodeResponse(
    val inviteCode: String
)

// -----------------------------------------------------------------------------
// Message DTOs & Requests
// -----------------------------------------------------------------------------

@Serializable
data class MessageDto(
    val id: String,
    val chatId: String,
    val senderId: String,
    val type: String = "TEXT",
    val text: String = "",
    val mediaUrl: String? = null,
    val localUri: String? = null,
    val fileName: String? = null,
    val fileSize: Long? = null,
    val durationMs: Long? = null,
    val mimeType: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val forwardedFrom: String? = null,
    val isEdited: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val timestamp: Long = 0L,
    val editedAt: Long? = null,
    val status: String = "SENT",
    val readBy: List<String> = emptyList(),
    val uploadProgress: Int = 100,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val isDeletedForMe: Boolean = false
)

@Serializable
data class SendTextMessageRequest(
    val chatId: String,
    val text: String,
    val replyToId: String? = null
)

@Serializable
data class SendMediaMessageRequest(
    val chatId: String,
    val mediaUrl: String,
    val type: String,
    val caption: String = "",
    val replyToId: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val fileSize: Long? = null,
    val durationMs: Long? = null
)

@Serializable
data class SendLocationMessageRequest(
    val chatId: String,
    val latitude: Double,
    val longitude: Double,
    val replyToId: String? = null
)

@Serializable
data class SendContactMessageRequest(
    val chatId: String,
    val name: String,
    val phone: String,
    val replyToId: String? = null
)

@Serializable
data class EditMessageRequest(
    val text: String
)

@Serializable
data class ToggleReactionRequest(
    val emoji: String
)

@Serializable
data class ForwardMessageRequest(
    val toChatId: String
)

@Serializable
data class SyncPendingMessagesRequest(
    val messages: List<MessageDto>
)

// -----------------------------------------------------------------------------
// Community DTOs & Requests
// -----------------------------------------------------------------------------

@Serializable
data class CommunityDto(
    val id: String,
    val name: String,
    val description: String = "",
    val photoUrl: String? = null,
    val adminIds: List<String> = emptyList(),
    val memberIds: List<String> = emptyList(),
    val groupIds: List<String> = emptyList(),
    val announcementGroupId: String? = null,
    val inviteCode: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class CreateCommunityRequest(
    val name: String,
    val description: String,
    val photoUrl: String? = null
)

@Serializable
data class AddCommunityGroupRequest(
    val chatId: String
)

@Serializable
data class AddCommunityMembersRequest(
    val userIds: List<String>
)

// -----------------------------------------------------------------------------
// Contact & Block DTOs
// -----------------------------------------------------------------------------

@Serializable
data class ContactDto(
    val userId: String,
    val name: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val addedAt: Long = 0L
)

@Serializable
data class AddContactRequest(
    val userId: String,
    val name: String? = null
)

@Serializable
data class IsContactResponse(
    val isContact: Boolean
)

@Serializable
data class IsBlockedResponse(
    val isBlocked: Boolean
)

// -----------------------------------------------------------------------------
// Call DTOs & Requests
// -----------------------------------------------------------------------------

@Serializable
data class CallLogDto(
    val id: String,
    val peerId: String,
    val peerName: String,
    val peerPhoto: String? = null,
    val type: String = "AUDIO",
    val direction: String = "OUTGOING",
    val timestamp: Long = 0L,
    val durationSec: Long = 0L
)

@Serializable
data class CallSessionDto(
    val id: String,
    val callerId: String,
    val calleeId: String,
    val type: String = "AUDIO",
    val status: String = "RINGING",
    val offer: String? = null,
    val answer: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class CallSignalDto(
    val id: String,
    val from: String,
    val type: String = "ICE_CANDIDATE",
    val payload: String
)

@Serializable
data class CreateCallRequest(
    val peerId: String,
    val type: String
)

@Serializable
data class SdpRequest(
    val sdp: String
)

@Serializable
data class IceCandidateRequest(
    val from: String,
    val candidateJson: String
)

// -----------------------------------------------------------------------------
// Update DTOs & Requests
// -----------------------------------------------------------------------------

@Serializable
data class UpdateDto(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorPhoto: String? = null,
    val type: String = "TEXT",
    val text: String = "",
    val mediaUrl: String? = null,
    val backgroundColor: String? = null,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
    val viewerIds: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap()
)

@Serializable
data class CreateTextUpdateRequest(
    val text: String,
    val backgroundColor: String
)

@Serializable
data class CreateMediaUpdateRequest(
    val mediaUrl: String,
    val type: String,
    val caption: String
)

// -----------------------------------------------------------------------------
// Storage Response
// -----------------------------------------------------------------------------

@Serializable
data class FileUploadResponse(
    val url: String
)

// -----------------------------------------------------------------------------
// ChatcApi Retrofit Interface
// -----------------------------------------------------------------------------

interface ChatcApi {

    // Health
    @GET("health")
    suspend fun health(): HealthResponse

    // Authentication
    @GET("auth/me")
    suspend fun verifyAuthentication(): AuthResponse

    @POST("users/sync")
    suspend fun syncUser(
        @Body request: UserSyncRequest
    ): UserDto

    // User profile & details
    @POST("users/profile")
    suspend fun createProfile(
        @Body request: ProfileRequest
    ): UserProfileResponse

    // Upload profile picture to backend / ImageKit
    @Multipart
    @POST("users/profile/photo")
    suspend fun uploadProfilePhoto(
        @Part image: MultipartBody.Part
    ): UserProfileResponse

    @GET("users/{userId}")
    suspend fun getUser(
        @Path("userId") userId: String
    ): UserDto

    @POST("users/batch")
    suspend fun getUsersBatch(
        @Body request: UserBatchRequest
    ): List<UserDto>

    // Search users: response contains success, count and users
    @GET("users/search")
    suspend fun searchUsers(
        @Query("q") query: String
    ): UserSearchResponse

    @GET("users")
    suspend fun getAllUsers(): List<UserDto>

    @PUT("users/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): UserDto

    @PUT("users/me/privacy")
    suspend fun updatePrivacy(
        @Body request: PrivacySettingsDto
    ): UserDto

    @GET("users/check-username")
    suspend fun isUsernameAvailable(
        @Query("username") username: String
    ): UsernameAvailabilityResponse

    @POST("users/me/online")
    suspend fun setOnline(
        @Body request: OnlineStatusRequest
    )

    @POST("users/me/last-seen")
    suspend fun touchLastSeen()

    @POST("users/me/fcm-token")
    suspend fun registerFcmToken(
        @Body request: FcmTokenRequest
    )

    @POST("devices/register")
    suspend fun registerDevice(
        @Body body: Map<String, String>
    )

    // ICE Servers & Reports
    @GET("ice-servers")
    suspend fun iceServers(
        @QueryMap options: Map<String, String> = emptyMap()
    ): IceServersResponse

    @POST("reports")
    suspend fun submitReport(
        @Body request: ReportRequest
    )

    @POST("reports/user")
    suspend fun reportUser(
        @Body request: ReportUserRequest
    )

    @POST("reports/group")
    suspend fun reportGroup(
        @Body request: ReportGroupRequest
    )

    @POST("reports/message")
    suspend fun reportMessage(
        @Body request: ReportMessageRequest
    )

    // Chats
    @GET("chats/{chatId}")
    suspend fun getChat(
        @Path("chatId") chatId: String
    ): ChatResponse

    @POST("chats/direct")
    suspend fun createOrGetDirectChat(
        @Body request: CreateDirectChatRequest
    ): ChatResponse

    @POST("chats/group")
    suspend fun createGroup(
        @Body request: CreateGroupRequest
    ): ChatDto

    @PUT("chats/group/{chatId}")
    suspend fun updateGroupInfo(
        @Path("chatId") chatId: String,
        @Body request: UpdateGroupInfoRequest
    ): ChatDto

    @PUT("chats/group/{chatId}/announcement")
    suspend fun updateAnnouncement(
        @Path("chatId") chatId: String,
        @Body request: UpdateAnnouncementRequest
    ): ChatDto

    @POST("chats/group/{chatId}/participants")
    suspend fun addParticipants(
        @Path("chatId") chatId: String,
        @Body request: AddParticipantsRequest
    ): ChatDto

    @DELETE("chats/group/{chatId}/participants/{userId}")
    suspend fun removeParticipant(
        @Path("chatId") chatId: String,
        @Path("userId") userId: String
    ): ChatDto

    @PUT("chats/group/{chatId}/admin")
    suspend fun setAdmin(
        @Path("chatId") chatId: String,
        @Body request: SetAdminRequest
    ): ChatDto

    @POST("chats/group/{chatId}/leave")
    suspend fun leaveGroup(
        @Path("chatId") chatId: String
    )

    @DELETE("chats/group/{chatId}")
    suspend fun deleteGroup(
        @Path("chatId") chatId: String
    )

    @PUT("chats/{chatId}/pin")
    suspend fun setPinned(
        @Path("chatId") chatId: String,
        @Body request: SetPinnedRequest
    )

    @PUT("chats/{chatId}/archive")
    suspend fun setArchived(
        @Path("chatId") chatId: String,
        @Body request: SetArchivedRequest
    )

    @PUT("chats/{chatId}/mute")
    suspend fun setMuted(
        @Path("chatId") chatId: String,
        @Body request: SetMutedRequest
    )

    @DELETE("chats/{chatId}/messages")
    suspend fun clearChat(
        @Path("chatId") chatId: String
    )

    @DELETE("chats/{chatId}")
    suspend fun deleteChat(
        @Path("chatId") chatId: String
    )

    @POST("chats/{chatId}/read")
    suspend fun markChatRead(
        @Path("chatId") chatId: String
    )

    @POST("chats/{chatId}/typing")
    suspend fun setTyping(
        @Path("chatId") chatId: String,
        @Body request: SetTypingRequest
    )

    @POST("chats/{chatId}/invite-code")
    suspend fun createChatInviteCode(
        @Path("chatId") chatId: String
    ): InviteCodeResponse

    @POST("chats/join/{code}")
    suspend fun joinChatByInviteCode(
        @Path("code") code: String
    ): ChatDto

    // Messages
    @GET("messages/{id}")
    suspend fun getMessage(
        @Path("id") messageId: String
    ): MessageDto

    @POST("messages/text")
    suspend fun sendTextMessage(
        @Body request: SendTextMessageRequest
    ): MessageDto

    @POST("messages/media")
    suspend fun sendMediaMessage(
        @Body request: SendMediaMessageRequest
    ): MessageDto

    @POST("messages/location")
    suspend fun sendLocationMessage(
        @Body request: SendLocationMessageRequest
    ): MessageDto

    @POST("messages/contact")
    suspend fun sendContactMessage(
        @Body request: SendContactMessageRequest
    ): MessageDto

    @PUT("messages/{id}")
    suspend fun editMessage(
        @Path("id") messageId: String,
        @Body request: EditMessageRequest
    ): MessageDto

    @DELETE("messages/{id}/me")
    suspend fun deleteMessageForMe(
        @Path("id") messageId: String
    )

    @DELETE("messages/{id}/everyone")
    suspend fun deleteMessageForEveryone(
        @Path("id") messageId: String
    )

    @POST("messages/{id}/reaction")
    suspend fun toggleReaction(
        @Path("id") messageId: String,
        @Body request: ToggleReactionRequest
    ): MessageDto

    @POST("messages/{id}/pin")
    suspend fun togglePinMessage(
        @Path("id") messageId: String
    ): MessageDto

    @POST("messages/{id}/star")
    suspend fun toggleStarMessage(
        @Path("id") messageId: String
    ): MessageDto

    @POST("messages/{id}/forward")
    suspend fun forwardMessage(
        @Path("id") messageId: String,
        @Body request: ForwardMessageRequest
    ): MessageDto

    @POST("messages/sync")
    suspend fun syncPendingMessages(
        @Body request: SyncPendingMessagesRequest
    ): List<MessageDto>

    @GET("messages/search")
    suspend fun searchMessages(
        @Query("q") query: String,
        @Query("chatId") chatId: String? = null
    ): List<MessageDto>

    @GET("chats/{chatId}/media")
    suspend fun getMediaMessages(
        @Path("chatId") chatId: String
    ): List<MessageDto>

    // Communities
    @GET("communities/{id}")
    suspend fun getCommunity(
        @Path("id") id: String
    ): CommunityDto

    @GET("communities/search")
    suspend fun searchCommunities(
        @Query("q") query: String
    ): List<CommunityDto>

    @POST("communities")
    suspend fun createCommunity(
        @Body request: CreateCommunityRequest
    ): CommunityDto

    @POST("communities/{id}/groups")
    suspend fun addCommunityGroup(
        @Path("id") communityId: String,
        @Body request: AddCommunityGroupRequest
    ): CommunityDto

    @DELETE("communities/{id}/groups/{chatId}")
    suspend fun removeCommunityGroup(
        @Path("id") communityId: String,
        @Path("chatId") chatId: String
    ): CommunityDto

    @POST("communities/{id}/announcement-group")
    suspend fun createCommunityAnnouncementGroup(
        @Path("id") communityId: String
    ): CommunityDto

    @POST("communities/{id}/members")
    suspend fun addCommunityMembers(
        @Path("id") communityId: String,
        @Body request: AddCommunityMembersRequest
    ): CommunityDto

    @DELETE("communities/{id}/members/{userId}")
    suspend fun removeCommunityMember(
        @Path("id") communityId: String,
        @Path("userId") userId: String
    ): CommunityDto

    @PUT("communities/{id}/admin")
    suspend fun setCommunityAdmin(
        @Path("id") communityId: String,
        @Body request: SetAdminRequest
    ): CommunityDto

    @POST("communities/{id}/leave")
    suspend fun leaveCommunity(
        @Path("id") communityId: String
    )

    @POST("communities/{id}/invite-code")
    suspend fun createCommunityInviteCode(
        @Path("id") communityId: String
    ): InviteCodeResponse

    // Contacts & Blocks
    @POST("contacts")
    suspend fun addContact(
        @Body request: AddContactRequest
    ): ContactDto

    @DELETE("contacts/{userId}")
    suspend fun removeContact(
        @Path("userId") userId: String
    )

    @GET("contacts/{userId}/check")
    suspend fun isContact(
        @Path("userId") userId: String
    ): IsContactResponse

    @POST("blocks/{userId}")
    suspend fun blockUser(
        @Path("userId") userId: String
    )

    @DELETE("blocks/{userId}")
    suspend fun unblockUser(
        @Path("userId") userId: String
    )

    @GET("blocks/{userId}/check")
    suspend fun isBlocked(
        @Path("userId") userId: String
    ): IsBlockedResponse

    // Calls
    @POST("calls/logs")
    suspend fun saveCallLog(
        @Body dto: CallLogDto
    )

    @POST("calls")
    suspend fun createCall(
        @Body request: CreateCallRequest
    ): CallSessionDto

    @GET("calls/incoming")
    suspend fun getIncomingCall(): CallSessionDto?

    @GET("calls/{callId}")
    suspend fun getCall(
        @Path("callId") callId: String
    ): CallSessionDto

    @POST("calls/{callId}/accept")
    suspend fun acceptCall(
        @Path("callId") callId: String
    )

    @POST("calls/{callId}/decline")
    suspend fun declineCall(
        @Path("callId") callId: String
    )

    @POST("calls/{callId}/end")
    suspend fun endCall(
        @Path("callId") callId: String
    )

    @POST("calls/{callId}/missed")
    suspend fun markCallMissed(
        @Path("callId") callId: String
    )

    @POST("calls/{callId}/offer")
    suspend fun setCallOffer(
        @Path("callId") callId: String,
        @Body request: SdpRequest
    )

    @POST("calls/{callId}/answer")
    suspend fun setCallAnswer(
        @Path("callId") callId: String,
        @Body request: SdpRequest
    )

    @POST("calls/{callId}/ice-candidates")
    suspend fun sendIceCandidate(
        @Path("callId") callId: String,
        @Body request: IceCandidateRequest
    )

    @GET("calls/{callId}/ice-candidates")
    suspend fun getIceCandidates(
        @Path("callId") callId: String
    ): List<CallSignalDto>

    // Updates / Stories
    @GET("updates/{id}")
    suspend fun getUpdate(
        @Path("id") id: String
    ): UpdateDto

    @POST("updates/text")
    suspend fun createTextUpdate(
        @Body request: CreateTextUpdateRequest
    ): UpdateDto

    @POST("updates/media")
    suspend fun createMediaUpdate(
        @Body request: CreateMediaUpdateRequest
    ): UpdateDto

    @POST("updates/{id}/view")
    suspend fun markUpdateViewed(
        @Path("id") updateId: String
    )

    @POST("updates/{id}/reaction")
    suspend fun toggleUpdateReaction(
        @Path("id") updateId: String,
        @Body request: ToggleReactionRequest
    )

    @DELETE("updates/{id}")
    suspend fun deleteUpdate(
        @Path("id") updateId: String
    )

    @DELETE("updates/expired")
    suspend fun pruneExpiredUpdates()

    // Storage
    @Multipart
    @POST("storage/upload")
    suspend fun uploadFile(
        @Part file: MultipartBody.Part,
        @Part("path") path: RequestBody
    ): FileUploadResponse

    @DELETE("storage/delete")
    suspend fun deleteFile(
        @Query("path") path: String
    )
}
