"""UniTrace embedding service.

POST /embed/text   {"text": "..."}           -> {"embedding": [384 floats]}  (all-MiniLM-L6-v2)
POST /embed/image  {"image_url": "https://"} -> {"embedding": [512 floats]}  (CLIP ViT-B/32, same pipeline as the Colab notebook)
GET  /health

Env: EMBEDDING_API_KEY (required in production), ALLOWED_IMAGE_HOSTS (default res.cloudinary.com)
Run: uvicorn app:app --host 0.0.0.0 --port 8000
"""
import hmac
import io
import logging
import os
from urllib.parse import urljoin, urlparse

import requests
import torch
from fastapi import Depends, FastAPI, Header, HTTPException, Request
from fastapi.exception_handlers import request_validation_exception_handler
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from PIL import Image, UnidentifiedImageError
from pydantic import BaseModel, Field
from sentence_transformers import SentenceTransformer
from transformers import CLIPModel, CLIPProcessor

logging.basicConfig(level=logging.INFO)
log = logging.getLogger("embedding")

API_KEY = os.environ.get("EMBEDDING_API_KEY", "devkey")
ALLOWED_HOSTS = {
    h.strip().lower()
    for h in os.environ.get("ALLOWED_IMAGE_HOSTS", "res.cloudinary.com").split(",")
    if h.strip()
}
MAX_IMAGE_BYTES = 8 * 1024 * 1024

text_model = SentenceTransformer("sentence-transformers/all-MiniLM-L6-v2")
clip_model = CLIPModel.from_pretrained("openai/clip-vit-base-patch32").eval()
clip_processor = CLIPProcessor.from_pretrained("openai/clip-vit-base-patch32")

app = FastAPI(title="UniTrace embedding service")


@app.exception_handler(HTTPException)
async def log_http_exception(request: Request, exc: HTTPException):
    log.warning("%s %s -> %s %s", request.method, request.url.path, exc.status_code, exc.detail)
    return JSONResponse({"detail": exc.detail}, status_code=exc.status_code)


@app.exception_handler(RequestValidationError)
async def log_validation_error(request: Request, exc: RequestValidationError):
    log.warning("%s %s -> 422 validation: %s", request.method, request.url.path, exc.errors())
    return await request_validation_exception_handler(request, exc)


def require_key(x_api_key: str = Header(default="")):
    if API_KEY and not hmac.compare_digest(x_api_key, API_KEY):
        raise HTTPException(status_code=401, detail="invalid api key")


class TextIn(BaseModel):
    text: str = Field(min_length=1, max_length=4000)


class ImageIn(BaseModel):
    image_url: str = Field(min_length=8, max_length=2048)


def _download(url: str) -> Image.Image:
    """Download an image from an allow-listed https host (redirects followed, host re-checked on every hop)."""
    current = url
    data = b""
    try:
        for _ in range(4):
            parsed = urlparse(current)
            host = (parsed.hostname or "").lower()
            if parsed.scheme != "https" or host not in ALLOWED_HOSTS:
                raise HTTPException(status_code=422, detail=f"image host not allowed: {host or '?'}")
            with requests.get(
                current,
                stream=True,
                timeout=15,
                allow_redirects=False,
                headers={"User-Agent": "UniTrace-Embedder/1.0"},
            ) as r:
                if r.status_code in (301, 302, 303, 307, 308):
                    current = urljoin(current, r.headers.get("Location", ""))
                    continue
                if r.status_code != 200:
                    raise HTTPException(status_code=422, detail=f"image fetch failed ({r.status_code})")
                for chunk in r.iter_content(65536):
                    data += chunk
                    if len(data) > MAX_IMAGE_BYTES:
                        raise HTTPException(status_code=422, detail="image too large")
                break
        else:
            raise HTTPException(status_code=422, detail="too many redirects")
    except requests.RequestException:
        raise HTTPException(status_code=502, detail="image host unreachable")
    try:
        return Image.open(io.BytesIO(data)).convert("RGB")
    except (UnidentifiedImageError, OSError):
        raise HTTPException(status_code=422, detail="not a valid image")


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/embed/text", dependencies=[Depends(require_key)])
def embed_text(body: TextIn):
    return {"embedding": text_model.encode(body.text).tolist()}


@app.post("/embed/image", dependencies=[Depends(require_key)])
def embed_image(body: ImageIn):
    image = _download(body.image_url)
    inputs = clip_processor(images=image, return_tensors="pt")
    with torch.no_grad():
        pooled = clip_model.vision_model(pixel_values=inputs["pixel_values"]).pooler_output
        embedding = clip_model.visual_projection(pooled)
    return {"embedding": embedding[0].tolist()}