from django.contrib.auth.models import User
from django.db import models


class UserProfile(models.Model):
    ROLE_CHOICES = [
        ("Learner", "Learner"),
        ("Creator", "Creator"),
        ("Recruiter", "Recruiter"),
        ("Admin", "Admin"),
    ]
    TRACK_CHOICES = [
        ("Direction", "Direction"),
        ("Cinematography", "Cinematography"),
        ("Editing", "Editing"),
    ]

    user = models.OneToOneField(User, on_delete=models.CASCADE, related_name="profile")
    role = models.CharField(max_length=20, choices=ROLE_CHOICES, default="Learner")
    primary_track = models.CharField(max_length=30, choices=TRACK_CHOICES, default="Direction")
    city = models.CharField(max_length=100, default="Chennai")
    bio = models.TextField(blank=True, default="Independent filmmaker passionate about visual storytelling.")
    mobile = models.CharField(max_length=25, blank=True, default="")
    avatar = models.ImageField(upload_to="avatars/", null=True, blank=True)
    is_public = models.BooleanField(default=True)
    is_email_verified = models.BooleanField(default=False)
    is_verified_account = models.BooleanField(default=False)
    is_suspended = models.BooleanField(default=False)
    progress_direction = models.PositiveSmallIntegerField(default=0)
    progress_cinematography = models.PositiveSmallIntegerField(default=0)
    progress_editing = models.PositiveSmallIntegerField(default=0)
    updated_at = models.DateTimeField(auto_now=True)

    def __str__(self):
        return f"{self.user.username} ({self.role} - {self.city})"


class OriginalReel(models.Model):
    creator = models.ForeignKey(User, on_delete=models.CASCADE, related_name="reels")
    title = models.CharField(max_length=180)
    shot_list_meta = models.CharField(max_length=280)
    video_file = models.FileField(upload_to="reels/", null=True, blank=True)
    is_flagged = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.title} by {self.creator.username}"


class PortfolioSubmission(models.Model):
    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="portfolio_items")
    track = models.CharField(max_length=30, choices=UserProfile.TRACK_CHOICES)
    summary = models.TextField()
    gear_tags = models.CharField(max_length=250, blank=True, default="")
    video_file = models.FileField(upload_to="submissions/", null=True, blank=True)
    cineai_score = models.PositiveSmallIntegerField(default=0)
    cineai_feedback = models.TextField(blank=True, default="")
    is_flagged = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.user.username} - {self.track} ({self.cineai_score}/100)"


class CastingCall(models.Model):
    role_needed = models.CharField(max_length=120)
    project_title = models.CharField(max_length=160)
    city = models.CharField(max_length=100)
    shoot_dates = models.CharField(max_length=120)
    venue = models.CharField(max_length=220, blank=True, default="StarFrame Online")
    posted_by = models.ForeignKey(User, on_delete=models.SET_NULL, null=True, related_name="posted_calls")
    is_active = models.BooleanField(default=True)
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.role_needed} - {self.project_title}"


class JobApplication(models.Model):
    STATUS_CHOICES = [
        ("Applied", "Applied"),
        ("Shortlisted", "Shortlisted"),
        ("Rejected", "Rejected"),
    ]

    casting_call = models.ForeignKey(CastingCall, on_delete=models.CASCADE, related_name="applications")
    applicant = models.ForeignKey(User, on_delete=models.CASCADE, related_name="applications")
    phone = models.CharField(max_length=30, blank=True, default="")
    portfolio_url = models.CharField(max_length=255, blank=True, default="")
    note = models.TextField(blank=True, default="")
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="Applied")
    applied_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        unique_together = ("casting_call", "applicant")


class FollowRequest(models.Model):
    STATUS_CHOICES = [
        ("requested", "Requested"),
        ("following", "Following"),
        ("rejected", "Rejected"),
    ]

    sender = models.ForeignKey(User, on_delete=models.CASCADE, related_name="sent_follow_requests")
    recipient = models.ForeignKey(User, on_delete=models.CASCADE, related_name="received_follow_requests")
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="requested")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        unique_together = ("sender", "recipient")

    def __str__(self):
        return f"{self.sender.username} -> {self.recipient.username} [{self.status}]"


class ReelLike(models.Model):
    reel = models.ForeignKey(OriginalReel, on_delete=models.CASCADE, related_name="likes")
    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="reel_likes")
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        unique_together = ("reel", "user")

    def __str__(self):
        return f"{self.user.username} liked {self.reel.title}"


class CallSheet(models.Model):
    title = models.CharField(max_length=160)
    shoot_date = models.CharField(max_length=80)
    reporting_time = models.CharField(max_length=40)
    location_query = models.CharField(max_length=220)
    scene_notes = models.TextField()
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.title} ({self.shoot_date})"


class CreditTag(models.Model):
    STATUS_CHOICES = [
        ("pending", "Pending"),
        ("verified", "Verified"),
        ("rejected", "Rejected"),
    ]

    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="credits")
    project_title = models.CharField(max_length=160)
    role_credited = models.CharField(max_length=120)
    year = models.CharField(max_length=10)
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="pending")
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.project_title} - {self.role_credited} ({self.status})"


class ChatMessage(models.Model):
    sender = models.ForeignKey(User, on_delete=models.CASCADE, related_name="sent_messages")
    recipient = models.ForeignKey(User, on_delete=models.CASCADE, related_name="received_messages")
    text = models.TextField()
    is_hire_inquiry = models.BooleanField(default=False)
    is_read = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)


class ModerationItem(models.Model):
    STATUS_CHOICES = [
        ("pending", "Pending"),
        ("approved", "Approved"),
        ("removed", "Removed"),
        ("verified", "Verified"),
        ("suspended", "Suspended"),
    ]

    title = models.CharField(max_length=180)
    subtitle = models.CharField(max_length=260)
    item_type = models.CharField(max_length=40, default="upload")  # upload | account
    status = models.CharField(max_length=20, choices=STATUS_CHOICES, default="pending")
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.title} [{self.status}]"


class PasswordResetOTP(models.Model):
    email = models.EmailField(db_index=True)
    otp_code = models.CharField(max_length=6)
    is_used = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.email} - {self.otp_code} ({'used' if self.is_used else 'active'})"


class DeviceToken(models.Model):
    PLATFORM_CHOICES = [("android", "Android"), ("web", "Web")]

    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="device_tokens")
    token = models.CharField(max_length=512, unique=True)
    platform = models.CharField(max_length=20, choices=PLATFORM_CHOICES, default="android")
    updated_at = models.DateTimeField(auto_now=True)

    def __str__(self):
        return f"{self.user.username} ({self.platform})"


class AppNotification(models.Model):
    TYPE_CHOICES = [
        ("audition", "Audition"),
        ("follow", "Follow"),
        ("application", "Application"),
        ("message", "Message"),
        ("credit", "Credit"),
        ("system", "System"),
    ]

    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="notifications")
    notif_type = models.CharField(max_length=24, choices=TYPE_CHOICES, default="system")
    title = models.CharField(max_length=160)
    body = models.TextField()
    is_read = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ["-created_at"]

    def __str__(self):
        return f"{self.user.username} · {self.notif_type} · {self.title}"
