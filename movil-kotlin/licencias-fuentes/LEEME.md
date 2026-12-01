# Fuentes de la app móvil

| Archivo | Familia | Uso |
|---|---|---|
| `lora_*.ttf` | Lora (SIL OFL 1.1) | Títulos y cifras grandes |
| `dmsans_*.ttf` | DM Sans (SIL OFL 1.1) | Texto, etiquetas y botones |

Son instancias estáticas generadas desde las versiones variables con `fontTools.varLib.instancer`,
para que funcionen en Android 7 (minSdk 24). Las licencias están en `OFL-Lora.txt` y `OFL-DMSans.txt`.
