# VR Lab — v0.7.0 Spatial Experience (experimental)

Base: v0.4.3 aprovada no Moto G54, commit 167b55c74bfff112aac8660f5d3c20726991d699. Android arm64, pacote `br.com.vrlab`, versionCode 10. Esta atualização é código-fonte, não APK compilado.

## Atualizar
Extraia o ZIP de atualização e execute na pasta extraída:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1
```

O script verifica a versão 0.4.3, clona o repositório Churrus/VR-Lab, copia apenas os arquivos listados, pede SIM e envia um commit sem force push. Baixe o APK debug pelo Actions. A assinatura permanente e a publicação no Releases continuam pendentes.

## Novidades
- Barra inferior: AMBIENTE alterna Clássico, Apartamento, Estação espacial e Câmera. A atualização continua disponível em Ajustes. Em tela cheia de aplicativo Android, restaure primeiro para trocar o ambiente.
- Realidade mista monocular pela câmera traseira: reaproveita os quadros de análise da câmera; a projeção e o ponteiro usam o FOV da câmera. Ajustes de zoom e luminosidade em Ajustes > Calibrar (ou duplo toque fora do headset). A imagem não é estereoscópica real; sem oclusão, mapeamento de obstáculos ou profundidade real. Pode ter áreas pretas, atraso, baixa resolução e desalinhamento.
- Ambientes virtuais procedurais de geometria 3D low-poly, sem downloads de texturas: apartamento, estação espacial e ambiente clássico. Não é uma engine de iluminação realista.
- 6DoF experimental opcional: Ajustes > Calibrar > 6DoF experimental, Voltar ao VR. Requer Google Play Services para RA (ARCore); aceite instalação/atualização fora do headset. O modo padrão continua CameraX + giroscópio (3DoF). O modo ARCore usa uma sessão própria e entrega imagens CPU ao MediaPipe, sem abrir a câmera simultaneamente por CameraX. Ao falhar a sessão, retorna ao modo 3DoF. O botão Centrar redefine a origem. Se perder referências, a pose anterior permanece até retomar. A saída do modo espacial reinicia a origem. O 6DoF não fica ativado ao reiniciar o aplicativo; habilite a cada sessão de teste.
- Multitarefa experimental: abra WEB e APPS; duas janelas independentes lado a lado, navegador à esquerda e Android à direita. Clique na janela para selecionar, a barra superior fica mais clara. Teclado e tela cheia seguem a janela selecionada. Ao fechar uma, a outra volta ao centro. Um único aplicativo Android externo simultâneo com o navegador; vários apps externos não implementados. Os controles Voltar/Apps/Fechar continuam locais ao VR. Abertura/fechamento reinicializa o arranjo para reduzir sobreposição.
- Preferências persistentes: ambiente, luminosidade, zoom, largura, distância, curvatura dos painéis, tamanho da barra e tela cheia. Posições espaciais não são persistidas entre sessões porque a origem física muda.

## Teste no aparelho
1. Teste sentado, fora de áreas de risco. Não caminhe usando o passthrough: imagem monocular e atrasada não é um sistema de segurança.
2. Confirme a V0.4.3: mãos, pinças, navegador, apps Shizuku, fechamento e tela cheia em ambiente clássico (6DoF desligado).
3. Alterne AMBIENTE entre os quatro modos; teste mãos e cliques na câmera. Regule zoom/luminosidade se necessário.
4. Abra navegador e calculadora juntos; teste seleção, teclado, tela cheia, restauração e fechamento de cada janela.
5. Ative 6DoF por último. Se necessário, instale Google Play Services para RA. Em local iluminado e sentado, faça pequenas inclinações/deslocamentos da cabeça; verifique parallax, estabilidade, recentralização e clique. Desative se houver falha, desconforto ou atraso. A barra inferior é relativa à cabeça; as janelas normais usam origem espacial.

## Validação local
Javac: testes Math3Test, PanelGeometryTest, DockLayoutTest, WindowLayoutTest, AppInputRulesTest, BrowserRulesTest, UpdateRulesTest, SpatialMathTest e DualWindowTest passaram. SpatialMathTest cobre 14.580 raios de origem deslocada; DualWindowTest cobre 450 raios sem sobreposição padrão. Sintaxe Java analisada pelo compilador (sem resolver dependências Android). O SDK Android/Gradle não está disponível no ambiente local: APK, APIs Android/ARCore, qualidade visual e desempenho precisam ser verificados pelo GitHub Actions e no aparelho.

Referências de implementação: https://developers.google.com/ar/develop/java/enable-arcore ; https://developers.google.com/ar/develop/java/machine-learning ; https://developers.google.com/ar/reference/java/com/google/ar/core/Camera .

## V0.8.0 — Gaming Mode (experimental)

Base: V0.7.0. A janela Android normal continua disponível. Abra o Minecraft pelo launcher Apps, entre em um mundo local e selecione JOGOS na barra inferior. A nova tela usa a mesma imagem 2D nos dois olhos, sem profundidade estereoscópica ou 6DoF no jogo. O menu começa com a orientação pausada. Selecione JOGAR para começar a converter a rotação do giroscópio em deslocamentos do toque na tela virtual. Use sentado e interrompa se sentir desconforto.

- Minecraft Bedrock: em Configurações > Toque, teste Joystick e mira central (Joystick & aim crosshair). Entre em um mundo local antes de ativar JOGAR.
- MENU VR ou duas pinças na metade superior por 0,8 s: alterna jogar/pausar. Voltar do Android primeiro pausa, depois retorna à janela. TOQUE LIVRE: menu sem orientação, para apontar e tocar na imagem do jogo. CONTROLES retorna aos ajustes. VOLTAR À JANELA não encerra o jogo.
- Sensibilidade X/Y de 1 a 15, inversão dos dois eixos, ajuste/preenchimento (o preenchimento corta parte da imagem). Recentralizar redefine a referência incremental da orientação, não teletransporta o personagem.
- CALIBRAR PERFIL: aponte para uma área livre de giro da câmera, o centro do joystick e os botões reais de atacar, usar e pular. O perfil é salvo separadamente por pacote. As posições iniciais são aproximações, e não uma detecção automática dos controles. O menu de calibração mostra a imagem inteira; escolha áreas realmente livres e botões visíveis.
- ANDAR: mantenha a pinça na zona inferior esquerda e desloque a mão. ATACAR/USAR/PULAR: aponte e mantenha a pinça sobre o botão virtual. Outras pinças enviam toques na imagem. O modo suporta até três ponteiros simultâneos (câmera, joystick e ação). Para abrir o menu com duas mãos, mantenha as duas pinças acima da metade da tela, longe do joystick.
- Bluetooth experimental: quando o Android entrega os eventos ao VR Lab, o analógico esquerdo/D-pad/WASD controla o joystick virtual, A/Espaço pula, R1/R2 ataca, L1/L2 usa e Start/Esc alterna o menu. Não é um emulador de gamepad universal. Se o Android direcionar o controle diretamente ao jogo, o comportamento depende dele.
- O modo solicita captura até 30 FPS (normal: ~12 FPS), sem garantia de taxa real. Usa Shizuku ADB para injetar eventos de toque somente no display virtual autorizado, por API interna Android. O sistema pode impedir a injeção; nesse caso, o modo pausa e indica erro. Nenhuma modificação do APK do Minecraft, sem root e sem tentativa de contornar bloqueios de jogos. Teste offline/local primeiro.
- O serviço de usuário Shizuku passa à versão 8; caso haja problemas de conexão, feche o VR Lab e reinicie o Shizuku. A liberação dos dedos ao pausar/sair é solicitada ao serviço; há um watchdog de 750 ms para comandos interrompidos. A assinatura permanente continua pendente.

Validação local: todos os 10 programas de teste Java existentes/novos passaram; GameRulesTest inclui 75.887 verificações de orientação, mapeamento e validação dos parâmetros. Sintaxe Java verificada com JavacTask.parse. Não houve compilação Android (SDK ausente) ou teste físico do Minecraft. O método interno de injeção e a compatibilidade do controle Bluetooth ainda precisam ser confirmados no aparelho.

## V0.8.1 — Gaming Input Fix

Base V0.8.0 (48f2078a3038e381f0d038001b8bb81bb898c6f5). O cursor Gaming passa a cobrir toda a tela a partir da zona central da câmera, independente do FOV óptico. Menus locais não enviam frames de toque ao serviço. TOQUE LIVRE mostra a imagem completa numa área sem sobreposição com CONTROLES e usa o mesmo comando de toque simples do modo janela. JOGAR ativa a orientação e multitouch experimental; pausar cancela os ponteiros contínuos. Toque físico na tela (fora do headset) também aciona o menu local ou TOQUE LIVRE. O círculo verde confirma seleção local; o status OK indica retorno do comando Android, não garante resposta do jogo.

Teste: abra Minecraft no launcher, JOGOS, selecione TOQUE LIVRE, clique numa opção do Minecraft e volte em CONTROLES. Selecione JOGAR após entrar num mundo. Se a câmera não funcionar, informe o status exibido. Teste sentado. A compilação Android e validação do Shizuku no aparelho continuam pendentes.

Validação V0.8.1: dez programas de testes Java locais passaram; GameRulesTest totaliza 91.259 verificações (15.372 novas). Sintaxe Java analisada. Não é APK compilado.

## V0.8.2 — Head Control (experimental)

Base: V0.8.1, commit c2ca232cd04fd6f5c781c22921d1f978adb29ebd. VersionCode 13. Atualização de código-fonte; não contém APK.

- Novo modo MOUSE REL. (padrão): movimento relativo sem botão pressionado pelo movimento da cabeça. Injeção de MotionEvent SOURCE_MOUSE_RELATIVE com ACTION_MOVE e eixos relativos, restrita à tela virtual ativa. Ações explícitas usam botões do mouse; movimento usa WASD e pulo usa Espaço. Requer aceitação dos eventos relativos pelo jogo e Android. O status OK confirma apenas que a injeção foi aceita, não que o jogo respondeu. Não há garantia de captura de mouse no Minecraft. Não modifica o APK do jogo.
- Alternativa TOQUE preserva o método da V0.8.1, que pode produzir ataques involuntários no Minecraft. Não é acionada automaticamente. Em MAIS AJUSTES alterne MOUSE REL./TOQUE. Gestos durante a partida só disparam ao iniciar uma pinça nos botões explícitos ANDAR, ATACAR, USAR, PULAR; TOQUE LIVRE continua disponível para menus do jogo. GESTOS OFF desativa os controles de jogo por mãos (não os menus do VR nem o controle Bluetooth).
- Zoom de 50–150% em passos de 10%, padrão 100% e AJUSTAR, imagem inteira. PREENCHER pode cortar a imagem. O campo de visão da câmera do jogo é configurado dentro do Minecraft, não por VR Lab. Valores salvos por pacote.
- Sensibilidade horizontal/vertical de 1–15, inversão, zona morta 0–2° (padrão 0,35°), suavização 0–80% (padrão 20%). Recentralizar redefine a referência incremental, sem girar o personagem por si só. Não há leitura da rotação interna do jogo: para aproximar 1:1, compare uma rotação física de 90° com a rotação visual e ajuste SENS. X e sensibilidade do mouse no jogo. A inclinação vertical é independente. Não há renderização estéreo nativa.
- Serviço Shizuku versão 9: protocolo de entrada atualizado. Libera teclas, botões e dedos ao pausar/sair, com watchdog de 750 ms em caso de interrupção. Se necessário, reinicie o Shizuku. Sem root.

Teste sentado em mundo criativo local: abra Minecraft > JOGOS > MAIS AJUSTES, confirme MOUSE REL. e GESTOS OFF para isolar a cabeça. Entre em JOGAR e vire lentamente a cabeça; confirme se o personagem gira sem atacar. Ajuste a sensibilidade. Se não responder, informe o status e se aparece cursor de mouse. Use TOQUE LIVRE para navegar pelos menus. Caso o mouse relativo seja incompatível, alterne explicitamente para TOQUE para comparar, ciente do problema de ataques. Após validar a cabeça, reative GESTOS ON e teste andar/pular/atacar. Não caminhe usando headset.

Validação: 11 programas Java locais passaram, incluindo HeadControlTest (76.140 verificações de filtro, zoom e comandos), GameRulesTest (91.263 verificações). Entre os novos testes, 10.101 combinações de movimento da cabeça verificam que nenhum botão/tecla é solicitado sem ação explícita. Sintaxe Java analisada. O SDK Android e Gradle não estão disponíveis localmente; a compilação e a aceitação dos eventos no Minecraft ainda precisam ser validadas. Não houve envio direto ao repositório.

## V0.8.3 — Gaming Menu Fix

- O menu não reabre por erro de injeção. Se o mouse/toque for recusado, os comandos são pausados e aparece um aviso com o erro. Abra VR • MENU manualmente para tentar de novo ou escolher TOQUE em MAIS AJUSTES. O modo toque ainda pode provocar ações involuntárias no Minecraft.
- Gesto de duas pinças abre o menu apenas durante o jogo, com soltura observada antes de rearmar e espera de 500 ms após transição. Para fechar, use JOGAR.
- Zoom, sensibilidade, perfis e método de orientação preservados.
- Base 0.8.2; APK e compatibilidade real do mouse exigem validação no Android.

## V0.8.4 — cliques no modo Gaming
- Pinça direta sobre a imagem durante JOGAR, sem alternar para TOQUE LIVRE.
- BOTÕES ON/OFF controla os botões virtuais, não os cliques diretos.
- Cliques usam a rota de toque simples, cancelam os ponteiros contínuos primeiro e têm prioridade sobre a câmera. A orientação é retomada após a conclusão, sem acumular movimento durante o clique.
- Modo TOQUE continua sujeito à interpretação de arrastes pelo jogo; mouse relativo permanece experimental.
- Teste em Android pendente.
