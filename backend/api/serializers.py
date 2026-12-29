from django.contrib.auth.models import User
from rest_framework import serializers

from .models import (
    CallSheet,
    CastingCall,
    ChatMessage,
    CreditTag,
    ModerationItem,
    OriginalReel,
    PortfolioSubmission,
    UserProfile,
)


class RegisterSerializer(serializers.Serializer):
    full_name = serializers.CharField(max_length=150)
    email = serializers.EmailField()
    password = serializers.CharField(min_length=6, write_only=True)

    def validate_email(self, value):
        if User.objects.filter(email__iexact=value).exists():
            raise serializers.ValidationError("An account with this email already exists.")
        return value.lower()

    def create(self, validated_data):
        full_name = validated_data["full_name"].strip()
        parts = full_name.split(maxsplit=1)
        first_name = parts[0]
        last_name = parts[1] if len(parts) > 1 else ""
        email = validated_data["email"]
        user = User.objects.create_user(
            username=email,
            email=email,
            password=validated_data["password"],
            first_name=first_name,
            last_name=last_name,
        )
        UserProfile.objects.create(user=user)
        return user


class UserProfileSerializer(serializers.ModelSerializer):
    full_name = serializers.SerializerMethodField()
    email = serializers.EmailField(source="user.email", read_only=True)
    is_admin = serializers.SerializerMethodField()

    class Meta:
        model = UserProfile
        fields = [
            "full_name",
            "email",
            "is_admin",
            "role",
            "primary_track",
            "city",
            "bio",
            "is_public",
            "is_email_verified",
            "is_verified_account",
            "progress_direction",
            "progress_cinematography",
            "progress_editing",
        ]

    def get_full_name(self, obj):
        name = f"{obj.user.first_name} {obj.user.last_name}".strip()
        return name or obj.user.username

    def get_is_admin(self, obj):
        return obj.user.is_staff or obj.role == "Admin"


class OriginalReelSerializer(serializers.ModelSerializer):
    creator_name = serializers.SerializerMethodField()
    creator_role = serializers.CharField(source="creator.profile.primary_track", read_only=True)

    class Meta:
        model = OriginalReel
        fields = ["id", "creator_name", "creator_role", "title", "shot_list_meta", "video_file", "created_at"]

    def get_creator_name(self, obj):
        name = f"{obj.creator.first_name} {obj.creator.last_name}".strip()
        return name or obj.creator.username


class PortfolioSubmissionSerializer(serializers.ModelSerializer):
    class Meta:
        model = PortfolioSubmission
        fields = [
            "id",
            "track",
            "summary",
            "gear_tags",
            "video_file",
            "cineai_score",
            "cineai_feedback",
            "created_at",
        ]
        read_only_fields = ["cineai_score", "cineai_feedback", "created_at"]


class CastingCallSerializer(serializers.ModelSerializer):
    has_applied = serializers.SerializerMethodField()

    class Meta:
        model = CastingCall
        fields = ["id", "role_needed", "project_title", "city", "shoot_dates", "is_active", "has_applied"]

    def get_has_applied(self, obj):
        request = self.context.get("request")
        if not request or not request.user.is_authenticated:
            return False
        return obj.applications.filter(applicant=request.user).exists()


class CallSheetSerializer(serializers.ModelSerializer):
    class Meta:
        model = CallSheet
        fields = ["id", "title", "shoot_date", "reporting_time", "location_query", "scene_notes"]


class CreditTagSerializer(serializers.ModelSerializer):
    class Meta:
        model = CreditTag
        fields = ["id", "project_title", "role_credited", "year", "status", "created_at"]


class ChatMessageSerializer(serializers.ModelSerializer):
    sender_email = serializers.EmailField(source="sender.email", read_only=True)
    recipient_email = serializers.EmailField(source="recipient.email", read_only=True)

    class Meta:
        model = ChatMessage
        fields = [
            "id",
            "sender",
            "sender_email",
            "recipient",
            "recipient_email",
            "text",
            "is_hire_inquiry",
            "is_read",
            "created_at",
        ]
        read_only_fields = ["sender", "created_at"]


class ModerationItemSerializer(serializers.ModelSerializer):
    class Meta:
        model = ModerationItem
        fields = ["id", "title", "subtitle", "item_type", "status", "created_at"]
