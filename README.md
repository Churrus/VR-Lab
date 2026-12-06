# VR Lab V0.4.3 — Fechamento de apps e escala da interface

Base V0.4.2 (inclui a correção de foco e cliques); applicationId br.com.vrlab, versionCode 9.

- Voltar e Apps na janela Android retornam ao launcher do VR Lab. O botão Voltar no modo tela cheia faz o mesmo. A barra APPS retorna ao launcher se um app estiver aberto. Fechar a janela mantém o VR. Nenhum desses botões injeta KEYCODE_BACK no sistema. O botão Android Voltar também fecha primeiro o conteúdo do VR quando aberto.
- A tela virtual pública recebe o flag AOSP DESTROY_CONTENT_ON_REMOVAL (1<<8), que solicita finalizar suas atividades quando removida em vez de migrá-las para a tela física. O lançamento solicita uma tarefa separada com NEW_TASK | MULTIPLE_TASK. Não há force-stop nem encerramento indiscriminado de outros apps. O Android pode ignorar flags conforme o app/OEM; precisa de teste real. O serviço Shizuku passa à versão 7 para atualizar seu código.
- Barra inferior: textura mais alta, botões maiores, largura angular padrão 46% maior em relação ao limite anterior na configuração de referência. O modo tela cheia usa o espaço óptico, não apenas o FOV da câmera, e preserva a barra inferior. Na referência FOV 80, proporção por olho 1,1, câmera 68 e 4:3, largura angular projetada (razão largura/distância) passa de 1,191 para 1,588; não é medida óptica física. Curvatura do modo ampliado limitada a 14 graus para caber melhor. O tamanho real varia com a calibração.
- Ajustes > Calibrar: Tamanho da barra inferior (60–100%) e Tamanho da tela cheia (55–100%). Ambos começam em 100% do novo espaço disponível e são salvos em preferências locais. Não alteramos a calibração nem o motor de mãos. A câmera pode não alcançar todas as bordas no tamanho máximo: diminua o tamanho se isso acontecer. Com teclado aberto, a tela cheia reserva espaço adicional para ele.

## Atualizar
Extraia o ZIP de atualização e execute no PowerShell na pasta extraída:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\Enviar-Atualizacao.ps1
```
Digite SIM. O script aceita repositório na V0.4.1, V0.4.2 ou V0.4.3 e envia somente os arquivos listados. Baixe o APK debug da compilação mais recente em https://github.com/Churrus/VR-Lab/actions. A assinatura permanente continua pendente.

## Testes no aparelho
- Abra Calculadora, faça vários cliques e pressione Voltar, depois repita usando Apps e Fechar. Deve permanecer no VR e voltar à lista ou ao dock conforme o botão.
- Repita no modo tela cheia e em outro app. Confira se o app externo não é transferido à tela física, inclusive se já estava aberto antes do VR.
- Teste tamanho máximo e reduzido, teclado aberto, cliques nos cantos, recentralizar, e reabrir VR para confirmar a persistência dos tamanhos. O FOV da câmera e os limites ópticos podem diferir do cálculo.

## Validação
Testes Java puros: 414720 inversões de projeção/hit-test para dock e tela cheia, testes de tamanho, separação central, botões e rotação; mais testes anteriores de foco, navegação, geometria e atualização. Sem SDK Android neste ambiente; compilação, gerenciamento de tarefas pelo Android/Shizuku e desempenho no aparelho ainda pendentes. Não houve envio direto ao GitHub.
