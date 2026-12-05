# VR Lab V0.4.1 — Barra fixa e tela cheia

Base V0.4.0 aprovada. `applicationId=br.com.vrlab`, `versionCode=7`.

## Novidades
- Ao iniciar, entra diretamente no ambiente VR (a permissão Android da câmera ainda pode aparecer). A barra curva acompanha a visão e permanece na parte inferior. Não é arrastável. Menu, apps, navegador, recentralização, tela cheia e atualizador têm atalhos por pinça.
- AJUSTES abre uma janela opcional de configuração rápida, sem fechar o aplicativo em execução; o conteúdo fica oculto enquanto essa janela está aberta. CALIBRAR abre o diálogo Android completo para ajustes fora do headset. Feche AJUSTES pelo botão VOLTAR da barra. Duplo toque físico continua disponível como alternativa.
- CENTRAR redefine a orientação de referência e as posições das janelas sem alterar tamanho ou distância. FIXAR VISÃO congela a orientação do ambiente; o movimento de cabeça não altera o cenário nesse modo. DESTRAVAR retoma os sensores sem salto na orientação. É uma solução opcional para o drift, não uma correção da precisão física do giroscópio.
- Apps Android: distância inicial 2,55 m, largura 2,45 m; navegador conserva 3,4 m e largura 2,4 m. Distância, largura e curvatura dos apps são ajustáveis em CALIBRAR. Arraste e redimensione pelas áreas livres como antes.
- TELA CHEIA maximiza a janela curva em relação ao campo de visão, preservando a barra de controle. Para app externo ativo, a captura do conteúdo ocupa a janela, sem cabeçalho; VOLTAR APP, TECLADO, RESTAURAR e FECHAR continuam na barra. O ponteiro mantém a correspondência com as coordenadas do display Android. A janela maximizada segue a visão, e diminui para deixar espaço ao teclado quando necessário. RESTAURAR recupera a geometria anterior. O navegador também pode maximizar, mantendo seus controles.
- Mantidos Shizuku, captura, rastreamento de mãos, câmera e atualizador. Somente um app externo por vez; assinatura permanente ainda pendente.

## Atualizar
Extraia o ZIP da atualização. No PowerShell, na pasta extraída:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1
```
Digite SIM. O script só atualiza a V0.4.0 ou V0.4.1; faz um commit sem forçar e preserva os outros arquivos. Confira https://github.com/Churrus/VR-Lab/actions e baixe o artefato da compilação nova. Não é necessário configurar a assinatura permanente para testar o APK debug; incompatibilidade de assinatura pode exigir desinstalação (perda dos dados locais). Não desative as proteções Android.

## Testes no aparelho
1. Inicie e verifique se a barra acompanha a visão ao virar a cabeça, sem cobrir o conteúdo na posição padrão.
2. CENTRAR deve colocar a cena de frente. FIXAR VISÃO deve congelar a orientação; DESTRAVAR deve retomar o movimento normalmente. Use sentado; não caminhe com o headset.
3. Abra um app via Shizuku; confirme a distância menor, o clique e a rolagem. Teste TELA CHEIA e RESTAURAR; teste o teclado e VOLTAR APP em tela cheia. Compare o FPS.
4. Verifique navegador, teclado, AJUSTES, CALIBRAR e atualizador. Se uma janela estiver fora da visão, use CENTRAR. Ajustes extremos de FOV, câmera, distorção e tamanho podem precisar de calibração adicional.

## Validação
Testes Java puros anteriores e 46.080 novas verificações de inversão ponto-raio para a barra e tela cheia, mais testes de botões, separação central, ampliação e continuidade da orientação após destravar. Não há SDK Android local; compilação, renderização, conforto e integração real precisam ser testados no GitHub/celular. Nenhuma alteração enviada ao repositório. Nenhuma chave privada no projeto.

## Preparar Shizuku (sem PC)
Instale o Shizuku oficial (https://shizuku.rikka.app/). No Android 11+, ative opções do desenvolvedor e depuração sem fio, faça o pareamento pelo próprio Shizuku e inicie o serviço. Abra VR Lab, escolha APLICATIVOS, selecione um app e autorize a solicitação do Shizuku fora do headset. Selecione o app novamente após autorizar. Este protótipo aceita apenas Shizuku 13+ no modo ADB (UID shell), não root. A autorização pode ser revogada no Shizuku.

