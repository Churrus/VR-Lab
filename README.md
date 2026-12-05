# VR Lab V0.3.1 — janelas independentes e ergonomia

Base V0.3.0 aprovada pelo usuário. `versionCode=5`, `applicationId=br.com.vrlab`. Rastreamento, câmera, filtro, previsão, WebView, captura e atualizador preservados. Sem nova exigência de assinatura para APK de teste.

## Como testar

- Entre no VR e escolha NAVEGADOR. O menu principal permanece aberto à esquerda e o navegador aparece em painel próprio. Feche o navegador pelo botão FECHAR na sua barra ou FECHAR WEB no menu. Ao reabrir, a página anterior permanece disponível enquanto o WebView estiver vivo.
- Toque na barra de endereço ou no botão Teclado. O teclado aparece abaixo em uma superfície curva própria, sem reduzir ou cobrir a página na posição inicial. Selecione um campo do site antes de usar o teclado para texto do site. Pinça numa tecla; solte para digitar novamente. ABC/123 alterna símbolos. Fechar oculta só o teclado.
- Distâncias padrão: menu 3,20 m, navegador 3,40 m, teclado 2,80 m. Larguras: 1,85 m, 2,40 m e 2,40 m. Curvaturas: 45°, 45° e 25°. Todas ajustáveis em calibração (duplo toque fora do headset); os controles −/+ dist. no cabeçalho mudam só a janela correspondente.
- Mova cada janela segurando a pinça na área livre da barra superior. Duas pinças na área livre do mesmo painel redimensionam só aquele painel. Não use a área de conteúdo web ou as teclas para iniciar redimensionamento. Pinça e arrasto no conteúdo web continuam rolando a página.
- Recentralizar no menu restaura as posições de todos os painéis em relação à cabeça, sem mudar seus tamanhos ou distâncias. Para alcançar a janela lateral, vire levemente a cabeça. A renderização usa ordenação por distância do centro da janela, e a seleção segue a mesma ordem quando há sobreposição; não é um compositor 3D com teste de profundidade por pixel.
- A captura do WebView continua limitada a cerca de 12 FPS. Duas texturas a mais são desenhadas no ambiente; fluidez e conforto precisam de teste no telefone. As posições e ajustes são da sessão atual (não há novo sistema de persistência). Campos web complexos, vídeo DRM e logins externos permanecem limitados pelo WebView. Não use enquanto se desloca.

## Validação local

Testes Java de geometria, projeção, endereços e regras de atualização passaram; 4.995 novos testes ponto/raio e ausência de sobreposição na configuração padrão, mais 6.075 inversões anteriores. Sintaxe dos fontes Java analisada pelo compilador. Não foi feita compilação Android local nem teste em aparelho.

## Enviar atualização (Windows)

Se não estiver no GitHub, extraia o ZIP de atualização e execute na pasta extraída `powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1`. Requer Git for Windows. O script clona main, copia só os arquivos modificados, mostra as mudanças e pede confirmação antes de um único push não forçado. Não precisa enviar cada pasta no site. Se fizer manualmente, mantenha os caminhos no ZIP. A compilação automática em push gera APK debug para teste; o workflow oficial não mudou.

## Assinatura permanente (somente uma vez)

O acesso de chat não permite criar GitHub Secrets; configure no seu PC. A chave nunca deve ser enviada por chat nem ao repositório público. Não gere outra se já possuir uma chave permanente.

1. Instale GitHub CLI e JDK 17 se ainda não tiver: `winget install --id GitHub.cli -e` e `winget install --id EclipseAdoptium.Temurin.17.JDK -e`. Reabra PowerShell. Na pasta extraída execute `powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Configurar-Assinatura.ps1`. O script pede login/confirmacao, verifica se os secrets existem, gera chave local PKCS12 e senha aleatória (se necessário) e cadastra `VRLAB_KEYSTORE_BASE64` e `VRLAB_KEY_PASSWORD` via entrada privada da CLI. Se ambos já existirem, não sobrescreve nada; se apenas um existir, para por segurança. Se preferir, use `Criar-Assinatura.ps1` e configure os dois secrets manualmente em https://github.com/Churrus/VR-Lab/settings/secrets/actions.
2. Faça backup privado da pasta `%USERPROFILE%\VRLab-assinatura-privada` (chave e senha). Não publique nem perca a chave. O .gitignore não impede envio manual pelo navegador; não arraste a pasta privada para o GitHub.
3. Após a compilação debug da V0.3.1 terminar verde, abra https://github.com/Churrus/VR-Lab/actions, selecione Compilar VR Lab APK, clique Run workflow, escolha main e marque publish. O workflow assina e verifica o APK e publica `VR-Lab.apk` e `update.json` no GitHub Releases.
4. Baixe a versão OFICIAL em https://github.com/Churrus/VR-Lab/releases/latest. Desinstale a versão debug se a assinatura for diferente (isso apaga os dados locais), e instale a oficial. Não use o APK debug como base de atualização oficial. Não desative o Play Protect.
5. Atualizações futuras: mantenha chave e applicationId, aumente versionCode/versionName, valide debug e execute publish. O app verifica Releases públicos, confere versão, SHA-256, pacote e certificado. No menu ATUALIZAÇÕES, confirme o download/instalação quando disponível. Não existe instalação silenciosa. A V0.3.1 oficial é a primeira instalação permanente se nenhuma release anterior tiver sido publicada. Para testar o atualizador, será preciso publicar uma versão posterior com a mesma chave.

## Testes locais (JDK)

```
javac -encoding UTF-8 -d out app/src/main/java/br/com/vrlab/{Config,Math3,PanelGeometry,UpdateRules,BrowserRules}.java tests/{Math3Test,PanelGeometryTest,UpdateRulesTest,BrowserRulesTest,WindowLayoutTest}.java
java -ea -cp out br.com.vrlab.Math3Test
java -ea -cp out br.com.vrlab.PanelGeometryTest
java -ea -cp out br.com.vrlab.UpdateRulesTest
java -ea -cp out br.com.vrlab.BrowserRulesTest
java -ea -cp out br.com.vrlab.WindowLayoutTest
```

O SDK Android não está disponível no ambiente local de criação. A compilação real pelo GitHub e teste em aparelho são necessários; os testes matemáticos/Java não comprovam renderização do WebView ou desempenho. Não há assinatura privada neste projeto.
