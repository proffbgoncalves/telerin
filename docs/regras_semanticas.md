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
Nomes locais e variável do `para` usam `RegrasDeNomes.verificar` e
`new ConversorDeTipos(...).converter(tipo, Uso.VARIAVEL_LOCAL)` (passada de nomes II). O vínculo
`han` não tem tipo escrito: o símbolo é uma constante `canat_min` criada pela passada II, e só
`RegrasDeNomes.verificar` se aplica ao nome. Para abrir o escopo de uma função, a passada II lê
`ResultadoNomes.simbolosGlobais()` e os declara num `Escopo.global()`.
