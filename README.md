# A Cozinha do Restaurante

[![CI](https://github.com/RAI87/cozinha-restaurante/actions/workflows/ci.yml/badge.svg)](https://github.com/RAI87/cozinha-restaurante/actions/workflows/ci.yml)

Trabalho de produtor-consumidor, semáforos e exclusão mútua.

- **Disciplina:** Linguagens de Programação (trabalho individual)
- **Aluno:** Raimundo Antonio Lorusso - matrícula 20253007922
- **Linguagem:** Java 17, só biblioteca padrão

## Parâmetros (derivados da matrícula)

Matrícula 20253007922: d1 = 2 (último dígito), d2 = 2 (penúltimo).

- Capacidade do balcão: C = 3 + (2 mod 4) = **5 pedidos**
- Tempo de anotação: Ta = 100 + 20 x 2 = **140 ms** por pedido
- Tempo de forno: Tf = **100 ms** por pedido

## Compilar e executar

```bash
javac -d out src/*.java
java -cp out Cozinha 20253007922 1 normal
java -cp out Cozinha 20253007922 2 normal
java -cp out Cozinha 20253007922 3 normal
java -cp out Cozinha 20253007922 2 sem-mutex
```

Uso: `java -cp out Cozinha <matricula> <fornos: 1, 2 ou 3> <modo: normal ou sem-mutex>`

## Como está implementado

- `Balcao`: fila FIFO com `armazenamento` (array de 5), `inicio`, `fim` e `tamanho`. Três semáforos: `vagas` (começa com C, conta posições livres), `pedidos` (começa com 0, conta pedidos prontos) e `mutex` (começa com 1, exclusão mútua). `colocar` faz `vagas.acquire`, entra no mutex, grava, sai do mutex, `pedidos.release`; `retirar` faz o caminho inverso.
- `Registro`: conta as preparações com um `mutex` próprio (nunca usa o do balcão) e no fim acusa duplicados e ausentes.
- `Cozinheiro`: `retirar` do balcão, pega um forno no semáforo de fornos (`k`), dorme Tf, devolve o forno e registra o pronto.
- Encerramento: quando os 30 estão prontos, `Balcao.encerrar()` liga a flag `encerrado` e faz `pedidos.release(2)` para acordar os dois cozinheiros; eles veem a flag em `retirar()` e saem do laço. Nada de matar thread ou timeout.
- Cada evento é impresso com o milisegundo desde o início; nas linhas de colocado/retirado aparece a ocupação `(n/5)` capturada dentro da região crítica.

## Perguntas do balcão

**(a) Papel de cada primitiva e o que aconteceria se cada uma fosse removida:**

- `vagas` (Semaphore(C)): é o que faz o garçom esperar no balcão cheio, porque `vagas.acquire()` bloqueia. Sem ela, o garçom gravaria em `armazenamento[fim]` com a fila cheia e sobrescreveria pedidos ainda não lidos, e a capacidade C seria ultrapassada. Cada `retirar` faz `vagas.release()` para devolver a vaga.
- `pedidos` (Semaphore(0)): é o que faz o cozinheiro esperar no balcão vazio. Sem ele, o cozinheiro teria que ler `armazenamento[inicio]` sem garantia de existir pedido, o que levaria a ler `null` ou pedido já retirado. Como o modo normal proibe espera ocupada, essa espera só existe por causa desse semáforo.
- `mutex` (Semaphore(1)): exclusão mútua sobre `armazenamento`, `inicio`, `fim` e `tamanho` entre `colocar` e `retirar`. Sem ele (é exatamente o experimento sem-mutex) duas threads leem o mesmo `posicao` ao mesmo tempo: um cozinheiro lê `null` e gasta um permit sem tirar pedido, e no fim sobram pedidos na fila sem permit para tirá-los. `tamanho` também é corrompido e a ocupação do log fica errada.
- Obs.: nenhum thread segura o `mutex` enquanto espera `vagas` ou `pedidos` (ele adquire os semáforos de fila antes do mutex e só libera o mutex antes deles), por isso não há ciclo de espera.

**(b) Com um garçom e um cozinheiro só, alguma primitiva poderia ser dispensada?**

`vagas` e `pedidos` continuam necessárias, porque são elas que fazem a espera (e espera ocupada não é permitida). O `mutex` na implementação atual também seria necessário: os dois threads tocam as mesmas variáveis, o garçom escreve `armazenamento[fim]` e incrementa `tamanho` enquanto o cozinheiro lê `armazenamento[inicio]` e decrementa `tamanho`, e as operações podem intercalar (o garçom colocando o pedido seguinte enquanto o cozinheiro retira o anterior). Só daria para dispensar reescrevendo a fila com disciplina de escritor único, cada índice escrito por uma só thread, com leitura atômica; não é o caso aqui.

**(c) Como os cozinheiros terminam sem ficar bloqueados para sempre?**

Pela invariante de que todo `pedidos.release()` de `colocar` acontece depois de gravar o pedido: existe um permit para cada pedido na fila. Se há pedido na fila, algum cozinheiro acorda; se não há, os garçons ainda vão colocar, e cada `retirar` devolve `vagas`. No fim, quando o 30º pedido é registrado, `Balcao.encerrar()` define `encerrado = true` e faz `pedidos.release(2)`: os dois cozinheiros acordam, enxergam a flag dentro de `retirar()` e saem do laço. Como nenhuma thread mantém o `mutex` segurada enquanto bloqueia, deadlock também não acontece.

**(d) Se o balcão fosse um monitor, o que mudaria?**

Deixaria de ser responsabilidade do programador: chamar `acquire`/`release` na ordem certa (um `release` esquecido travaria tudo), a exclusão mútua automática na entrada de cada método e o bloqueio/desbloqueio (`wait`/`notify`). Continuaria precisando ser programado: as condições em laço (`while (tamanho == capacidade) wait()` para o garçom e `while (tamanho == 0) wait()` para o cozinheiro), chamar `notifyAll` na hora certa, o protocolo de encerramento dos cozinheiros, a própria fila (armazenamento e índices), o semáforo dos fornos e o registro dos prontos.

## Os fornos

### Previsão (feita antes de medir)

- Os 3 garçons levam 10 x 140 = 1400 ms para anotar os 30 pedidos (correm em paralelo).
- Cada pedido ocupa forno 100 ms: carga total de forno = 30 x 100 = 3000 ms.
- **k=1:** o forno é o gargalo, 3000 ms de uso serial, e a produção (1400 ms) cabe dentro. Previsão: **3,0 a 3,3 s**.
- **k=2:** 3000/2 = 1500 ms de forno contra 1400 ms de produção, quase empatados. Previsão: **1,5 a 1,8 s**.
- **k=3:** os 3 fornos só adiantam com 3 cozinheiros; são só 2, então no máximo 2 fornos ao mesmo tempo. Previsão: **1,5 a 1,8 s, igual a k=2**.

### Medições (3 execuções cada, modo normal)

| Fornos | Exec 1 | Exec 2 | Exec 3 | Média |
|--------|--------|--------|--------|-------|
| 1      | 3405 ms | 3408 ms | 3386 ms | 3400 ms |
| 2      | 1831 ms | 1829 ms | 1810 ms | 1823 ms |
| 3      | 1822 ms | 1808 ms | 1826 ms | 1819 ms |

Nas 9 execuções o resumo foi sempre `Preparados: 30 | Duplicados: 0 | Perdidos: 0`.

**(a) A previsão se confirmou?**

Na forma qualitativa sim: k=1 levou cerca de 2x mais que k=2 (3400 contra 1823) e k=2 ficou igual a k=3 (1823 contra 1819), como previsto. Numericamente tudo veio um pouco acima do previsto (3,4 s em vez de 3,0-3,3; 1,82 s em vez de 1,5-1,8). A diferença é o sono real do `Thread.sleep`: no Windows o timer tem granularidade de uns 15 ms, então `sleep(100)` dorme na prática uns 109 ms. Com 30 usos de forno isso dá uns 270 ms a mais em k=1 e uns 135 ms em k=2/k=3, quase exatamente o que faltou.

**(b) O que limita o tempo total em cada configuração?**

- **k=1: os fornos.** Os garçons terminam de anotar perto de 1400 ms, mas o último pedido só fica pronto aos 3405 ms. No log os usos vêm encadeados, sem folga: `[ 285 ms] Inicio do forno: Pedido 1` -> `[ 390 ms] Fim do forno` -> `[ 391 ms] Inicio do forno: Pedido 11`. O segundo cozinheiro fica esperando o forno liberar.
- **k=2: os cozinheiros** (empatados com os fornos, já que são 2 e 2). A prova está em k=3.
- **k=3: os cozinheiros.** Com 3 fornos o tempo não mudou (1819 contra 1823 ms) e o log nunca mostra 3 fornos ocupados ao mesmo tempo; o máximo é 2, porque só existem 2 cozinheiros. O terceiro forno fica ocioso.

**(c) O balcão chegou a ficar cheio?**

- **k=1: sim, 22 vezes**, primeira aos 467 ms. Trecho: `[ 467 ms] Pedido 13 colocado pelo Garcom 2 (5/5)` e `[ 606 ms] Pedido 24 colocado pelo Garcom 3 (5/5)`. Acontece porque a produção (3 pedidos a cada 140 ms) é mais rápida que 1 forno (1 pedido a cada uns 100 ms).
- **k=2 e k=3: nunca.** O máximo observado nas 6 execuções foi 4/5. A produção dá uns 0,0214 pedido/ms e o consumo uns 0,02 pedido/ms (2 cozinheiros x 1 a cada 100 ms): a fila cresce bem devagar e não chega a 5.

## Experimento sem-mutex

Aqui só a exclusão mútua do balcão foi desativada (`exclusaoMutuaAtiva = false` em `Balcao`); `vagas`, `pedidos`, fornos e registro continuam iguais.

### Onde coloquei as pausas e por quê

No modo sem-mutex, `Balcao.colocar` e `Balcao.retirar` ganham um `Thread.sleep(2)` entre ler `int posicao = fim` / `int posicao = inicio` e acessar `armazenamento[posicao]` e atualizar `fim` / `inicio`. Escolhi esse ponto porque é exatamente a região que o `mutex` protege, a janela em que duas threads podem enxergar o mesmo índice. Sem a pausa, no Java a janela entre ler e escrever o índice é minúscula e a corrida quase nunca aparece; com 2 ms ela se abre e a falha fica fácil de observar. No modo normal essas pausas não existem, só ficam Ta e Tf, que são tempo de trabalho e não sincronização.

### Evidência

Executei o modo sem-mutex 6 vezes e em todas o programa travou antes do resumo. Uma execução (2 fornos):

```
[  157 ms] Leitura invalida no balcao pelo Cozinheiro 1
[  173 ms] Pedido 1 retirado pelo Cozinheiro 2 (2/5)
[  176 ms] Pedido 11 colocado pelo Garcom 2 (1/5)
[  178 ms] Pedido 21 colocado pelo Garcom 3 (2/5)
[  181 ms] Pedido 1 colocado pelo Garcom 1 (3/5)
...
[ 1696 ms] Fim do forno: Pedido 9 (Cozinheiro 2)
[ 1727 ms] Fim do forno: Pedido 20 (Cozinheiro 1)
```

O log termina aí: os dois cozinheiros ficaram presos em `pedidos.acquire()` e o resumo nunca foi impresso. Contando essa execução inteira: **30 "colocado", 23 "retirado" e 7 "Leitura invalida"**, ou seja, 7 pedidos ficaram presos no balcão sem permit para tirá-los. As outras execuções mostraram o mesmo padrão (7 a 14 leituras inválidas e 7 a 14 pedidos que aparecem no "colocado" e nunca no "retirado"). O log já impresso foi preservado porque cada linha é escrita e descarregada na hora.

### Sequência concreta da falha (com as variáveis do código)

1. Cozinheiro 1 e Cozinheiro 2 chamam `balcao.retirar()` quase juntos. Os dois fazem `pedidos.acquire()` e leem `int posicao = inicio` com `inicio = 0`. Cozinheiro 1 entra no `Thread.sleep(2)`.
2. Cozinheiro 2 acorda, lê `pedido = armazenamento[0]` (um pedido de verdade), escreve `armazenamento[0] = null`, calcula `inicio = (0 + 1) % 5 = 1`, faz `tamanho--`, libera `vagas` e segue para o forno.
3. Cozinheiro 1 acorda e lê `armazenamento[0]`, que agora é `null`. Ele imprime "Leitura invalida no balcao pelo Cozinheiro 1" (a linha dos 157 ms) e faz `continue`.
4. O erro: o `pedidos.acquire()` do passo 1 já tinha consumido um permit e nenhum pedido saiu da fila por conta dele. Dois permits consumidos, um pedido retirado.
5. Isso se repete. Como cada `colocar` faz `pedidos.release()` uma única vez, quando os 30 permits acabam ainda existem 7 pedidos em `armazenamento` sem permit correspondente.
6. Os dois cozinheiros então bloqueiam para sempre em `pedidos.acquire()` (permits = 0 e fila com pedidos) e o programa trava aos 1727 ms antes do resumo. O log impresso mostra o estado incorreto: 7 pedidos registrados como colocado e ausentes do "retirado".

A linha `Fornos: <k> | Preparados: <n> | Duplicados: <n> | Perdidos: <n> | Tempo: <t> ms` aparece no fim de toda execução que termina (todas do modo normal).
