import os

import requests
from django.contrib.auth.models import User
from django.db.models import Count, Q
from django.shortcuts import get_object_or_404
from rest_framework import permissions, status
from rest_framework.parsers import FormParser, MultiPartParser
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.tokens import RefreshToken

from .fcm_helper import broadcast_audition, notify_user
from .models import (
    AppNotification,
    CastingCall,
    DeviceToken,
    FollowRequest,
    JobApplication,
    OriginalReel,
    ReelLike,
    UserProfile,
)


class FollowActionView(APIView):
    """Send or cancel a follow request to another StarFrame user."""
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request, user_id):
        target = get_object_or_404(User, pk=user_id)
        if target == request.user:
            return Response({"detail": "Cannot follow yourself."}, status=status.HTTP_400_BAD_REQUEST)

        obj, created = FollowRequest.objects.get_or_create(
            sender=request.user,
            recipient=target,
            defaults={"status": "requested"},
        )
        if not created and obj.status == "requested":
            obj.delete()
            return Response({"status": "none", "message": "Follow request cancelled."})

        obj.status = "requested"
        obj.save()
        notify_user(
            target,
            "follow",
            "New Follow Request",
            f"{request.user.username} requested to follow you on StarFrame.",
        )
        return Response({"status": "requested", "message": f"Follow request sent to {target.username}."})


class RespondFollowRequestView(APIView):
    """Accept or reject an incoming follow request."""
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request, sender_id):
        action = str(request.data.get("action", "accept")).lower()
        fr = get_object_or_404(FollowRequest, sender_id=sender_id, recipient=request.user)
        if action == "accept":
            fr.status = "following"
            fr.save()
            notify_user(
                fr.sender,
                "follow",
                "Follow Request Accepted",
                f"{request.user.username} accepted your follow request.",
            )
            return Response({"status": "following", "message": f"Accepted {fr.sender.username}."})
        fr.delete()
        return Response({"status": "none", "message": "Follow request removed."})


class PendingFollowRequestsView(APIView):
    """List pending incoming follow requests for the logged-in user."""
    permission_classes = [permissions.IsAuthenticated]

    def get(self, request):
        rows = (
            FollowRequest.objects.filter(recipient=request.user, status="requested")
            .select_related("sender", "sender__profile")
            .order_by("-created_at")
        )
        data = []
        for fr in rows:
            profile = getattr(fr.sender, "profile", None)
            data.append({
                "sender_id": fr.sender.id,
                "username": fr.sender.username,
                "role": profile.role if profile else "Creator",
                "city": profile.city if profile else "Chennai",
                "avatar_url": request.build_absolute_uri(profile.avatar.url) if (profile and profile.avatar) else "",
                "is_email_verified": bool(profile and profile.is_email_verified),
            })
        return Response(data)


class AvatarUploadView(APIView):
    """Upload and permanently save the logged-in user's profile photo."""
    permission_classes = [permissions.IsAuthenticated]
    parser_classes = [MultiPartParser, FormParser]

    def post(self, request):
        photo = request.FILES.get("avatar")
        if not photo:
            return Response({"detail": "No avatar file provided."}, status=status.HTTP_400_BAD_REQUEST)
        profile, _ = UserProfile.objects.get_or_create(user=request.user)
        profile.avatar = photo
        profile.save()
        return Response({"avatar_url": request.build_absolute_uri(profile.avatar.url)})


class ReelLikeToggleView(APIView):
    """Toggle like on an OriginalReel and return the updated persistent count."""
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request, reel_id):
        reel = get_object_or_404(OriginalReel, pk=reel_id)
        existing = ReelLike.objects.filter(reel=reel, user=request.user).first()
        if existing:
            existing.delete()
            liked = False
        else:
            ReelLike.objects.create(reel=reel, user=request.user)
            liked = True
        return Response({"liked": liked, "like_count": reel.likes.count()})


class PostAuditionView(APIView):
    """Publish a new audition / casting call to all StarFrame users."""
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request):
        project = str(request.data.get("project_title", "")).strip()
        role = str(request.data.get("role_needed", "")).strip()
        if not project or not role:
            return Response(
                {"detail": "project_title and role_needed are required."},
                status=status.HTTP_400_BAD_REQUEST,
            )
        call = CastingCall.objects.create(
            project_title=project,
            role_needed=role,
            city=str(request.data.get("city", "Chennai")).strip() or "Chennai",
            shoot_dates=str(request.data.get("shoot_dates", "Date TBA")).strip() or "Date TBA",
            venue=str(request.data.get("venue", "StarFrame Online")).strip() or "StarFrame Online",
            posted_by=request.user,
            is_active=True,
        )
        broadcast_audition(call.project_title, call.role_needed, call.city, exclude_user=request.user)
        return Response({
            "id": call.id,
            "project_title": call.project_title,
            "role_needed": call.role_needed,
            "city": call.city,
            "shoot_dates": call.shoot_dates,
            "venue": call.venue,
        }, status=status.HTTP_201_CREATED)


class AuditionApplicantsView(APIView):
    """List applicants for an audition and allow Shortlist / Reject updates."""
    permission_classes = [permissions.IsAuthenticated]

    def get(self, request, casting_call_id):
        call = get_object_or_404(CastingCall, pk=casting_call_id)
        apps = call.applications.select_related("applicant", "applicant__profile").order_by("-applied_at")
        return Response([
            {
                "id": a.id,
                "name": a.applicant.username,
                "phone": a.phone,
                "portfolio_url": a.portfolio_url,
                "note": a.note,
                "status": a.status,
            }
            for a in apps
        ])

    def patch(self, request, casting_call_id):
        app_id = request.data.get("application_id")
        new_status = request.data.get("status", "Shortlisted")
        app = get_object_or_404(JobApplication, pk=app_id, casting_call_id=casting_call_id)
        if new_status not in ("Applied", "Shortlisted", "Rejected"):
            return Response({"detail": "Invalid status."}, status=status.HTTP_400_BAD_REQUEST)
        app.status = new_status
        app.save()
        notify_user(
            app.applicant,
            "application",
            f"Audition Update · {new_status}",
            f"Your application for '{app.casting_call.project_title}' has been marked as {new_status}.",
        )
        return Response({"id": app.id, "status": app.status})


class RegisterDeviceTokenView(APIView):
    """Register or update an FCM device token for live push notifications."""
    permission_classes = [permissions.IsAuthenticated]

    def post(self, request):
        token = str(request.data.get("token", "")).strip()
        platform = str(request.data.get("platform", "android")).strip().lower()
        if not token:
            return Response({"detail": "token is required."}, status=status.HTTP_400_BAD_REQUEST)
        if platform not in ("android", "web"):
            platform = "android"
        DeviceToken.objects.update_or_create(
            token=token,
            defaults={"user": request.user, "platform": platform},
        )
        return Response({"status": "registered"})


class NotificationListView(APIView):
    """List persistent notifications for the logged-in user and mark them read."""
    permission_classes = [permissions.IsAuthenticated]

    def get(self, request):
        rows = AppNotification.objects.filter(user=request.user)[:50]
        return Response([
            {
                "id": n.id,
                "type": n.notif_type,
                "title": n.title,
                "body": n.body,
                "is_read": n.is_read,
                "created_at": n.created_at.isoformat(),
            }
            for n in rows
        ])

    def post(self, request):
        AppNotification.objects.filter(user=request.user, is_read=False).update(is_read=True)
        return Response({"status": "all_read"})


class TalentUploadView(APIView):
    """Upload, list, and delete real video/image showcase works in My Talents."""
    permission_classes = [permissions.IsAuthenticated]
    parser_classes = [MultiPartParser, FormParser]

    def get(self, request):
        scope = request.query_params.get("scope", "mine")
        qs = OriginalReel.objects.select_related("creator").annotate(like_count=Count("likes"))
        if scope == "mine":
            qs = qs.filter(creator=request.user)
        qs = qs.order_by("-created_at")[:60]
        liked_ids = set(
            ReelLike.objects.filter(user=request.user, reel__in=qs).values_list("reel_id", flat=True)
        )
        return Response([
            {
                "id": r.id,
                "title": r.title,
                "meta": r.shot_list_meta,
                "creator": r.creator.username,
                "media_url": request.build_absolute_uri(r.video_file.url) if r.video_file else "",
                "like_count": r.like_count,
                "liked": r.id in liked_ids,
                "created_at": r.created_at.isoformat(),
            }
            for r in qs
        ])

    def post(self, request):
        title = str(request.data.get("title", "")).strip() or "Untitled Work"
        meta = str(request.data.get("meta", "")).strip() or "StarFrame Original Upload"
        media = request.FILES.get("media")
        if not media:
            return Response({"detail": "media file is required."}, status=status.HTTP_400_BAD_REQUEST)
        reel = OriginalReel.objects.create(
            creator=request.user,
            title=title,
            shot_list_meta=meta,
            video_file=media,
        )
        return Response({
            "id": reel.id,
            "title": reel.title,
            "meta": reel.shot_list_meta,
            "media_url": request.build_absolute_uri(reel.video_file.url) if reel.video_file else "",
            "like_count": 0,
            "liked": False,
        }, status=status.HTTP_201_CREATED)

    def delete(self, request, reel_id=None):
        if not reel_id:
            return Response({"detail": "reel_id required."}, status=status.HTTP_400_BAD_REQUEST)
        reel = get_object_or_404(OriginalReel, pk=reel_id, creator=request.user)
        reel.delete()
        return Response({"status": "deleted"})


class UserSearchView(APIView):
    """Search real registered StarFrame users by username, name, role, or city."""
    permission_classes = [permissions.AllowAny]

    def get(self, request):
        query = str(request.query_params.get("q", "")).strip()
        qs = User.objects.filter(is_active=True).select_related("profile")
        if request.user and request.user.is_authenticated:
            qs = qs.exclude(pk=request.user.pk)
        if query:
            qs = qs.filter(
                Q(username__icontains=query)
                | Q(first_name__icontains=query)
                | Q(last_name__icontains=query)
                | Q(profile__role__icontains=query)
                | Q(profile__city__icontains=query)
            )
        users = list(qs.order_by("-date_joined")[:30])

        follow_map = {}
        if request.user and request.user.is_authenticated and users:
            for fr in FollowRequest.objects.filter(sender=request.user, recipient__in=users):
                follow_map[fr.recipient_id] = fr.status

        results = []
        for u in users:
            profile = getattr(u, "profile", None)
            followers_count = FollowRequest.objects.filter(recipient=u, status="following").count()
            likes_count = ReelLike.objects.filter(reel__creator=u).count()
            display_name = (u.first_name or u.username).strip()
            results.append({
                "id": u.id,
                "username": u.username,
                "name": display_name,
                "role": profile.role if profile else "Creator",
                "city": profile.city if profile else "Chennai",
                "avatar_url": request.build_absolute_uri(profile.avatar.url) if (profile and profile.avatar) else "",
                "is_email_verified": bool(profile and profile.is_email_verified),
                "followers_count": followers_count,
                "likes_count": likes_count,
                "follow_status": follow_map.get(u.id, "none"),
            })
        return Response(results)


GOOGLE_WEB_CLIENT_ID = os.environ.get(
    "GOOGLE_OAUTH_CLIENT_ID",
    "218942496385-k2q9u7l086v59ii61a1gp31flhrsutcl.apps.googleusercontent.com",
)


class GoogleAuthView(APIView):
    """Verify a Google Identity Services ID token and issue StarFrame JWT tokens."""
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        credential = str(request.data.get("credential", "")).strip()
        if not credential:
            return Response({"detail": "Google credential is required."}, status=status.HTTP_400_BAD_REQUEST)

        try:
            resp = requests.get(
                "https://oauth2.googleapis.com/tokeninfo",
                params={"id_token": credential},
                timeout=8,
            )
            info = resp.json() if resp.status_code == 200 else {}
        except Exception:
            return Response({"detail": "Unable to verify Google account right now."}, status=status.HTTP_502_BAD_GATEWAY)

        email = str(info.get("email", "")).strip().lower()
        aud = str(info.get("aud", "")).strip()
        verified = str(info.get("email_verified", "")).lower() in ("true", "1")
        if not email or not verified or (GOOGLE_WEB_CLIENT_ID and aud != GOOGLE_WEB_CLIENT_ID):
            return Response({"detail": "Google verification failed."}, status=status.HTTP_401_UNAUTHORIZED)

        name = str(info.get("name", "")).strip() or email.split("@")[0]
        user = User.objects.filter(email__iexact=email).first()
        if not user:
            base = "".join(ch for ch in email.split("@")[0].lower() if ch.isalnum() or ch in "_.") or "creator"
            username = base
            suffix = 1
            while User.objects.filter(username__iexact=username).exists():
                username = f"{base}{suffix}"
                suffix += 1
            user = User.objects.create_user(username=username, email=email, first_name=name)
            user.set_unusable_password()
            user.save()

        profile, _ = UserProfile.objects.get_or_create(user=user)
        if not profile.is_email_verified:
            profile.is_email_verified = True
            profile.save(update_fields=["is_email_verified"])

        refresh = RefreshToken.for_user(user)
        return Response({
            "access": str(refresh.access_token),
            "refresh": str(refresh),
            "id": user.id,
            "username": user.username,
            "name": user.first_name or name,
            "email": user.email,
        })
