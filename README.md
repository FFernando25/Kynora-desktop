# KYNORA DESKTOP 2.0.0

Área de trabalho para Android em Kotlin + Jetpack Compose. minSdk 26 (Android 8), targetSdk 35.

## Estado desta entrega

| Item | Situação |
|---|---|
| Janelas, grade de ícones, calculadora, arquivos, busca e calendário (`core/`) | **Testado**: 12 testes unitários aprovados |
| Interface Compose e os 10 apps | **Implementado e revisado, ainda não compilado** |
| APK | **Não gerado** (o ambiente de criação não tem o Android SDK) |
| Uso em celular, teclado e mouse | **Não testado** |

A primeira compilação pode apontar erros na interface. Se acontecer, envie o log completo.

## Como gerar o APK

**Android Studio (computador)**
1. Extraia o ZIP e use *Open* na pasta `kynora-desktop`.
2. Aguarde a sincronização (precisa de internet).
3. *Build > Build APK(s)*. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`.

**GitHub Actions (sem Android Studio)**
1. Crie um repositório e envie o conteúdo da pasta `kynora-desktop`, incluindo `.github` (pasta oculta; confira se foi junto).
2. Aba *Actions* > *Gerar APK*. Baixe o artefato `KYNORA-DESKTOP-apk`.

**Antes de instalar:** desinstale a versão 1.0.0. A assinatura de depuração é diferente. Cada compilação do GitHub também usa uma chave nova, então desinstalar apaga os arquivos guardados no KYNORA FILES (compartilhe o que quiser manter). Para atualizar sem perder dados é preciso uma chave de assinatura fixa.

## Logo

- `app/src/main/assets/brand/kynora_logo_official.png`: cópia byte a byte do arquivo enviado (1672×941). Usada no boot, em Configurações, em Sobre e como papel de parede opcional.
- `kynora_emblem.png`: recorte do símbolo, sem redesenho. Usado no botão Iniciar (na barra de tarefas), no menu Iniciar e na tela de descanso.
- Ícone do app: o mesmo recorte, com bordas suavizadas sobre fundo #060B11, nos tamanhos adaptativos do Android.
- A imagem original é RGB, **sem transparência**. Se existir uma versão PNG transparente, vale substituir.

## Uso

| Ação | Toque | Mouse / teclado |
|---|---|---|
| Abrir ícone | toque duplo (ajustável) | clique duplo |
| Menu de contexto | segurar | botão direito (ícones, fundo, barra) |
| Mover ícone | arrastar | arrastar |
| Menu Iniciar | botão, deslizar para cima nele, ou dois dedos para cima no fundo | Ctrl+Esc |
| Maximizar | toque duplo no título ou arrastar ao topo | Ctrl+Alt+↑ |
| Metade da tela | arrastar para uma lateral | idem |
| Minimizar | botão ou arrastar até a base | Ctrl+M |
| Fechar | botão ou dois dedos para baixo no título | Ctrl+W, Alt+F4 |
| Alternar janelas | barra de tarefas | Ctrl+Tab |

O Android pode reservar Alt+Tab e a tecla Windows/Meta.

## Limites atuais

- Apps instalados no Android abrem fora do KYNORA; um app comum não pode colocá-los em janelas próprias.
- Wi-Fi abre o painel do Android (o sistema não deixa um app ligar ou desligar a rede).
- KYNORA STORE: catálogo dos apps internos e busca na loja do Android. Não há loja própria com servidor.
- KYNORA BOOST: atua só no KYNORA (cache, janelas, animações). Não libera memória de outros apps.
- O efeito de vidro é transparência, sem desfoque.
- Janelas abertas não são restauradas se o Android encerrar o processo.
- Sem sons de inicialização.

## Estrutura

`core/` regras puras e testadas · `ui/` boot, área de trabalho, barra, menus, janelas · `apps/` um arquivo por aplicativo, registrados em `Apps.kt` · `DesktopViewModel.kt` estado e preferências.

## Roteiro de teste no aparelho
1. Ícone do KYNORA na tela do Android e logo no boot.
2. Abrir três janelas; mover, redimensionar, minimizar, maximizar, fechar.
3. Girar o aparelho com janelas abertas.
4. Arrastar ícones, reiniciar o app e conferir as posições.
5. FILES: criar, renomear, copiar, recortar, excluir, importar, compartilhar.
6. Notas: escrever, fechar e reabrir.
7. Conectar teclado e mouse Bluetooth e testar os atalhos.
