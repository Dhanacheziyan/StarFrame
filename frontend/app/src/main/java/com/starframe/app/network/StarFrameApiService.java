package com.starframe.app.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit endpoint interface matching StarFrame Django REST Framework routes.
 */
public interface StarFrameApiService {

    // Auth
    @POST("auth/register/")
    Call<JsonObject> register(@Body JsonObject body);

    @POST("auth/login/")
    Call<JsonObject> login(@Body JsonObject body);

    @POST("auth/forgot-password/")
    Call<JsonObject> forgotPassword(@Body JsonObject body);

    @POST("auth/send-otp/")
    Call<JsonObject> sendPasswordOtp(@Body JsonObject body);

    @POST("auth/verify-otp/")
    Call<JsonObject> verifyPasswordOtp(@Body JsonObject body);

    @POST("auth/verify-email/")
    Call<JsonObject> verifyEmail(@Body JsonObject body);

    // Preferences & Profile
    @GET("preferences/")
    Call<JsonObject> getPreferences();

    @PUT("preferences/")
    Call<JsonObject> updatePreferences(@Body JsonObject body);

    @retrofit2.http.Multipart
    @POST("profile/avatar/")
    Call<JsonObject> uploadAvatar(@retrofit2.http.Part okhttp3.MultipartBody.Part avatar);

    // Follow Requests & Social
    @GET("users/search/")
    Call<JsonArray> searchUsers(@Query("q") String query);

    @GET("follow/requests/")
    Call<JsonArray> getPendingFollowRequests();

    @POST("users/{id}/follow/")
    Call<JsonObject> sendOrCancelFollowRequest(@Path("id") int userId);

    @POST("users/{id}/respond-follow/")
    Call<JsonObject> respondFollowRequest(@Path("id") int senderId, @Body JsonObject body);

    // Home Feed
    @GET("crew/")
    Call<JsonArray> getRecommendedCrew(@Query("city") String city);

    @GET("reels/")
    Call<JsonArray> getOriginalReels();

    @POST("reels/{id}/like/")
    Call<JsonObject> toggleReelLike(@Path("id") int reelId);

    // My Talents Uploads (multi-device media sync)
    @GET("talents/uploads/")
    Call<JsonArray> getTalentUploads(@Query("scope") String scope);

    @retrofit2.http.Multipart
    @POST("talents/uploads/")
    Call<JsonObject> uploadTalentWork(
            @retrofit2.http.Part("title") okhttp3.RequestBody title,
            @retrofit2.http.Part("meta") okhttp3.RequestBody meta,
            @retrofit2.http.Part okhttp3.MultipartBody.Part media
    );

    @retrofit2.http.DELETE("talents/uploads/{id}/")
    Call<JsonObject> deleteTalentUpload(@Path("id") int reelId);

    // Notifications & FCM Device Token
    @GET("notifications/")
    Call<JsonArray> getNotifications();

    @POST("notifications/")
    Call<JsonObject> markNotificationsRead();

    @POST("notifications/register-token/")
    Call<JsonObject> registerDeviceToken(@Body JsonObject body);

    // Learn & Portfolio
    @GET("portfolio/")
    Call<JsonArray> getPortfolio();

    @POST("portfolio/")
    Call<JsonObject> submitPortfolio(@Body JsonObject body);

    // Jobs, Auditions & Call Sheets
    @GET("jobs/")
    Call<JsonArray> getCastingCalls();

    @POST("auditions/post/")
    Call<JsonObject> postAudition(@Body JsonObject body);

    @POST("jobs/{id}/apply/")
    Call<JsonObject> applyCastingCall(@Path("id") int castingCallId);

    @GET("auditions/{id}/applicants/")
    Call<JsonArray> getAuditionApplicants(@Path("id") int castingCallId);

    @PATCH("auditions/{id}/applicants/")
    Call<JsonObject> updateApplicantStatus(@Path("id") int castingCallId, @Body JsonObject body);

    @GET("callsheets/")
    Call<JsonArray> getCallSheets();

    // Verified Credits
    @GET("credits/")
    Call<JsonArray> getCredits();

    @PATCH("credits/{id}/")
    Call<JsonObject> updateCreditStatus(@Path("id") int creditId, @Body JsonObject body);

    // Chat
    @GET("chat/")
    Call<JsonArray> getChatMessages(@Query("peer_id") Integer peerId);

    @POST("chat/")
    Call<JsonObject> sendChatMessage(@Body JsonObject body);

    // CineAI
    @POST("cineai/")
    Call<JsonObject> askCineAi(@Body JsonObject body);

    // Admin Dashboard & Moderation
    @GET("admin/dashboard/")
    Call<JsonObject> getAdminDashboard();

    @PATCH("admin/moderation/{id}/")
    Call<JsonObject> updateModerationItem(@Path("id") int itemId, @Body JsonObject body);
}
