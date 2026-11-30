# Modelo de IA de OjoDChakra

Clasificador de hojas de papa (MobileNetV2 con transfer learning, TensorFlow Lite) que corre en el celular sin internet.

## Versiones
| Versión | Clases | Notas |
|---|---|---|
| v1 | 3 (tizón temprano, tizón tardío, sana) | Siempre elegía una de las tres: una frazada o una pared salían como tizón tardío con 99 % |
| v2 | 4 (agrega No_identificado) | Rechaza lo que no es una hoja |

## Resultados del v2
- Fotos sin hoja de lugares nuevos (11): v1 rechazó 0, v2 rechazó 11 (umbral 70).
- Validación (266 fotos de laboratorio): 97 % de exactitud. Es optimista. 6 de 150 hojas de tizón tardío salieron como sanas.
- Fotos de campo (90, de otra fuente y fuera del entrenamiento): solo 4 se rechazaron como "no es hoja"; de las 87 de tizón temprano se acertaron 50 y 32 salieron como tizón tardío.

## Limitaciones
- Se entrenó con fotos de laboratorio: el diagnóstico en campo es menos preciso.
- Solo 16 fotos sin hoja, todas de interiores con luz artificial; el entrenamiento las repite varias veces.
- Falta medir con hojas verdaderas fotografiadas con el celular de la demo.

## Cómo repetirlo
Subir a Google Colab `entrenamiento_papas_v2.ipynb`, `potato_dataset.zip`, `fotos_ligero.zip`, `model_v1.tflite` y `labels_v1.txt`. Las fotos no se suben a Git.
