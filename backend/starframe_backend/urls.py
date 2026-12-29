from pathlib import Path

from django.conf import settings
from django.conf.urls.static import static
from django.contrib import admin
from django.http import FileResponse, Http404
from django.urls import include, path

WEB_APP_DIR = Path(settings.BASE_DIR).parent / "web app"
ANDROID_DRAWABLE_DIR = Path(settings.BASE_DIR).parent / "frontend" / "app" / "src" / "main" / "res" / "drawable"


def serve_web_file(request, filename="index.html"):
    if filename == "starframe_logo.png":
        logo = ANDROID_DRAWABLE_DIR / "starframe_logo.png"
        if logo.exists():
            return FileResponse(open(logo, "rb"), content_type="image/png")
    target = (WEB_APP_DIR / filename).resolve()
    if WEB_APP_DIR.resolve() not in target.parents or not target.is_file():
        raise Http404("Not found")
    return FileResponse(open(target, "rb"))


def serve_app_image(request, img_name):
    safe_name = Path(img_name).name
    target = (ANDROID_DRAWABLE_DIR / safe_name).resolve()
    if ANDROID_DRAWABLE_DIR.resolve() not in target.parents or not target.is_file():
        raise Http404("Image not found")
    return FileResponse(open(target, "rb"))


urlpatterns = [
    path("", serve_web_file, {"filename": "index.html"}, name="web-home"),
    path("styles.css", serve_web_file, {"filename": "styles.css"}, name="web-css"),
    path("app.js", serve_web_file, {"filename": "app.js"}, name="web-js"),
    path("starframe_logo.png", serve_web_file, {"filename": "starframe_logo.png"}, name="web-logo"),
    path("img/<str:img_name>", serve_app_image, name="web-app-img"),
    path("admin/", admin.site.urls),
    path("api/", include("api.urls")),
]

if settings.DEBUG:
    urlpatterns += static(settings.MEDIA_URL, document_root=settings.MEDIA_ROOT)
