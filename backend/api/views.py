import requests
from django.conf import settings
from django.contrib.auth import authenticate
from django.contrib.auth.models import User
from django.db.models import Q
from django.shortcuts import get_object_or_404
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.tokens import RefreshToken

from .models import (
    CallSheet,
    CastingCall,
    ChatMessage,
    CreditTag,
    JobApplication,
    ModerationItem,
    OriginalReel,
    PortfolioSubmission,
    UserProfile,
)
from .serializers import (
    CallSheetSerializer,
    CastingCallSerializer,
    ChatMessageSerializer,
    CreditTagSerializer,
    ModerationItemSerializer,
    OriginalReelSerializer,
    PortfolioSubmissionSerializer,
    RegisterSerializer,
    UserProfileSerializer,
)


def _get_or_create_profile(user):
    profile, _ = UserProfile.objects.get_or_create(user=user)
    return profile


def _generate_cineai_feedback(track, summary, gear_tags):
    if track == "Direction":
        score = 90
        feedback = (
            "Strong shot progression and continuity for the scene beat. "
            "Consider adding a reaction close-up before the exit transition."
        )
    elif track == "Editing":
        score = 91 if gear_tags else 86
        feedback = (
            "Clean rhythmic pacing! Adding a slight J-cut audio pre-lap "
            "will heighten tension between cuts."
        )
    else:
        score = 92 if gear_tags else 86
        feedback = (
            "Balanced framing and motivated key light direction. "
            "Experiment with negative fill on the shadow side for stronger contrast."
        )
    return score, feedback


def _generate_shotlist(scene_text):
    return (
        f"SCENE: {scene_text}\n\n"
        "1) WIDE ESTABLISHING\n"
        "   • Lens: 24mm T1.5 (Deep focus f/4)\n"
        "   • Movement: Slow Dolly Push-In (4 sec)\n"
        "   • Lighting: Cool ambient base (5600K) + motivated practical key\n\n"
        "2) MEDIUM / OVER-THE-SHOULDER\n"
        "   • Lens: 50mm T1.4 (Shallow depth f/2.0)\n"
        "   • Movement: Locked tripod or subtle handheld breathe\n"
        "   • Lighting: 45° soft Key Light (3200K) + negative fill\n\n"
        "3) CLOSE-UP REACTION\n"
        "   • Lens: 85mm T1.5\n"
        "   • Movement: Static frame (hold 3 sec)\n"
        "   • Lighting: Soft eyelight bounce + subtle Rim/Backlight"
    )


# ---------------------------------------------------------------------------
# Auth Endpoints
# ---------------------------------------------------------------------------

class RegisterView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        serializer = RegisterSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        user = serializer.save()
        return Response(
            {
                "message": "Account created. Verification link sent to email.",
                "email": user.email,
            },
            status=status.HTTP_201_CREATED,
        )


class LoginView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        email = request.data.get("email", "").strip().lower()
        password = request.data.get("password", "")
        user = authenticate(request, username=email, password=password)
        if user is None:
            return Response({"detail": "Invalid email or password."}, status=status.HTTP_401_UNAUTHORIZED)

        profile = _get_or_create_profile(user)
        if profile.is_suspended:
            return Response({"detail": "This account is suspended."}, status=status.HTTP_403_FORBIDDEN)

        refresh = RefreshToken.for_user(user)
        return Response(
            {
                "access": str(refresh.access_token),
                "refresh": str(refresh),
                "user": UserProfileSerializer(profile).data,
            }
        )


class ForgotPasswordView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        email = request.data.get("email", "").strip().lower()
        if not email:
            return Response({"detail": "Email is required."}, status=status.HTTP_400_BAD_REQUEST)
        # TODO: Wire Django EmailBackend / SMTP reset token link for production.
        return Response({"message": f"If {email} is registered, a password reset link has been sent."})


class VerifyEmailView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        email = request.data.get("email", "").strip().lower()
        if not email:
            return Response({"detail": "Email is required."}, status=status.HTTP_400_BAD_REQUEST)
        # TODO: Verify signed token before flipping is_email_verified=True in production.
        return Response({"message": f"Verification email queued for {email}."})


# ---------------------------------------------------------------------------
# Preferences & Profile
# ---------------------------------------------------------------------------

class PreferencesView(APIView):
    def get(self, request):
        profile = _get_or_create_profile(request.user)
        return Response(UserProfileSerializer(profile).data)

    def put(self, request):
        profile = _get_or_create_profile(request.user)
        serializer = UserProfileSerializer(profile, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        return Response(serializer.data)


# ---------------------------------------------------------------------------
# Home: Recommended Crew & Original Reels
# ---------------------------------------------------------------------------

class RecommendedCrewView(APIView):
    def get(self, request):
        profile = _get_or_create_profile(request.user)
        city = request.query_params.get("city", profile.city)
        qs = (
            UserProfile.objects.select_related("user")
            .filter(is_public=True, is_suspended=False)
            .exclude(user=request.user)
        )
        city_matches = qs.filter(city__iexact=city)[:15]
        return Response(UserProfileSerializer(city_matches, many=True).data)


class OriginalReelListCreateView(APIView):
    def get(self, request):
        reels = OriginalReel.objects.select_related("creator", "creator__profile").filter(is_flagged=False).order_by("-created_at")[:30]
        return Response(OriginalReelSerializer(reels, many=True).data)

    def post(self, request):
        serializer = OriginalReelSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        reel = serializer.save(creator=request.user)
        return Response(OriginalReelSerializer(reel).data, status=status.HTTP_201_CREATED)


# ---------------------------------------------------------------------------
# Learn & Portfolio Submissions
# ---------------------------------------------------------------------------

class PortfolioListCreateView(APIView):
    def get(self, request):
        items = PortfolioSubmission.objects.filter(user=request.user).order_by("-created_at")
        return Response(PortfolioSubmissionSerializer(items, many=True).data)

    def post(self, request):
        serializer = PortfolioSubmissionSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        track = serializer.validated_data["track"]
        summary = serializer.validated_data["summary"]
        gear_tags = serializer.validated_data.get("gear_tags", "")

        score, feedback = _generate_cineai_feedback(track, summary, gear_tags)
        submission = serializer.save(
            user=request.user,
            cineai_score=score,
            cineai_feedback=feedback,
        )

        profile = _get_or_create_profile(request.user)
        if track == "Direction":
            profile.progress_direction = 100
        elif track == "Cinematography":
            profile.progress_cinematography = 100
        elif track == "Editing":
            profile.progress_editing = 100
        profile.save(update_fields=["progress_direction", "progress_cinematography", "progress_editing"])

        return Response(PortfolioSubmissionSerializer(submission).data, status=status.HTTP_201_CREATED)


# ---------------------------------------------------------------------------
# Jobs & Digital Call Sheets
# ---------------------------------------------------------------------------

class CastingCallListView(APIView):
    def get(self, request):
        calls = CastingCall.objects.filter(is_active=True).order_by("-created_at")
        return Response(CastingCallSerializer(calls, many=True, context={"request": request}).data)


class ApplyCastingCallView(APIView):
    def post(self, request, pk):
        casting_call = get_object_or_404(CastingCall, pk=pk, is_active=True)
        _, created = JobApplication.objects.get_or_create(casting_call=casting_call, applicant=request.user)
        return Response(
            {
                "applied": True,
                "already_applied": not created,
                "portfolio_count": PortfolioSubmission.objects.filter(user=request.user).count(),
                "verified_credits": CreditTag.objects.filter(user=request.user, status="verified").count(),
            }
        )


class CallSheetListView(APIView):
    def get(self, request):
        sheets = CallSheet.objects.order_by("-created_at")
        return Response(CallSheetSerializer(sheets, many=True).data)


# ---------------------------------------------------------------------------
# Verified Credits
# ---------------------------------------------------------------------------

class CreditTagListView(APIView):
    def get(self, request):
        tags = CreditTag.objects.filter(user=request.user).order_by("-created_at")
        return Response(CreditTagSerializer(tags, many=True).data)


class CreditTagUpdateView(APIView):
    def patch(self, request, pk):
        tag = get_object_or_404(CreditTag, pk=pk, user=request.user)
        new_status = request.data.get("status", "")
        if new_status not in ("verified", "rejected"):
            return Response({"detail": "Status must be 'verified' or 'rejected'."}, status=status.HTTP_400_BAD_REQUEST)
        tag.status = new_status
        tag.save(update_fields=["status"])
        return Response(CreditTagSerializer(tag).data)


# ---------------------------------------------------------------------------
# Chat & Hire Inquiries
# ---------------------------------------------------------------------------

class ChatMessageListCreateView(APIView):
    def get(self, request):
        peer_id = request.query_params.get("peer_id")
        qs = ChatMessage.objects.filter(Q(sender=request.user) | Q(recipient=request.user)).order_by("created_at")
        if peer_id:
            qs = qs.filter(Q(sender_id=peer_id) | Q(recipient_id=peer_id))
        return Response(ChatMessageSerializer(qs, many=True).data)

    def post(self, request):
        recipient_id = request.data.get("recipient")
        text = request.data.get("text", "").strip()
        is_hire = bool(request.data.get("is_hire_inquiry", False))
        if not recipient_id or not text:
            return Response({"detail": "recipient and text are required."}, status=status.HTTP_400_BAD_REQUEST)

        recipient = get_object_or_404(User, pk=recipient_id)
        msg = ChatMessage.objects.create(
            sender=request.user,
            recipient=recipient,
            text=text,
            is_hire_inquiry=is_hire,
        )
        return Response(ChatMessageSerializer(msg).data, status=status.HTTP_201_CREATED)


# ---------------------------------------------------------------------------
# CineAI Assistant (RAG + Google Gemini) & Scene-to-Shotlist Generator
# ---------------------------------------------------------------------------

def _retrieve_starframe_context(query: str) -> str:
    """Lightweight RAG retriever pulling matching live records from MySQL."""
    q = query.lower()
    chunks = []

    if any(k in q for k in ("crew", "dop", "director", "actor", "editor", "hire", "find", "who", "chennai", "bengaluru", "mumbai")):
        profiles = UserProfile.objects.select_related("user").filter(is_public=True, is_suspended=False)[:10]
        if profiles:
            lines = [
                f"- {p.user.first_name or p.user.username} | Role: {p.role} | Track: {p.primary_track} | City: {p.city}"
                for p in profiles
            ]
            chunks.append("StarFrame Registered Professionals:\n" + "\n".join(lines))

    if any(k in q for k in ("audition", "casting", "job", "call", "apply", "role", "shoot")):
        calls = CastingCall.objects.filter(is_active=True).order_by("-created_at")[:8]
        if calls:
            lines = [
                f"- {c.project_title} | Needs: {c.role_needed} | City: {c.city} | Dates: {c.shoot_dates}"
                for c in calls
            ]
            chunks.append("Active StarFrame Casting Calls:\n" + "\n".join(lines))

    return "\n\n".join(chunks)


def _call_gemini_api(prompt: str, mode: str, rag_context: str, history=None, media_data=None, media_mime=None) -> str:
    api_key = getattr(settings, "CINEAI_API_KEY", "").strip()
    if not api_key or api_key == "your_gemini_or_ai_api_key":
        raise ValueError(
            "CINEAI_API_KEY is not configured in backend/.env. "
            "Add your Google AI Studio Gemini API key and restart Django."
        )

    if mode == "shotlist":
        system_instruction = (
            "You are CineAI, StarFrame's expert cinematography & directing assistant. "
            "Convert the user's scene description into a clear, practical, structured shot-list "
            "including Shot #, Shot Type, Lens/Focal Length, Camera Angle, Camera Movement, and "
            "exact Lighting Setup (Key/Fill/Rim/Color Temp)."
        )
    else:
        system_instruction = (
            "You are CineAI, the intelligent filmmaking assistant inside the StarFrame app. "
            "Answer ANY question accurately, helpfully, and concisely in the same language the user writes "
            "(English, Tamil, or Tanglish). If StarFrame database context is provided below, "
            "ground your recommendations strictly in that real data."
        )

    full_prompt = system_instruction
    if rag_context:
        full_prompt += f"\n\n[STARFRAME LIVE DATABASE CONTEXT]\n{rag_context}"
    full_prompt += f"\n\n[USER QUERY]\n{prompt}"

    contents = []
    if isinstance(history, list):
        for h in history[-10:]:
            text = str(h.get("text", "")).strip()
            if not text or text in ("Thinking...", "Thinking…"):
                continue
            role = "user" if h.get("role") == "user" else "model"
            contents.append({"role": role, "parts": [{"text": text}]})
    user_parts = [{"text": full_prompt}]
    if media_data and media_mime:
        user_parts.append({
            "inline_data": {
                "mime_type": media_mime,
                "data": media_data,
            }
        })
    contents.append({"role": "user", "parts": user_parts})

    last_error = None
    for model_name in ("gemini-3.5-flash-lite", "gemini-3.0-flash", "gemini-2.5-flash-lite"):
        url = f"https://generativelanguage.googleapis.com/v1beta/models/{model_name}:generateContent?key={api_key}"
        payload = {
            "contents": contents,
            "generationConfig": {"temperature": 0.7, "maxOutputTokens": 1024},
        }
        try:
            response = requests.post(url, json=payload, timeout=25)
            if not response.ok:
                last_error = f"{model_name} HTTP {response.status_code}: {response.text[:300]}"
                print("CINEAI UPSTREAM ERROR:", last_error, flush=True)
                continue
            data = response.json()
            return data["candidates"][0]["content"]["parts"][0]["text"].strip()
        except Exception as exc:
            last_error = f"{model_name} EXC: {exc}"
            print("CINEAI EXCEPTION:", last_error, flush=True)
    raise RuntimeError(last_error or "All Gemini models failed")


class CineAiView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        prompt = request.data.get("prompt", "").strip()
        mode = request.data.get("mode", "chat")  # "chat" | "shotlist"
        history = request.data.get("history", [])
        media_data = request.data.get("media_data")
        media_mime = request.data.get("media_mime")
        if not prompt and not media_data:
            return Response({"detail": "Prompt or media is required."}, status=status.HTTP_400_BAD_REQUEST)
        if not prompt and media_data:
            prompt = "Analyze this uploaded filmmaking image/video carefully. Comment on framing, composition, lighting, color tone, and give practical cinema improvement tips."

        rag_context = _retrieve_starframe_context(prompt)
        try:
            reply = _call_gemini_api(
                prompt, mode, rag_context, history=history,
                media_data=media_data, media_mime=media_mime,
            )
        except ValueError as err:
            return Response({"detail": str(err)}, status=status.HTTP_503_SERVICE_UNAVAILABLE)
        except Exception as exc:
            return Response(
                {"detail": f"CineAI error: {exc}"},
                status=status.HTTP_502_BAD_GATEWAY,
            )

        return Response({
            "mode": mode,
            "reply": reply,
            "rag_used": bool(rag_context),
        })


# ---------------------------------------------------------------------------
# Admin Analytics & Moderation
# ---------------------------------------------------------------------------

class IsStarFrameAdmin(permissions.BasePermission):
    def has_permission(self, request, view):
        if not request.user or not request.user.is_authenticated:
            return False
        profile = _get_or_create_profile(request.user)
        return request.user.is_staff or profile.role == "Admin"


class AdminDashboardView(APIView):
    permission_classes = [IsStarFrameAdmin]

    def get(self, request):
        queue = ModerationItem.objects.order_by("-created_at")
        return Response(
            {
                "stats": {
                    "total_users": User.objects.count(),
                    "uploaded_portfolios": PortfolioSubmission.objects.count(),
                    "active_casting_calls": CastingCall.objects.filter(is_active=True).count(),
                },
                "moderation_queue": ModerationItemSerializer(queue, many=True).data,
            }
        )


class AdminModerationUpdateView(APIView):
    permission_classes = [IsStarFrameAdmin]

    def patch(self, request, pk):
        item = get_object_or_404(ModerationItem, pk=pk)
        new_status = request.data.get("status", "")
        valid = {"approved", "removed", "verified", "suspended"}
        if new_status not in valid:
            return Response({"detail": f"Status must be one of {sorted(valid)}."}, status=status.HTTP_400_BAD_REQUEST)
        item.status = new_status
        item.save(update_fields=["status"])
        return Response(ModerationItemSerializer(item).data)
