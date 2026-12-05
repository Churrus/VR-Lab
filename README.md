# VR Lab — V0.1.0 (protótipo Android)

Nome provisório. Primeira versão experimental para testar conforto visual e resposta das mãos num Moto G54 5G ou outro Android ARM64 (Android 9+). Não inclui navegador, aplicativos Android em janelas, passthrough ou posicionamento 6DoF. Não é uma implementação completa do Cardboard: a projeção estéreo e a correção radial são próprias e precisam de calibração. O rastreamento de cabeça é 3DoF. As mãos têm profundidade monocular estimada, não medida.

## Compilar sem PC — GitHub Actions

1. Extraia o ZIP. Crie um repositório **privado** no GitHub (por exemplo, `VR-Lab`).
2. Envie o conteúdo da pasta `VR-Lab-v0.1` para a raiz do repositório, incluindo `.github/workflows/build.yml` (pasta oculta). A estrutura deve ser `app/`, `.github/`, `settings.gradle`, `build.gradle`, `gradle.properties` etc. Não envie apenas o ZIP.
3. Na aba Actions selecione **Compilar VR Lab APK**. O push para main/master dispara o workflow; também é possível usar Run workflow na versão já enviada à branch padrão.
4. Ao concluir com sucesso, abra a execução e baixe o artefato `VR-Lab-v0.1-APK`. Extraia e instale `app-debug.apk`.

Se o upload pela interface mobile não preservar diretórios ocultos, utilize o navegador em modo desktop ou um cliente Git, ou crie `.github/workflows/build.yml` manualmente pelo GitHub. A compilação precisa de acesso a Google Maven e ao servidor do modelo oficial. Não desative o Play Protect se ele informar que o APK é perigoso. APK de debug é assinado para teste, não para distribuição pública.

## Compilar no computador (opcional)

JDK 17, Android SDK 35, Build Tools 35.0.0 e Gradle 8.9. Abra a pasta no Android Studio ou use `gradle :app:assembleDebug`. Não há Gradle wrapper incluído; o workflow configura o Gradle. A tarefa `fetchHandModel` baixa o modelo oficial Hand Landmarker float16 v1 para os assets gerados; ele será incluído no APK. O uso do aplicativo não requer internet nem PC. O único acesso solicitado ao usuário é à câmera. Não há envio de imagens ou permissão de rede no manifesto próprio.

## Primeiro teste

1. Autorize a câmera. Segure o celular na posição em que entrará no VR Box e confirme os ajustes. A câmera traseira deve ficar livre.
2. Abra primeiro em mono (desative estéreo) para verificar a direção das mãos; se necessário, ajuste FOV e correções X/Y da câmera. Para VR Box, ative o estéreo.
3. Configuração inicial: painel a 2,5 m, largura 1,6 m (aprox. 35,5° de largura angular), FOV vertical 80°, IPD virtual 64 mm, centro óptico e distorção em zero. Ajuste distância e tamanho independentemente; não confunda IPD virtual com distância física das lentes. Teste fora do headset antes de vestir.
4. Aponte o indicador para um botão e aproxime o polegar. A pinça é detectada na transição de aberto para fechado. Teste o botão TESTAR PINÇA; o contador aumenta e o botão pisca. Os outros botões ajustam o painel e recentralizam a cabeça. Duplo toque físico na tela abre ajustes. Não use enquanto anda. Pare se houver desconforto, visão dupla ou enjoo.
5. Compare GPU/CPU, 640×480/320×240 e duas/uma mão. A resolução real é negociada pelo CameraX. Faça cada teste por 20 segundos em iluminação estável, usando o painel central; anote FPS, Hz das mãos, processamento em ms e sensação de atraso. A métrica de processamento inclui conversão + inferência, mas não é latência total câmera-a-tela.

## O que foi implementado no código

- Projeção por olho com paralaxe, malha do painel e grade 3D; rotação relativa do sensor de cabeça.
- Ajustes de distância, largura, FOV, IPD virtual, deslocamento óptico, distorção radial experimental; modo mono.
- CameraX KEEP_ONLY_LATEST e executor exclusivo; MediaPipe Hand Landmarker modo VIDEO com CPU/GPU selecionável e fallback para CPU.
- Até duas mãos, esqueletos de 21 pontos, associação por proximidade, suavização adaptativa, predição limitada, pinça com histerese e cursor por dedo; sem profundidade real.
- FPS de renderização, frequência das análises e tempo de processamento. Configurações ainda não persistem após encerrar.

## Validação / limitações

A matemática independente foi compilada e testada com Java (`tests/Math3Test.java`); XML e YAML analisados. O SDK Android e as dependências não estavam disponíveis no ambiente de criação, portanto **o APK não foi compilado**, e o código Android ainda não foi validado em aparelho. Pode exigir correções de build, câmera ou GPU. Não há garantia de 60 FPS ou latência menor que HyperMagic. Distorção óptica aproximada, sem calibração QR Cardboard. A velocidade das mãos e conforto visual devem ser medidos em aparelho real. Para a próxima versão, envie resultados e prints, ou o log completo da execução do GitHub se a compilação falhar.

Referências de APIs:
- https://developer.android.com/media/camera/camerax/analyze
- https://developers.google.com/edge/mediapipe/solutions/setup_android
- https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/hand_landmarker/android
