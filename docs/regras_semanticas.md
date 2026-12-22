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
