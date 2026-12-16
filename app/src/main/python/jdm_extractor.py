"""Link analysis helper for JDM.

Uses yt-dlp to inspect a media page and return the downloadable formats as JSON.
Only single-file progressive formats, audio-only formats and merge-ready MP4 pairs
are returned so the Android downloader can handle every option natively.
"""

import json

import yt_dlp

USER_AGENT = (
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
)

SAFE_HEADERS = {"user-agent", "referer", "origin", "accept", "accept-language", "cookie"}


def _to_int(value):
    try:
        return int(value)
    except Exception:
        return 0


def _headers(fmt):
    raw = fmt.get("http_headers") or {}
    result = {}
    for key, value in raw.items():
        if str(key).lower() in SAFE_HEADERS and value:
            result[str(key)] = str(value)
    return json.dumps(result)


def _size(fmt):
    return _to_int(fmt.get("filesize") or fmt.get("filesize_approx") or 0)


def _analyze(url):
    options = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
        "noplaylist": True,
        "cachedir": False,
        "socket_timeout": 25,
        "extractor_retries": 1,
        "nocheckcertificate": True,
        "no_age_limit": True,
        "geo_bypass": True,
        "http_headers": {"User-Agent": USER_AGENT},
    }

    with yt_dlp.YoutubeDL(options) as ydl:
        info = ydl.extract_info(url, download=False)
        if info.get("_type") == "playlist":
            entries = [entry for entry in (info.get("entries") or []) if entry]
            if entries:
                info = entries[0]

        formats = info.get("formats") or []
        progressive = []
        video_only = []
        audio_only = []

        for fmt in formats:
            if not fmt.get("url"):
                continue
            proto = (fmt.get("protocol") or "http").lower()
            if proto not in ("http", "https"):
                continue
            vcodec = fmt.get("vcodec")
            acodec = fmt.get("acodec")
            ext = (fmt.get("ext") or "mp4").lower()
            has_video = vcodec not in (None, "none")
            has_audio = acodec not in (None, "none")
            if has_video and has_audio:
                progressive.append(fmt)
            elif has_video and ext == "mp4":
                video_only.append(fmt)
            elif has_audio and ext in ("m4a", "mp4", "aac"):
                audio_only.append(fmt)

        audio_only.sort(
            key=lambda f: (
                (f.get("ext") == "m4a"),
                _to_int(f.get("abr")),
                _size(f),
            ),
            reverse=True,
        )
        best_audio = audio_only[0] if audio_only else None

        items = []
        seen = set()

        progressive.sort(
            key=lambda f: (
                _to_int(f.get("height")),
                _to_int(f.get("tbr")),
                _size(f),
            ),
            reverse=True,
        )
        for fmt in progressive:
            height = _to_int(fmt.get("height"))
            ext = (fmt.get("ext") or "mp4").lower()
            if ext not in ("mp4", "webm", "mkv", "3gp"):
                continue
            key = ("p", height, ext)
            if key in seen:
                continue
            seen.add(key)
            label = (str(height) + "p") if height > 0 else ((fmt.get("format_note") or "Video").strip())
            fps = _to_int(fmt.get("fps"))
            if fps >= 50:
                label += " " + str(fps) + "fps"
            items.append(
                {
                    "id": str(fmt.get("format_id")),
                    "label": label,
                    "detail": ext.upper(),
                    "ext": ext,
                    "height": height,
                    "filesize": _size(fmt),
                    "url": fmt["url"],
                    "headersJson": _headers(fmt),
                    "audioUrl": None,
                    "audioHeadersJson": None,
                    "audioFilesize": 0,
                    "mediaType": "video",
                    "needsMerge": False,
                }
            )

        video_only.sort(
            key=lambda f: (
                _to_int(f.get("height")),
                "avc1" in (f.get("vcodec") or ""),
                _to_int(f.get("tbr")),
                _size(f),
            ),
            reverse=True,
        )
        if best_audio:
            for fmt in video_only:
                height = _to_int(fmt.get("height"))
                if height <= 0:
                    continue
                key = ("m", height)
                if key in seen:
                    continue
                seen.add(key)
                label = str(height) + "p"
                fps = _to_int(fmt.get("fps"))
                if fps >= 50:
                    label += " " + str(fps) + "fps"
                items.append(
                    {
                        "id": str(fmt.get("format_id")),
                        "label": label,
                        "detail": "MP4 • HD",
                        "ext": "mp4",
                        "height": height,
                        "filesize": _size(fmt) + _size(best_audio),
                        "url": fmt["url"],
                        "headersJson": _headers(fmt),
                        "audioUrl": best_audio["url"],
                        "audioHeadersJson": _headers(best_audio),
                        "audioFilesize": _size(best_audio),
                        "mediaType": "video",
                        "needsMerge": True,
                    }
                )

        items.sort(key=lambda o: (o["height"], 0 if not o["needsMerge"] else 1), reverse=True)
        items = items[:10]

        if best_audio:
            abr = _to_int(best_audio.get("abr"))
            ext = (best_audio.get("ext") or "m4a").lower()
            items.append(
                {
                    "id": str(best_audio.get("format_id")),
                    "label": "Audio" + ((" " + str(abr) + " kbps") if abr else ""),
                    "detail": ext.upper() + " • Audio only",
                    "ext": ext,
                    "height": 0,
                    "filesize": _size(best_audio),
                    "url": best_audio["url"],
                    "headersJson": _headers(best_audio),
                    "audioUrl": None,
                    "audioHeadersJson": None,
                    "audioFilesize": 0,
                    "mediaType": "audio",
                    "needsMerge": False,
                }
            )

        return {
            "ok": True,
            "title": info.get("title") or "Untitled video",
            "uploader": info.get("uploader") or info.get("channel") or info.get("extractor_key") or "",
            "duration": _to_int(info.get("duration")),
            "thumbnail": info.get("thumbnail") or "",
            "webpageUrl": info.get("webpage_url") or url,
            "source": info.get("extractor_key") or info.get("extractor") or "Web",
            "options": items,
        }


def analyze_safe(url):
    try:
        return json.dumps(_analyze(url))
    except Exception as exc:  # noqa: BLE001
        message = str(exc).replace("ERROR: ", "").strip()
        if not message:
            message = "Could not read this link."
        return json.dumps({"ok": False, "error": message[:400]})


def ping():
    try:
        import yt_dlp as _yt
        return str(_yt.version.__version__)
    except Exception:
        return "0"
