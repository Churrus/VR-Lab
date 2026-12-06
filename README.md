# VR Lab V0.4.2 — Correção de cliques em apps Android

Base V0.4.1, `applicationId=br.com.vrlab`, `versionCode=8`. Correção direcionada ao relato de que o primeiro clique funciona e os seguintes não.

- O processamento de gestos continua quando a janela virtual toma o foco, desde que o VR Lab esteja em primeiro plano (atividade retomada e visível), sem diálogos próprios de configuração/atualização. A interação continua limitada à tela virtual criada pelo VR Lab. A pausa da atividade ainda libera a tela virtual como antes.
- A área clicável do aplicativo não muda de alvo durante um comando Shizuku. Uma pinça só captura o gesto se a tela estiver disponível e não houver comando em andamento. Comandos não são enfileirados indefinidamente; pinças durante um comando podem ser descartadas.
- Tolerância de 24 pixels no display virtual para distinguir oscilação da pinça de arraste. Cliques usam as coordenadas iniciais. Arrastes que retornam ao ponto inicial são cancelados.
- A barra indica FOCO VR/FOCO APP quando as métricas estão ativadas (FOCO APP significa que a janela VR não possui foco, não uma medição do foco de outro processo). A janela em modo normal mostra o número de comandos concluídos pelo Shizuku e a duração do envio, ou uma mensagem de erro. Isso não mede a latência total das mãos nem confirma que o app respondeu visualmente.
- Mantidos câmera, MediaPipe, Shizuku, distâncias, barra fixa e tela cheia. Assinatura permanente permanece pendente.

## Atualização
Extraia o ZIP e, no PowerShell na pasta extraída, execute:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1
```
Digite SIM. O script só aceita V0.4.1 ou V0.4.2 no repositório, faz um commit não forçado e preserva os demais arquivos. Baixe o novo APK em https://github.com/Churrus/VR-Lab/actions quando a compilação estiver verde. Não é necessário configurar assinatura para o teste debug. Uma assinatura diferente pode exigir desinstalar a versão anterior, perdendo dados locais.

## Testes
1. Abra Calculadora pelo Shizuku, em modo normal, e faça 10 cliques separados, abrindo os dedos entre eles. Confirme se o contador Comando # avança e se a calculadora responde.
2. Observe FOCO VR/FOCO APP e os Hz das mãos antes e depois do primeiro clique. Se a janela não responder, anote o texto de status e os Hz/FPS.
3. Teste rolagem intencional, tela cheia, restaurar e voltar ao launcher. Confira navegador e configurações.
4. Abra um diálogo de ajustes/atualização e confirme que o VR não aciona gestos atrás dele. Pause o aplicativo e retorne.

## Validação e limites
3837 verificações Java das regras de foco e movimento passaram, incluindo 100 verificações de foco após o primeiro clique. Os seis testes Java anteriores também passaram. A transferência de foco é uma hipótese fundamentada no código e no comportamento do Android, não uma causa medida no aparelho. Não há SDK Android local, portanto a compilação e os testes de toque/câmera no dispositivo continuam pendentes. Nenhuma alteração enviada ao repositório.
