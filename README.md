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
