"""Prepara las fotos para Colab: aplica la orientación, reduce a 1024 px y no copia el EXIF (ubicación incluida)."""
import sys
from pathlib import Path
from PIL import Image, ImageOps

ENTRADA = Path(sys.argv[1])
SALIDA = Path(sys.argv[2])
LADO = 1024
EXTENSIONES = {".jpg", ".jpeg", ".png", ".webp"}

total = 0
for carpeta in ("externas", "negativos_entrenamiento", "positivos_entrenamiento", "ensayo_aula"):
    for origen in (ENTRADA / carpeta).rglob("*"):
        if origen.suffix.lower() not in EXTENSIONES:
            continue
        destino = (SALIDA / origen.relative_to(ENTRADA)).with_suffix(".jpg")
        destino.parent.mkdir(parents=True, exist_ok=True)
        with Image.open(origen) as imagen:
            imagen = ImageOps.exif_transpose(imagen).convert("RGB")
            imagen.thumbnail((LADO, LADO))
            imagen.save(destino, "JPEG", quality=92)
        total += 1
print(f"Listo: {total} fotos en {SALIDA}")
