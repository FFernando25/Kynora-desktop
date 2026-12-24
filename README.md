# Kynora Engine 3D — Android

Projeto Android que empacota a interface web da Kynora Engine 3D em um aplicativo instalável.

## Compilar
O GitHub Actions compila automaticamente um APK de teste quando há push na branch `main`.

1. Abra a aba **Actions** deste repositório.
2. Aguarde o workflow **Build Kynora Engine 3D APK** terminar.
3. Baixe o arquivo `Kynora-Engine-3D-v0.4` em **Artifacts**.

Para criar uma versão de release, publique uma tag no formato `v0.4.0`; o APK será anexado à release.

## Observações
- O app carrega a interface local incluída em `app/src/main/assets/index.html`.
- Recursos externos da interface, como bibliotecas e fontes via CDN, precisam de internet.
- Esta é uma compilação de teste (debug), não uma versão assinada para distribuição ampla.
