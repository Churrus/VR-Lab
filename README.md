# VR Lab V0.3.0 — navegador VR e assinatura permanente

Base V0.2.1. O rastreamento, câmera, calibração, projeção e geometria curva permanecem da versão anterior. `versionCode=4`, `applicationId=br.com.vrlab`. Não há mudança na chave já existente.

## Como testar a V0.3

- Menu principal > NAVEGADOR. O navegador usa um WebView numa tela virtual privada e captura uma única imagem para ambos os olhos (até 12 atualizações/s da textura, independentemente da renderização VR).
- Pinça sobre um link para clicar; segure a pinça e mova para rolar. Duas pinças redimensionam o painel; a barra superior move o painel. VOLTAR retorna ao menu VR e suspende a captura.
- Pinça na barra de endereço abre o teclado virtual; digite um domínio HTTPS ou pesquisa e use Ir/Enter. Para escrever em um site, selecione um campo, toque em Teclado e use as teclas. ABC/123 alterna símbolos. Fechar oculta o teclado. O teclado cobre a região inferior; feche-o para interagir com essa região. Campos complexos e vídeo precisam de teste; não há garantia de compatibilidade com DRM, login Google ou páginas que abrem janelas adicionais. Apenas uma janela web nesta versão. Não use o headset enquanto se desloca.
- O navegador restringe navegação HTTPS, bloqueia acesso direto a arquivos/conteúdo locais, não expõe ponte JavaScript e não concede câmera/microfone aos sites. Não ignora erros de certificado.
- Em caso de imagem branca ou erro da tela virtual, retorne ao início. O comportamento do display virtual e a latência precisam ser validados no Moto G54. Não é ainda um navegador de uso crítico.

## Enviar atualização (Windows)

Se não estiver no GitHub, extraia o ZIP de atualização e execute na pasta extraída `powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1`. Requer Git for Windows. O script clona main, copia só os arquivos modificados, mostra as mudanças e pede confirmação antes de um único push não forçado. Não precisa enviar cada pasta no site. Se fizer manualmente, mantenha os caminhos no ZIP. A compilação automática em push gera APK debug para teste; o workflow oficial não mudou.

## Assinatura permanente (somente uma vez)

O acesso de chat não permite criar GitHub Secrets; configure no seu PC. A chave nunca deve ser enviada por chat nem ao repositório público. Não gere outra se já possuir uma chave permanente.

1. Instale GitHub CLI e JDK 17 se ainda não tiver: `winget install --id GitHub.cli -e` e `winget install --id EclipseAdoptium.Temurin.17.JDK -e`. Reabra PowerShell. Na pasta extraída execute `powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Configurar-Assinatura.ps1`. O script pede login/confirmacao, verifica se os secrets existem, gera chave local PKCS12 e senha aleatória (se necessário) e cadastra `VRLAB_KEYSTORE_BASE64` e `VRLAB_KEY_PASSWORD` via entrada privada da CLI. Se ambos já existirem, não sobrescreve nada; se apenas um existir, para por segurança. Se preferir, use `Criar-Assinatura.ps1` e configure os dois secrets manualmente em https://github.com/Churrus/VR-Lab/settings/secrets/actions.
2. Faça backup privado da pasta `%USERPROFILE%\VRLab-assinatura-privada` (chave e senha). Não publique nem perca a chave. O .gitignore não impede envio manual pelo navegador; não arraste a pasta privada para o GitHub.
3. Após a compilação debug da V0.3 terminar verde, abra https://github.com/Churrus/VR-Lab/actions, selecione Compilar VR Lab APK, clique Run workflow, escolha main e marque publish. O workflow assina e verifica o APK e publica `VR-Lab.apk` e `update.json` no GitHub Releases.
4. Baixe a versão OFICIAL em https://github.com/Churrus/VR-Lab/releases/latest. Desinstale a versão debug se a assinatura for diferente (isso apaga os dados locais), e instale a oficial. Não use o APK debug como base de atualização oficial. Não desative o Play Protect.
5. Atualizações futuras: mantenha chave e applicationId, aumente versionCode/versionName, valide debug e execute publish. O app verifica Releases públicos, confere versão, SHA-256, pacote e certificado. No menu ATUALIZAÇÕES, confirme o download/instalação quando disponível. Não existe instalação silenciosa. A V0.3 oficial é a primeira instalação permanente se nenhuma release anterior tiver sido publicada. Para testar o atualizador, será preciso publicar uma versão posterior com a mesma chave.

## Testes locais (JDK)

```
javac -encoding UTF-8 -d out app/src/main/java/br/com/vrlab/{Math3,PanelGeometry,UpdateRules,BrowserRules}.java tests/{Math3Test,PanelGeometryTest,UpdateRulesTest,BrowserRulesTest}.java
java -ea -cp out br.com.vrlab.Math3Test
java -ea -cp out br.com.vrlab.PanelGeometryTest
java -ea -cp out br.com.vrlab.UpdateRulesTest
java -ea -cp out br.com.vrlab.BrowserRulesTest
```

O SDK Android não está disponível no ambiente local de criação. A compilação real pelo GitHub e teste em aparelho são necessários; os testes matemáticos/Java não comprovam renderização do WebView ou desempenho. Não há assinatura privada neste projeto.
