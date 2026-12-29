from django.urls import path
from rest_framework_simplejwt.views import TokenRefreshView

from .views import (
    AdminDashboardView,
    AdminModerationUpdateView,
    ApplyCastingCallView,
    CallSheetListView,
    CastingCallListView,
    ChatMessageListCreateView,
    CineAiView,
    CreditTagListView,
    CreditTagUpdateView,
    ForgotPasswordView,
    LoginView,
    OriginalReelListCreateView,
    PortfolioListCreateView,
    PreferencesView,
    RecommendedCrewView,
    RegisterView,
    VerifyEmailView,
)
from .social_views import (
    AuditionApplicantsView,
    AvatarUploadView,
    FollowActionView,
    GoogleAuthView,
    NotificationListView,
    PendingFollowRequestsView,
    PostAuditionView,
    ReelLikeToggleView,
    RegisterDeviceTokenView,
    RespondFollowRequestView,
    TalentUploadView,
    UserSearchView,
)
from .otp_views import SendPasswordOtpView, VerifyPasswordOtpView

urlpatterns = [
    # Auth
    path("auth/register/", RegisterView.as_view(), name="auth-register"),
    path("auth/login/", LoginView.as_view(), name="auth-login"),
    path("auth/refresh/", TokenRefreshView.as_view(), name="auth-refresh"),
    path("auth/forgot-password/", ForgotPasswordView.as_view(), name="auth-forgot-password"),
    path("auth/send-otp/", SendPasswordOtpView.as_view(), name="auth-send-otp"),
    path("auth/verify-otp/", VerifyPasswordOtpView.as_view(), name="auth-verify-otp"),
    path("auth/verify-email/", VerifyEmailView.as_view(), name="auth-verify-email"),
    path("auth/google/", GoogleAuthView.as_view(), name="auth-google"),

    # Preferences & Profile
    path("preferences/", PreferencesView.as_view(), name="preferences"),
    path("profile/avatar/", AvatarUploadView.as_view(), name="profile-avatar"),

    # Follow Requests & Social
    path("users/search/", UserSearchView.as_view(), name="users-search"),
    path("follow/requests/", PendingFollowRequestsView.as_view(), name="follow-requests"),
    path("users/<int:user_id>/follow/", FollowActionView.as_view(), name="user-follow"),
    path("users/<int:sender_id>/respond-follow/", RespondFollowRequestView.as_view(), name="user-respond-follow"),

    # Notifications & FCM Push Tokens
    path("notifications/", NotificationListView.as_view(), name="notifications-list"),
    path("notifications/register-token/", RegisterDeviceTokenView.as_view(), name="notifications-register-token"),

    # Home Feed & My Talents Uploads
    path("crew/", RecommendedCrewView.as_view(), name="crew-recommendations"),
    path("reels/", OriginalReelListCreateView.as_view(), name="original-reels"),
    path("reels/<int:reel_id>/like/", ReelLikeToggleView.as_view(), name="reel-like"),
    path("talents/uploads/", TalentUploadView.as_view(), name="talents-uploads"),
    path("talents/uploads/<int:reel_id>/", TalentUploadView.as_view(), name="talents-uploads-delete"),

    # Learn & Portfolio
    path("portfolio/", PortfolioListCreateView.as_view(), name="portfolio"),

    # Jobs, Auditions & Call Sheets
    path("jobs/", CastingCallListView.as_view(), name="casting-calls"),
    path("auditions/post/", PostAuditionView.as_view(), name="audition-post"),
    path("jobs/<int:pk>/apply/", ApplyCastingCallView.as_view(), name="apply-casting-call"),
    path("auditions/<int:casting_call_id>/applicants/", AuditionApplicantsView.as_view(), name="audition-applicants"),
    path("callsheets/", CallSheetListView.as_view(), name="callsheets"),

    # Credits
    path("credits/", CreditTagListView.as_view(), name="credits"),
    path("credits/<int:pk>/", CreditTagUpdateView.as_view(), name="credit-update"),

    # Chat
    path("chat/", ChatMessageListCreateView.as_view(), name="chat"),

    # CineAI
    path("cineai/", CineAiView.as_view(), name="cineai"),

    # Admin
    path("admin/dashboard/", AdminDashboardView.as_view(), name="admin-dashboard"),
    path("admin/moderation/<int:pk>/", AdminModerationUpdateView.as_view(), name="admin-moderation-update"),
]
