from django.contrib import admin

from .models import (
    AppNotification,
    CallSheet,
    CastingCall,
    ChatMessage,
    CreditTag,
    DeviceToken,
    FollowRequest,
    JobApplication,
    ModerationItem,
    OriginalReel,
    PasswordResetOTP,
    PortfolioSubmission,
    ReelLike,
    UserProfile,
)

admin.site.register(UserProfile)
admin.site.register(PasswordResetOTP)
admin.site.register(DeviceToken)
admin.site.register(AppNotification)
admin.site.register(OriginalReel)
admin.site.register(ReelLike)
admin.site.register(FollowRequest)
admin.site.register(PortfolioSubmission)
admin.site.register(CastingCall)
admin.site.register(JobApplication)
admin.site.register(CallSheet)
admin.site.register(CreditTag)
admin.site.register(ChatMessage)
admin.site.register(ModerationItem)
