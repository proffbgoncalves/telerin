# Regras semânticas verificadas

Cada issue da Etapa 4 acrescenta aqui as regras que implementou. Colunas: a regra, a seção do
enunciado, a passada, a mensagem e o teste. Formato dos diagnósticos:
`arquivo:linha:coluna: erro semântico: descrição`.

## Base (símbolos, tipos, escopos)

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| Um nome só pode ser declarado uma vez por escopo (`Escopo.declarar` devolve `false`) | 22.2 | base | (quem declara reporta) | `EscopoTest` |
| Sombreamento proibido: o nome já visível em escopo de fora não pode ser redeclarado (`Escopo.visivel`) | 22.2 | base | `Sombreamento proibido: x` (issue #16) | `EscopoTest` |
| Inteiros têm largura 8, 16 ou 32; faixa com sinal `-2^(w-1)..2^(w-1)-1`, sem sinal `0..2^w-1` | 22.3 | base | — | `TiposTest` |
| Vetor tem de 1 a 256 elementos | 22.6 | base | — | `TiposTest` |
| Parâmetro de dados é cópia local mutável; constante e recurso não são graváveis | 22.2 | base | — | `SimboloTest` |
| Diagnósticos ordenados por linha e coluna | 22.7 | base | — | `DiagnosticoTest` |

## Passada de nomes: espaço global, assinaturas e tipos escritos

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| Recursos, globais e funções dividem o mesmo espaço de nomes | 22.2 | nomes | `Declaração global duplicada: x` | `ResolvedorNomesTest` |
| Assinaturas de todas as funções são coletadas antes dos corpos | 22.2, 18.2.4 | nomes | — | `ResolvedorNomesTest` |
| Identificadores iguais após NFC são o mesmo nome (duplicata detectada em NFC e NFD) | 5.1 | nomes | `Declaração global duplicada: café` | `ConstrucaoTest`, `ResolvedorNomesTest` |
| Nome iniciado por `__` é reservado | 22.2, 22.8 | nomes | `Nome reservado: __x` | `RegrasDeNomesTest`, `ResolvedorNomesTest` |
| Largura só 8, 16 ou 32 | 22.3 | nomes | `Largura inválida: 7` | `ConversorDeTiposTest` |
| Tamanho de vetor de 1 a 256 | 22.6 | nomes | `Tamanho de vetor inválido: 0` | `ConversorDeTiposTest` |
| Elemento de vetor: inteiro, `duinë`, `né_lambë` ou `duimë_dammë` | 20, 22.6 | nomes | `Tipo inválido para elemento de vetor: lambë` | `ConversorDeTiposTest` |
| `aba_car` só como retorno (nunca variável, constante, parâmetro ou elemento) | 6 | nomes | `Tipo inválido para variável: aba_car` | `ConversorDeTiposTest` |
| `lambë` só como constante (`glanna lambë`); não é parâmetro, retorno nem variável | 22.4 | nomes | `Tipo inválido para parâmetro: lambë` | `ConversorDeTiposTest` |
| `mapa_min` não pode ser global nem constante; pode ser local, parâmetro e retorno | 22.4 | nomes | `Tipo inválido para variável global: mapa_min` | `ConversorDeTiposTest`, `ResolvedorNomesTest` |
| Tipos de recurso só como parâmetro de capacidade (não variável, retorno nem vetor) | 22.5 | nomes | `Tipo inválido para retorno: leper_car` | `ConversorDeTiposTest` |
| Global exige inicializador, exceto o instante | 8, 22.2 | nomes | `Variável global exige inicializador: x` | `ResolvedorNomesTest` |
| Instante global nasce sem inicializador | 22.2 | nomes | `Instante global não admite inicializador: x` | `ResolvedorNomesTest` |

Os nomes de **parâmetros** ganham símbolo na assinatura e são conferidos quanto a `__` aqui;
duplicata e sombreamento de parâmetro ficam para quando o corpo os declara no escopo da função.
A passada de nomes completa é `ResolvedorCorpos.resolver(programa)`, que chama `ResolvedorNomes`.
Nomes locais e variável do `para` usam `RegrasDeNomes.verificar` e
`new ConversorDeTipos(...).converter(tipo, Uso.VARIAVEL_LOCAL)` (passada de nomes II). O vínculo
`han` não tem tipo escrito: o símbolo é uma constante `canat_min` criada pela passada II, e só
`RegrasDeNomes.verificar` se aplica ao nome. Para abrir o escopo de uma função, a passada II lê
`ResultadoNomes.simbolosGlobais()` e os declara num `Escopo.global()`.

## Passada de nomes: corpos, escopos de bloco e usos

`ResolvedorCorpos.resolver(programa)` é a passada de nomes completa: roda a anterior e acrescenta os
vínculos dos corpos. Se ela tiver erros, as demais passadas não rodam.

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| Todo nome usado foi declarado antes (e01) | 22.2 | nomes | `Não foi declarado: x` | `ResolvedorCorposTest` |
| A variável só fica visível depois do seu inicializador | 22.2 | nomes | `Não foi declarado: x` | `ResolvedorCorposTest` |
| Um nome por escopo; parâmetros e o bloco externo da função dividem um escopo (e02) | 22.2 | nomes | `Declaração duplicada: x` (na segunda) | `ResolvedorCorposTest` |
| Nome local não repete nome visível de fora: global, recurso, função ou bloco externo (e30) | 22.2 | nomes | `Sombreamento proibido: x` | `ResolvedorCorposTest` |
| A variável do `vola_delia` cobre condição, atualização e corpo e não existe depois do laço | 22.6 | nomes | `Não foi declarado: i` | `ResolvedorCorposTest` |
| O nome do `han` é constante `canat_min` visível só no primeiro bloco | 22.4 | nomes | `Não foi declarado: b` | `ResolvedorCorposTest` |
| Função e recurso não são valores | 18.2.6, 22.5 | nomes | `Categoria inadequada para valor: f` | `ResolvedorCorposTest` |
| Só função ou procedimento se chama | 18.2.6 | nomes | `Categoria inadequada para chamada: x` | `ResolvedorCorposTest` |
| Destino de `car_duimë`/`car_duinë`, recurso lido e argumento de capacidade são nomes de recurso | 10.4, 22.5 | nomes | `Categoria inadequada para recurso: x` | `ResolvedorCorposTest` |
| Inicializador global só depende de globais anteriores | 22.2 | nomes | `Não foi declarado: a` | `ResolvedorCorposTest` |
| Inicializador global não chama função | 22.1, 22.2 | nomes | `Chamada proibida em inicializador global: f` | `ResolvedorCorposTest` |
| Largura, tipo e `__` valem também para locais (e06, e17, e18) | 22.2, 22.3, 22.8 | nomes | as da tabela anterior | `ResolvedorCorposTest` |

Decisões:

- O valor inicial de recurso em `hauda` não passa por aqui: a seção 22.2 proíbe qualquer nome nele, e a
  passada de recursos já diz isso com uma mensagem mais precisa que "Não foi declarado".
- O alvo de uma atribuição só é ligado ao símbolo; se ele pode receber valor é regra de comandos.

## Passada de tipos I: expressões, constantes e faixas

A passada recusa rodar se a passada de nomes tiver erros (`IllegalStateException`) e usa os
vínculos dela, sem procurar nomes de novo. O tipo e o valor constante de cada expressão saem de
um único percurso (`Sessao.tipoDe(expressao, contexto)`); `verificar(Programa, ResultadoNomes)`
cobre os inicializadores de constantes e de variáveis globais. Operandos com erro propagam
`ERRO` sem nova mensagem (sem cascata). Os diagnósticos de operação binária (operador incompatível,
divisão ou resto por zero e resultado fora da faixa) apontam o token do operador
(`Binaria.posicaoOperador()`), não o início do operando esquerdo; os demais (literal, conversão, bits,
duração, índice) apontam o início do próprio nó.

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| Sem promoção: os dois operandos têm exatamente o mesmo tipo; `canat + duinë` deixou de valer | 6.1.2, 22.3 | tipos | `Operador + incompatível com canat e duinë` | `ExpressoesTest`, `RegrasDeOperadoresTest` |
| Numeral inteiro adota o tipo do outro operando ou do destino; sem nenhum dos dois é `canat`; `canat_min x = 1 + 2;` calcula em 8 bits | 22.3 | tipos | — | `ContextoInteiroTest`, `VerificarProgramaTest` |
| Contexto nunca vira `duinë` nem atravessa conversão ou comparação | 22.3 | tipos | `Operador + incompatível com duinë e canat` | `ContextoInteiroTest` |
| Faixa conferida a cada operação, na largura e no sinal exatos (`255 + 1` em `canat_min`; `200 + 100 - 50` falha em `200 + 100`) | 22.3 | tipos | `Valor fora da faixa de canat_min: 256` | `ConstantesTest`, `VerificarProgramaTest` (e07) |
| `-128` vale em `canat<8>` (literal negado); `- -128` falha na segunda negação | 22.3 | tipos | `Valor fora da faixa de canat<8>: 128` | `ConstantesTest`, `VerificarProgramaTest` |
| Sem conversão implícita: o destino exige o tipo exato (`canat x = canat_min(1);`, `canat_min v = 1.5;`, `canat_min v = né;`) | 22.3 | tipos | `Tipos incompatíveis: esperado canat recebido canat_min` | `ContextoInteiroTest`, `VerificarProgramaTest` (e04, e15) |
| Divisão e resto por divisor constante zero são rejeitados, mesmo com dividendo desconhecido e sob `ye`/`heco_ye` | 22.3, 22.7 | tipos | `Divisão por zero`, `Resto por zero` | `ConstantesTest`, `AvaliadorConstanteTest` |
| Menor valor com sinal por `-1`: a divisão estoura a faixa e o resto também é erro | 22.3 | tipos | `Resto fora da faixa de canat<8>: -128 % -1` | `ConstantesTest`, `AvaliadorConstanteTest` |
| Divisão trunca em direção a zero e o resto leva o sinal do dividendo | 22.3 | tipos | — | `ConstantesTest`, `AvaliadorConstanteTest` |
| `%` só em inteiros (não existe em `duinë`) | 22.3 | tipos | `Operador % incompatível com duinë e duinë` | `ExpressoesTest`, `VerificarProgramaTest` (e16) |
| `abá` só em `né_lambë`; `-` só em inteiros e `duinë`; `ye` e `heco_ye` só em `né_lambë` | 22.3 | tipos | `Operador abá incompatível com canat` | `ExpressoesTest`, `ComparacoesTest` |
| Ordem só em inteiros, `duinë` e `lúmë`; igualdade também em `né_lambë` e `duimë_dammë`; `lambë`, vetor, `mapa_min` e instante não se comparam | 22.3, 22.4 | tipos | `Operador == incompatível com lambë e lambë` | `ComparacoesTest`, `RegrasDeOperadoresTest` |
| Instante: a única aritmética é `instante - instante`, que dá `lúmë` | 22.4 | tipos | `Operador + incompatível com lúmë<lúmë_min> e lúmë<lúmë_min>` | `ExpressoesTest` |
| Duração soma e subtrai e o resultado fica em 0..4294967295 ms | 22.4 | tipos | `Valor fora da faixa de lúmë: -500` | `ConversoesEBitsTest`, `AvaliadorConstanteTest` |
| `lúmë(n, d)` vale `1000*n/d` ms: tem de ser inteiro e caber em `uint32_t` | 22.4, 22.8 | tipos | `Duração inválida: lúmë(1, 3)` | `ConversoesEBitsTest`, `VerificarProgramaTest` (e23) |
| `duinë` em binary32: cada operação arredonda; literal ou resultado infinito não existe; underflow para zero é aceito | 6.1.1, 22.7 | tipos | `Valor fora da faixa de duinë: 1e39` / `Resultado não finito em duinë` | `ConstantesTest`, `AvaliadorConstanteTest` |
| Conversões só entre numéricos; `duinë` para inteiro trunca e confere a faixa; inteiro para `duinë` arredonda | 6.1.2, 22.4 | tipos | `Conversão incompatível: né_lambë para canat` | `ConversoesEBitsTest`, `VerificarProgramaTest` (e24) |
| Largura de bits e de conversão só 8, 16 ou 32; os dados são `canat_min<w>` | 22.3, 22.8 | tipos | `Largura inválida: 7` | `ConversoesEBitsTest` |
| Contagem de deslocamento inteira; constante fora de `0..w-1` é rejeitada mesmo com dado desconhecido | 22.8 | tipos | `Deslocamento fora do intervalo 0 a 7: 8` | `ConversoesEBitsTest`, `VerificarProgramaTest` (e32) |
| Deslocamento à esquerda que perde bits ligados é erro de faixa (na operação) | 22.8 | tipos | `Valor fora da faixa de canat_min: 256` | `ConversoesEBitsTest`, `VerificarProgramaTest` (e32) |
| Contagem de deslocamento não inteira | 22.8 | tipos | `Contagem de deslocamento deve ser inteira: duinë` | `ConversoesEBitsTest` |
| Índice de vetor: qualquer inteiro; constante fora de `0..tamanho-1` é rejeitado; não constante vai para `limitesDinamicos` (V-INDEX na execução) | 20, 22.6 | tipos | `Índice 3 fora do intervalo 0 a 2` | `VetoresTest` |
| Só vetor se indexa; o índice é inteiro | 20, 22.6 | tipos | `Valor não é vetor: x` / `Índice de vetor deve ser inteiro: duinë` | `VetoresTest` |
| Lista vetorial: o destino dá tipo e comprimento; vazia, sem destino ou de comprimento errado é rejeitada; os elementos são sempre tipados | 22.6 | tipos | `Lista vetorial vazia` / `Lista vetorial espera 3 elemento(s), recebeu 2` / `Lista vetorial sem tipo esperado` | `VetoresTest`, `VerificarProgramaTest` (e10, e19) |
| Inicializador de constante e de variável global deve ser expressão constante (nome de constante anterior, literal, operação pura); acesso a vetor não conta | 22.2 | tipos | `Inicializador não constante: x` | `VerificarProgramaTest` |
| Constante com erro no inicializador não repete a mensagem nas referências | 22.2 | tipos | — | `VerificarProgramaTest` |
| Nome de função ou procedimento não é valor; chamada de nome não chamável | 22.2 | tipos | `Identificador não representa valor: f` / `Categoria inadequada para chamada: x` | `ExpressoesTest`, `ContextoInteiroTest` |

O valor dos comandos `Impressao`, `EscritaRecurso`, `Espera` e `InicioSerial` e o valor inicial de recurso
são tipados pela passada de recursos.

Para as outras passadas saberem se uma expressão é constante, `ResultadoTipos` e `Sessao` implementam
`ValoresConstantes` (`valorConstante`, `constanteInteira`, `constante`).

## Passada de tipos II: declarações, comandos, chamadas e retornos

`VerificadorComandos.verificar(programa, nomes, sessao)`, com a mesma sessão da passada de tipos I. Roda
depois de `verificarGlobais` e antes da passada de recursos, porque é aqui que as constantes locais ganham
valor. As chamadas são conferidas em `TipagemDeChamadas`, dentro ou fora de expressão.

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| Inicializador local tem exatamente o tipo declarado (e04, e07, e15) | 22.3 | comandos | `Tipos incompatíveis: esperado canat_min recebido né_lambë` | `VerificadorComandosTest` |
| Constante local exige inicializador constante | 22.2 | comandos | `Inicializador não constante: x` | `VerificadorComandosTest` |
| Vetor: lista com o comprimento exato ou vetor do mesmo tipo (e10, e19) | 22.6 | comandos | `Lista vetorial espera 3 elemento(s), recebeu 2` | `VerificadorComandosTest` |
| Constante, elemento de constante, recurso e função não recebem atribuição (e03) | 22.2 | comandos | `Não é gravável: x` | `VerificadorComandosTest` |
| Valor atribuído tem o tipo do alvo | 22.3 | comandos | `Tipos incompatíveis: ...` | `VerificadorComandosTest` |
| Condição de `né_cava`, `vola_né`, `vola_delia` e `vola_car` é `né_lambë` (e05) | 22.3 | comandos | `Condição deve ser né_lambë: canat` | `VerificadorComandosTest` |
| Condição com `han` é `mapa_min` | 22.4 | comandos | `Condição com han deve ser mapa_min: canat` | `VerificadorComandosTest` |
| Contagem de `vola_canat` é inteira; a negativa constante é rejeitada aqui, a dinâmica falha com R-COUNT | 22.6, 22.7 | comandos | `Contagem de vola_canat deve ser inteira: duinë`, `Contagem de vola_canat negativa: -1` | `VerificadorComandosTest` |
| Seletor de `car_heco` inteiro, lógico ou nível | 22.6 | comandos | `Seletor de car_heco deve ser inteiro, né_lambë ou duimë_dammë: duinë` | `VerificadorComandosTest` |
| Caso constante e do tipo do seletor | 22.6 | comandos | `Valor de car_min deve ser constante` | `VerificadorComandosTest` |
| Casos distintos depois da avaliação constante (e31) | 22.6 | comandos | `Caso duplicado: 1` | `VerificadorComandosTest` |
| Quantidade de argumentos (e11) | 18.2.6 | comandos | `Chamada de somar espera 2 argumento(s), recebeu 1` | `VerificadorComandosTest` |
| Argumento de dado tem o tipo do parâmetro | 18.2.6, 22.3 | comandos | `Tipos incompatíveis: ...` | `VerificadorComandosTest` |
| Procedimento não é valor (e34) | 18.2.6 | comandos | `Procedimento mostrar não produz valor` | `VerificadorComandosTest` |
| Função devolve o tipo da assinatura (e12) | 22.6 | comandos | `Tipos incompatíveis: ...`, `Função f deve devolver canat` | `VerificadorComandosTest` |
| Procedimento, `minya` e `vola` só usam `auta;` | 22.6 | comandos | `Procedimento p não devolve valor: use auta;`, `Bloco vola não devolve valor: use auta;` | `VerificadorComandosTest` |

## Compilação e execução

Rejeitado na compilação: tudo o que está nas tabelas deste documento, em todos os corpos, inclusive os de
funções nunca chamadas. Quando o valor só é conhecido na execução, o programa é aceito e a verificação fica
para o código gerado (seção 22.7):

| Falha | Quando depende da execução |
|---|---|
| I-RANGE, I-ZERO | operação ou conversão inteira com operando não constante |
| F-RANGE, F-ZERO | operação em `duinë` com operando não constante |
| B-SHIFT | contagem de deslocamento não constante |
| T-RANGE | soma ou subtração de durações não constantes |
| R-COUNT | contagem de `vola_canat` não constante |
| V-INDEX | índice não constante (`ResultadoTipos.limitesDinamicos()`) |

## Passada de fluxo: laços, retornos e recursão

`VerificadorFluxo.verificar(programa, nomes)`, sobre a AST já vinculada. Verifica todos os corpos,
inclusive os de funções nunca chamadas e o código depois de um `auta`.

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| `lanca` só dentro de laço explícito; seleção e o bloco `vola` não contam (e08) | 22.6 | fluxo | `lanca fora de laço` | `VerificadorFluxoTest` |
| `vola_minya` só dentro de laço explícito (e09) | 22.6 | fluxo | `vola_minya fora de laço` | `VerificadorFluxoTest` |
| O contexto de laço não atravessa função (e22) | 22.7 | fluxo | `lanca fora de laço` | `VerificadorFluxoTest` |
| Função com resultado retorna em todos os caminhos: `né_cava` só garante com `heco`, `car_heco` só com padrão, laço nunca (e35) | 22.6 | fluxo | `Nem todos os caminhos retornam: f` (no nome da função) | `VerificadorFluxoTest` |
| Recursão direta (e36) e indireta (e29) proibidas | 18.2.6, 22.6 | fluxo | `Recursão proibida: a -> b -> a` (na chamada que fecha o ciclo) | `VerificadorFluxoTest` |

## Recursos do Mega, serial e instantes

Passada `VerificadorRecursos` (pacote `semantica.recursos`):
`verificar(Programa, ResultadoNomes, Sessao)`. Usa os vínculos da passada de nomes: um nome sem
vínculo é ignorado nas regras de capacidade e de instante; nos valores que a sessão tipa, um nome sem
vínculo é bug de quem montou a AST e a sessão lança `IllegalStateException`. Os tipos, as faixas e as constantes vêm da
`Sessao` da passada de tipos I, que quem chama cria uma por programa (`VerificadorTipos.sessao`) e
passa para cá depois de `verificarGlobais`. Cada valor que esta passada tipa (valor inicial de
recurso, valor de `car_duimë`, `car_duinë`, `lúmë_dammë`, `pet`, `pet_lanca` e `pet_min`) é tipado
uma única vez, com o tipo esperado como contexto (`Sessao.exigir`): o numeral `65` de `pet_min` nasce
`canat_min`. As mensagens de tipo, de faixa e de duração desses valores (`Tipos incompatíveis`,
`Valor fora da faixa de canat_min`, `Duração inválida`) são da sessão e saem em
`sessao.resultado().problemas()`; as regras de hardware saem em `ResultadoRecursos`. Quem integra
junta as duas listas. Valor que já é `ERRO` não gera segunda mensagem.

| Regra | Seção | Passada | Mensagem | Teste |
|---|---|---|---|---|
| `leper(n)` aceita de 0 a 69 | 22.5 | recursos | `Pino digital inválido: 70 (leper aceita de 0 a 69)` | `RegrasDePinoTest` |
| `leper_duinë(n)` aceita de 0 a 15 | 22.5 | recursos | `Canal analógico inválido: 16 (leper_duinë aceita de 0 a 15)` | `RegrasDePinoTest` |
| `leper_duinë` só serve a `duinë_mapa` | 22.5 | recursos | `leper_duinë só serve a duinë_mapa: led` | `RegrasDePinoTest` |
| `duinë_mapa` exige `leper_duinë` | 22.5 | recursos | `duinë_mapa exige leper_duinë: sensor` | `RegrasDePinoTest` |
| Conflito de pino físico: 54 a 69 são A0 a A15; o segundo recurso recebe o erro (e26) | 22.5 | recursos | `Conflito de pino físico 54: b usa o mesmo pino de a` | `RegrasDePinoTest`, `VerificadorRecursosTest` |
| `leper_car` exige valor inicial `duimë` ou `dammë` (e27); o tipo do valor é conferido pela sessão (`exigir` com `duimë_dammë`) | 22.5 | recursos + tipos | `Valor inicial obrigatório: led (leper_car exige duimë ou dammë)`; `Tipos incompatíveis: esperado duimë_dammë recebido canat` | `RegrasDePinoTest` |
| `duinë_car` exige valor inicial de 0 a 255, calculado em `canat_min` pela sessão (`100 + 100` vale, `255 + 1` e `-1` não; a faixa é da sessão) | 22.5 | recursos + tipos | `Valor inicial obrigatório: m (duinë_car exige um canat_min de 0 a 255)`; `Valor fora da faixa de canat_min: 256`; `Tipos incompatíveis: esperado canat_min recebido duinë`; `Valor inicial de duinë_car deve ser um inteiro constante: m` (salvaguarda, sem teste: só se a sessão aceitar um valor fechado e não souber calculá-lo) | `RegrasDePinoTest` (as demais mensagens) |
| `duinë_car` só em pino PWM (2 a 13 ou 44 a 46) (e25) | 22.5 | recursos | `Pino sem PWM: 22 (duinë_car aceita 2 a 13 ou 44 a 46)` | `RegrasDePinoTest`, `VerificadorRecursosTest` |
| Valor inicial de recurso é fechado: sem nomes, chamadas nem leituras | 22.2 | recursos | `Valor inicial de recurso deve ser fechado, sem nomes, chamadas nem leituras: led` | `RegrasDePinoTest` |
| Entradas (`leper_mapa`, `leper_duimë`, `duinë_mapa`) proíbem inicializador | 22.5 | recursos | `Entrada não admite valor inicial: botao` | `RegrasDePinoTest` |
| Com serial em uso, os pinos físicos 0 e 1 são reservados (e28) | 22.5 | recursos | `Pino reservado pela serial: 1 (os pinos 0 e 1 são da UART0)` | `RegrasDePinoTest`, `VerificadorRecursosTest` |
| Qualquer operação serial no arquivo (`pet`, `pet_lanca`, `pet_min`, `mapa`, `minya_lambë`, mesmo em função não chamada) exige `minya_lambë` em `minya` | 10.2, 22.5 | recursos | `Operação serial exige minya_lambë como primeiro item de minya` | `RegrasDeSerialTest` |
| `minya_lambë` é o primeiro item de `minya`: declaração ou comando antes é erro (e20) | 10.2, 22.5 | recursos | `minya_lambë deve ser o primeiro item de minya` | `RegrasDeSerialTest`, `VerificadorRecursosTest` |
| Exatamente um `minya_lambë` | 22.5 | recursos | `minya_lambë repetido: só um é permitido` | `RegrasDeSerialTest` |
| `minya_lambë` proibido fora do topo de `minya` (funções, `vola`, blocos aninhados) | 22.5 | recursos | `minya_lambë só é permitido como primeiro item de minya` | `RegrasDeSerialTest` |
| Taxa serial: 9600, 19200, 38400, 57600 ou 115200 (decimal, hexadecimal ou binário) | 22.5 | recursos | `Taxa serial inválida: 1200 (use 9600, 19200, 38400, 57600 ou 115200)` | `RegrasDeSerialTest` |
| `ela car_duimë` só escreve em `leper_car` (e14) | 22.5 | recursos | `Recurso inadequado para car_duimë: botao é leper_mapa, exige leper_car` | `RegrasDeCapacidadeTest`, `VerificadorRecursosTest` |
| O valor de `ela car_duimë` é `duimë_dammë` (e13: `né` não vale) | 22.5 | recursos + tipos | `Tipos incompatíveis: esperado duimë_dammë recebido né_lambë` (posição do valor) | `RegrasDeValoresTest`, `VerificadorRecursosTest` |
| O valor de `ela car_duinë` é `canat_min` (de 0 a 255; `aba_né`, `duinë`, `canat` e `256` não valem) | 22.5 | recursos + tipos | `Tipos incompatíveis: esperado canat_min recebido canat`; `Valor fora da faixa de canat_min: 256` | `RegrasDeValoresTest` |
| O valor de `ela lúmë_dammë` é `lúmë` (e23: `lúmë(1, 3)` não é inteiro em milissegundos) | 22.4, 22.8 | recursos + tipos | `Duração inválida: lúmë(1, 3)`; `Tipos incompatíveis: esperado lúmë recebido canat` | `RegrasDeValoresTest`, `VerificadorRecursosTest` |
| O valor de `ela pet_min` é `canat_min` (`65` vale, `300` não) | 22.5 | recursos + tipos | `Valor fora da faixa de canat_min: 300`; `Tipos incompatíveis: esperado canat_min recebido lambë` | `RegrasDeValoresTest` |
| `ela pet` e `ela pet_lanca` imprimem inteiros, texto, lógicos, níveis, durações e `duinë`; não imprimem instante, vetor, recurso, opcional nem procedimento | 22.5 | recursos | `Tipo não imprimível: lúmë<lúmë_min>` (idem `mapa_min`, `[canat; 3]`, `leper_car`) | `RegrasDeValoresTest` |
| `ela car_duinë` só escreve em `duinë_car` | 22.5 | recursos | `Recurso inadequado para car_duinë: led é leper_car, exige duinë_car` | `RegrasDeCapacidadeTest` |
| `mapa_duimë` só lê `leper_mapa` ou `leper_duimë` | 22.5 | recursos | `Recurso inadequado para mapa_duimë: led é leper_car, exige leper_mapa ou leper_duimë` | `RegrasDeCapacidadeTest` |
| `mapa_duinë` só lê `duinë_mapa` | 22.5 | recursos | `Recurso inadequado para mapa_duinë: botao é leper_mapa, exige duinë_mapa` | `RegrasDeCapacidadeTest` |
| Argumento de parâmetro de recurso é só o nome de um recurso ou parâmetro de capacidade | 22.5 | recursos | `Argumento do parâmetro saida deve ser o nome de um recurso duinë_car` | `RegrasDeCapacidadeTest` |
| Capacidade do argumento idêntica à do parâmetro | 22.5 | recursos | `Parâmetro saida exige duinë_car, mas led é leper_car` | `RegrasDeCapacidadeTest` |
| Instante global adiado não é lido antes de receber valor (e33) | 22.2 | recursos | `Instante global lido antes de ser inicializado: inicio` | `RegrasDeInstanteTest`, `VerificadorRecursosTest` |
| Chamada de função do usuário proibida em `minya` até os instantes adiados serem inicializados (inclusive em expressões) | 18.2.6, 22.2 | recursos | `Chamada de função do usuário antes de inicializar os instantes globais: g` | `RegrasDeInstanteTest` |
| A primeira atribuição do instante vem numa sequência incondicional de atribuições no início de `minya` (depois do `minya_lambë`); outro item antes de completá-la a interrompe | 22.2 | recursos | `Instante global deve ser atribuído antes de qualquer outro comando de minya: inicio` | `RegrasDeInstanteTest` |
| Todo instante adiado recebe valor em `minya` | 22.2 | recursos | `Instante global nunca recebe valor em minya: inicio` | `RegrasDeInstanteTest` |

Esta passada só funciona com os vínculos dos usos de nomes (passada de nomes II): um nome sem vínculo
é ignorado pelas regras de capacidade e de instante, e uma atribuição em `minya` cujo destino não tem vínculo suspende em silêncio a
verificação dos instantes (o nome já é erro da passada de nomes; uma segunda mensagem aqui seria
cascata). Sem esses vínculos, as regras de capacidade (e14), de argumento de recurso e de leitura de
instante (e33) não disparam, e a sessão de tipos exige vínculo para todo nome que ela tipa.

Decisões:

- `leper_car`: o valor inicial fechado é tipado por `Sessao.exigir(valor, duimë_dammë)`; a mensagem de
  tipo é da sessão e não há mais "deve ser duimë ou dammë" nesta passada (um só dono por mensagem).
- `duinë_car`: a faixa e o tipo do valor inicial são da sessão (`exigir(valor, canat_min)`). Esta
  passada só acrescenta a salvaguarda "deve ser um inteiro constante", que não aparece com a
  aritmética de hoje.
- A taxa de `minya_lambë` é um numeral (`Inteiro`), não uma expressão: a conferência das cinco taxas
  fica em `RegrasDeSerial`, sem passar pela sessão, e não há mensagem duplicada.
- `pet` e `pet_lanca` seguem a seção 22.5 ao pé da letra: aceitam inteiros (qualquer largura),
  texto, `né_lambë`, `duimë_dammë`, `lúmë` (milissegundos) e `duinë`; recusam `lúmë<lúmë_min>`
  (instante), vetor, recurso, `mapa_min` (opcional) e valor sem resultado. Leitura serial é
  `mapa_min`: para imprimi-la, use `mapa han x` (a variável de `han` é `canat_min`).
- `minya_lambë` fora de `minya` (função, `vola`, bloco aninhado) gera só "só é permitido como primeiro
  item de minya": a mensagem "exige minya_lambë" só aparece quando não há nenhum `minya_lambë` no
  arquivo.
- Leitura serial dentro de um inicializador global ou de recurso não conta como uso da serial: esses
  valores são fechados (seção 22.2) e a leitura já é rejeitada ali.

Fora desta passada: "só se subtrai instante de instante" e "sem comparação de instantes" ficam com a
passada de tipos de expressões; o valor das demais atribuições, declarações e retornos, com a passada
de comandos. Recurso retornado ou guardado em vetor: `ConversorDeTipos` já recusa o tipo de recurso
como retorno, variável e elemento de vetor; usar o nome de um recurso como valor (`auta motor;`,
`[motor]`) depende da categoria do nome (passada de nomes II) e da passada de comandos.
