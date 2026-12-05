# VR Lab V0.4.0 — Android Apps (experimental)

Base V0.3.1 aprovada. `applicationId=br.com.vrlab`, `versionCode=6`. O código Tracking.java, Config.java, Math3.java, PanelGeometry.java e atualizador são os mesmos da base. O navegador permanece disponível. O menu principal fica menor e à esquerda quando o navegador ou launcher abre; ao fechar, volta ao tamanho anterior. As posições iniciais das janelas são reorganizadas na abertura e na recentralização.

## Atualizar
Extraia o ZIP de atualização e execute no PowerShell, na pasta extraída:

```
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1
```
Digite SIM quando solicitado. O script clona main, verifica versão, copia os arquivos da atualização e faz um push sem forçar. Depois abra https://github.com/Churrus/VR-Lab/actions e baixe o artefato da compilação nova. A assinatura permanente continua opcional para testes debug. Se a assinatura não for compatível com a instalação anterior, desinstale (dados locais serão apagados) e instale a nova. Não desative proteções do Android.

## Preparar Shizuku (sem PC)
Instale o Shizuku oficial (https://shizuku.rikka.app/). No Android 11+, ative opções do desenvolvedor e depuração sem fio, faça o pareamento pelo próprio Shizuku e inicie o serviço. Abra VR Lab, escolha APLICATIVOS, selecione um app e autorize a solicitação do Shizuku fora do headset. Selecione o app novamente após autorizar. Este protótipo aceita apenas Shizuku 13+ no modo ADB (UID shell), não root. A autorização pode ser revogada no Shizuku.

## Testar
- Abra navegador: observe se o menu compacto não cobre a página. Feche e confirme que o menu retorna ao tamanho anterior.
- No menu, escolha APLICATIVOS. Navegue pelas páginas de ícones reais. Selecione primeiro um app simples, como Calculadora. Observe a mensagem de status e se o app aparece na janela. Não escolha aplicativos sensíveis para o primeiro teste.
- Pinça e solte: toque. Pinça, arraste e solte: gesto de rolagem enviado ao Android. VOLTAR envia Back à tela virtual; Apps volta à lista; FECHAR libera a tela. Teclado abre o painel independente; experimente letras ASCII, espaços, apagar e Enter. A entrada é serial, um comando por vez; caracteres Unicode e alguns símbolos não são suportados. Os apps Android são controlados apenas na tela virtual e não há espelhamento da tela física.
- A janela externa reutiliza o lugar do navegador e não fica simultaneamente aberta com ele nesta fase. Apenas um app externo ativo. A captura é limitada a cerca de 12 FPS. Ao sair do VR, a tela virtual é liberada (o Android pode finalizar ou mover a tarefa para a tela física, conforme o sistema). Não há garantia de preservar estado ou foco. O aplicativo não força o encerramento de outros apps.
- Displays públicos OWN_CONTENT_ONLY são solicitados pela aplicação; Shizuku é usado para abrir uma activity e encaminhar somente comandos de toque/gesto/tecla no display selecionado, sem comandos arbitrários. Há limitações por Android/OEM, especialmente atividades não redimensionáveis, telas protegidas/DRM, teclado do sistema e apps que não abrem em display secundário. Caso o app fique preto, não tente burlar proteções. Teste outro app e envie a mensagem de status.
- A depuração sem fio pode precisar ser reativada após reiniciar o celular. Não use o VR enquanto se desloca.

## Validação
Testes Java puros de geometria, projeção, regras de navegador/atualização e posição inicial do menu. Não há SDK Android local; compilação Gradle, integração Shizuku, captura, eventos e conforto real ainda precisam de validação no GitHub/aparelho. Não há chave privada no projeto.
