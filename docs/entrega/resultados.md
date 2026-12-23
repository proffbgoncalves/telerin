# Resultados dos testes

Gerado por `testes/entrega/registrar.py`; não edite à mão. O observado é o que o compilador respondeu nesta execução.

- Java: `openjdk version "21.0.13.1" 2026-11-17`
- g++: 13.3.0
- ANTLR (gerador e runtime): 4.13.2
- arduino-cli: 1.6.1
- Core `arduino:avr`: 1.8.8

| Grupo | Passaram |
|---|---|
| Etapa 1: programas válidos | 7 de 7 |
| Etapa 1: erros léxicos | 9 de 9 |
| Etapa 2: programas válidos | 16 de 16 |
| Etapa 2: erros sintáticos | 69 de 69 |
| Etapa 2: erros só semânticos, que o parser aceita | 35 de 35 |
| Etapa 3: AST (`--ast`) | 3 de 3 |
| Etapa 4: programas válidos | 17 de 17 |
| Etapa 4: erros semânticos | 37 de 37 |
| Etapa 5: representação (`--ri`) | 8 de 8 |
| Etapa 6: comportamento do código gerado, no simulador | 10 de 10 |
| Etapa 6: falhas de execução, no simulador | 17 de 17 |
| Etapa 7: compilação para `arduino:avr:mega` | 3 de 3 |
| Entradas inválidas com `--saida`: código 1 e nenhum `.ino`, nem o antigo | 115 de 115 |

## Etapa 1: programas válidos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/lexico/validos/01_programa_ola.tel` | 28 tokens + EOF, sem erro | código 0, 29 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/02_palavras_reservadas.tel` | 59 tokens próprios, nenhum `ID` | código 0, 60 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/03_identificadores.tel` | `lume`, `tharma_min`, `volaSensor`, `casa` etc. viram `ID`; `þarma_min` é `SHIFT_LEFT`; `aba_né` é `FALSE`; `abá né` é `NOT TRUE` | código 0, 14 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/04_literais.tel` | `0xE+1` vira `INT_LITERAL PLUS INT_LITERAL`; `-128` vira `MINUS INT_LITERAL`; strings preservadas | código 0, 21 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/05_comentarios.tel` | comentários descartados; `/* ... */` dentro de string continua `STRING_LITERAL` | código 0, 25 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/06_reservadas_nfd.tel` | `BOOL_TYPE`, `TRUE`, `TIME_TYPE` | código 0, 16 linhas de tokens, sem erro | sim |
| `testes/lexico/validos/07_bom_crlf_cr.tel` | `hauda` 1:1, `minya` 2:1, `vola` 3:1 | código 0, 13 linhas de tokens, sem erro | sim |

## Etapa 1: erros léxicos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/lexico/invalidos/01_binario_invalido.tel` | numeral inválido | 1:19: erro léxico: numeral inválido '0b102' | sim |
| `testes/lexico/invalidos/02_numeral_seguido_de_letras.tel` | numeral inválido | 1:11: erro léxico: numeral inválido '2contador' | sim |
| `testes/lexico/invalidos/03_string_nao_fechada.tel` | string não fechada | 1:9: erro léxico: string não fechada na mesma linha | sim |
| `testes/lexico/invalidos/04_escape_invalido.tel` | escape inválido | 1:13: erro léxico: escape inválido '\q' em string (permitidos: \n \r \t \" \\) | sim |
| `testes/lexico/invalidos/05_comentario_nao_fechado.tel` | comentário não fechado | 2:1: erro léxico: comentário de bloco não fechado (falta */) | sim |
| `testes/lexico/invalidos/06_caractere_invalido.tel` | caractere inválido | 1:19: erro léxico: caractere inválido '@' (U+0040) | sim |
| `testes/lexico/invalidos/07_espaco_unicode.tel` | caractere inválido | 1:14: erro léxico: caractere inválido U+00A0 | sim |
| `testes/lexico/invalidos/08_string_com_nul.tel` | U+0000 proibido | 1:11: erro léxico: caractere U+0000 não é permitido em string | sim |
| `testes/lexico/invalidos/09_utf8_malformado.tel` | erro de leitura | erro de leitura: UTF-8 malformado na linha 1, coluna 18 (byte 0xFF) | sim |

## Etapa 2: programas válidos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/sintatico/validos/01_estrutura_minima.tel` | aceito, com a árvore | código 0, árvore de 19 linhas | sim |
| `testes/sintatico/validos/02_declaracoes_tipos.tel` | aceito, com a árvore | código 0, árvore de 505 linhas | sim |
| `testes/sintatico/validos/03_funcoes.tel` | aceito, com a árvore | código 0, árvore de 365 linhas | sim |
| `testes/sintatico/validos/04_condicao_selecao.tel` | aceito, com a árvore | código 0, árvore de 475 linhas | sim |
| `testes/sintatico/validos/05_repeticoes.tel` | aceito, com a árvore | código 0, árvore de 430 linhas | sim |
| `testes/sintatico/validos/06_vetores_expressoes.tel` | aceito, com a árvore | código 0, árvore de 908 linhas | sim |
| `testes/sintatico/validos/e01_secao4_minimo.tel` | aceito, com a árvore | código 0, árvore de 19 linhas | sim |
| `testes/sintatico/validos/e02_secao4_mensagem.tel` | aceito, com a árvore | código 0, árvore de 62 linhas | sim |
| `testes/sintatico/validos/e03_secao4_2_paralelo.tel` | aceito, com a árvore | código 0, árvore de 46 linhas | sim |
| `testes/sintatico/validos/e04_secao6_1_4_media.tel` | aceito, com a árvore | código 0, árvore de 144 linhas | sim |
| `testes/sintatico/validos/e05_secao8_instante_global.tel` | aceito, com a árvore | código 0, árvore de 45 linhas | sim |
| `testes/sintatico/validos/e06_secao18_2_3_somar_mostrar.tel` | aceito, com a árvore | código 0, árvore de 167 linhas | sim |
| `testes/sintatico/validos/e07_secao19_1_led.tel` | aceito, com a árvore | código 0, árvore de 59 linhas | sim |
| `testes/sintatico/validos/e08_secao19_2_pwm.tel` | aceito, com a árvore | código 0, árvore de 319 linhas | sim |
| `testes/sintatico/validos/e09_secao25_programa_completo.tel` | aceito, com a árvore | código 0, árvore de 594 linhas | sim |
| `testes/sintatico/validos/e10_trechos_das_secoes.tel` | aceito, com a árvore | código 0, árvore de 2026 linhas | sim |

## Etapa 2: erros sintáticos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/sintatico/invalidos/01_minya_sem_cava.tel` | erro sintático em "{" na linha 4. | 4:7: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/02_cava_antes_de_minya.tel` | erro sintático em "cava" na linha 4. | 4:1: erro sintático: 'cava' sobrando; era esperado um de tipo, 'minya', 'glanna', 'car' | sim |
| `testes/sintatico/invalidos/03_sem_minya.tel` | erro sintático em "vola" na linha 4. | 4:1: erro sintático: encontrado 'vola', mas era esperado um de tipo, 'minya', 'glanna', 'car' | sim |
| `testes/sintatico/invalidos/04_blocos_fora_de_ordem.tel` | erro sintático em "vola" na linha 4. | 4:1: erro sintático: encontrado 'vola', mas era esperado um de tipo, 'minya', 'glanna', 'car' | sim |
| `testes/sintatico/invalidos/05_conteudo_apos_vola.tel` | erro sintático em "canat" na linha 6. | 6:1: erro sintático: encontrado 'canat', mas era esperado fim do arquivo | sim |
| `testes/sintatico/invalidos/06_local_sem_inicializador.tel` | erro sintático em ";" na linha 6. | 6:20: erro sintático: encontrado ';', mas era esperado um de '<', identificador | sim |
| `testes/sintatico/invalidos/07_comparacao_encadeada.tel` | erro sintático no segundo "<" da linha 6. | 6:24: erro sintático: comparações não podem ser encadeadas: '<' aparece depois de outra comparação (use ye para combinar) | sim |
| `testes/sintatico/invalidos/08_leitura_com_parenteses.tel` | erro sintático em "(" na linha 6. | 6:28: erro sintático: '(' sobrando; era esperado identificador | sim |
| `testes/sintatico/invalidos/09_indice_sobre_chamada.tel` | erro sintático em "[" na linha 6. | 6:22: erro sintático: falta ';' antes de '[' | sim |
| `testes/sintatico/invalidos/10_operando_faltando.tel` | erro sintático em ";" na linha 6. | 6:19: erro sintático: encontrado ';', mas era esperado uma expressão | sim |
| `testes/sintatico/invalidos/11_mais_unario.tel` | erro sintático em "+" na linha 6. | 6:15: erro sintático: '+' sobrando; era esperado uma expressão | sim |
| `testes/sintatico/invalidos/12_ela_com_atribuicao.tel` | erro sintático em "=" na linha 6. | 6:19: erro sintático: encontrado '=', mas era esperado '(' | sim |
| `testes/sintatico/invalidos/13_ela_com_parenteses.tel` | erro sintático em "(" na linha 6. | 6:9: erro sintático: '(' não era esperado aqui | sim |
| `testes/sintatico/invalidos/14_chamada_sem_ela.tel` | erro sintático em "(" na linha 6. | 6:12: erro sintático: chamada usada como comando precisa de 'ela': escreva ela mostrar(...); | sim |
| `testes/sintatico/invalidos/15_escrita_sem_han.tel` | erro sintático em "128" na linha 6. | 6:25: erro sintático: encontrado numeral '128', mas era esperado um de 'han', 'ye', 'heco_ye', '+', '-', '*', '/', '%', entre outros | sim |
| `testes/sintatico/invalidos/16_han_antes_da_acao.tel` | erro sintático em "han" na linha 6. | 6:9: erro sintático: 'han' não era esperado aqui | sim |
| `testes/sintatico/invalidos/17_lanca_com_parenteses.tel` | erro sintático em "(" na linha 6. | 6:10: erro sintático: encontrado '(', mas era esperado ';' | sim |
| `testes/sintatico/invalidos/18_atribuicao_encadeada.tel` | erro sintático no segundo "=" da linha 6. | 6:11: erro sintático: encontrado '=', mas era esperado um de 'ye', 'heco_ye', '+', '-', '*', '/', '%', '<=', entre outros | sim |
| `testes/sintatico/invalidos/19_comando_vazio.tel` | erro sintático em ";" na linha 6. | 6:5: erro sintático: ';' sobrando; era esperado um de tipo, 'glanna', 'auta', 'ela', 'né_cava', 'car_heco', 'vola_né', 'vola_canat', entre outros | sim |
| `testes/sintatico/invalidos/20_para_com_um_ponto_e_virgula.tel` | erro sintático em ")" na linha 6. | 6:21: erro sintático: falta ';' antes de ')' | sim |
| `testes/sintatico/invalidos/21_faca_sem_ponto_e_virgula.tel` | erro sintático em "}" na linha 7. | 7:1: erro sintático: falta ';' antes de '}' | sim |
| `testes/sintatico/invalidos/22_condicao_sem_cava.tel` | erro sintático em "ela" na linha 6. | 6:16: erro sintático: encontrado 'ela', mas era esperado um de 'cava', 'han' | sim |
| `testes/sintatico/invalidos/23_selecao_sem_caso.tel` | erro sintático em "heco" na linha 7. | 7:9: erro sintático: encontrado 'heco', mas era esperado 'car_min' | sim |
| `testes/sintatico/invalidos/24_funcao_sem_cava.tel` | erro sintático em "{" na linha 4. | 4:17: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/25_caso_sem_cava.tel` | erro sintático em "{" na linha 7. | 7:19: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/26_laco_sem_cava.tel` | erro sintático em "{" na linha 6. | 6:16: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/27_pino_com_expressao.tel` | erro sintático em "+" na linha 4. | 4:30: erro sintático: encontrado '+', mas era esperado ')' | sim |
| `testes/sintatico/invalidos/28_duracao_com_expressao.tel` | erro sintático em "x" na linha 6. | 6:25: erro sintático: encontrado identificador 'x', mas era esperado numeral inteiro | sim |
| `testes/sintatico/invalidos/29_destino_han_nao_identificador.tel` | erro sintático em "[" na linha 6. | 6:33: erro sintático: falta ';' antes de '[' | sim |
| `testes/sintatico/invalidos/30_hauda_com_variavel.tel` | erro sintático em "canat" na linha 4. | 4:5: erro sintático: encontrado 'canat', mas era esperado um de 'leper_mapa', 'leper_duimë', 'leper_car', 'duinë_mapa', 'duinë_car', '}' | sim |
| `testes/sintatico/invalidos/e01_sem_hauda.tel` | erro sintático. | 3:1: erro sintático: encontrado 'minya', mas era esperado 'hauda' | sim |
| `testes/sintatico/invalidos/e02_sem_minya.tel` | erro sintático. | 3:15: erro sintático: encontrado 'vola', mas era esperado um de tipo, 'minya', 'glanna', 'car' | sim |
| `testes/sintatico/invalidos/e03_sem_vola.tel` | erro sintático. | 5:1: erro sintático: encontrado fim do arquivo, mas era esperado 'vola' | sim |
| `testes/sintatico/invalidos/e04_blocos_fora_de_ordem.tel` | erro sintático. | 3:1: erro sintático: encontrado 'minya', mas era esperado 'hauda' | sim |
| `testes/sintatico/invalidos/e05_token_apos_vola.tel` | erro sintático. | 6:1: erro sintático: encontrado 'ela', mas era esperado fim do arquivo | sim |
| `testes/sintatico/invalidos/e06_segunda_sequencia.tel` | erro sintático. | 6:1: erro sintático: encontrado 'hauda', mas era esperado fim do arquivo | sim |
| `testes/sintatico/invalidos/e07_minya_sem_cava.tel` | erro sintático. | 4:7: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/e08_cava_antes_de_minya.tel` | erro sintático. | 4:1: erro sintático: 'cava' sobrando; era esperado um de tipo, 'minya', 'glanna', 'car' | sim |
| `testes/sintatico/invalidos/e09_minya_casa.tel` | erro sintático. | 4:7: erro sintático: encontrado identificador 'casa', mas era esperado 'cava' | sim |
| `testes/sintatico/invalidos/e10_funcao_sem_cava.tel` | erro sintático. | 4:17: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/e11_caso_sem_cava.tel` | erro sintático. | 8:33: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/e12_laco_sem_cava.tel` | erro sintático. | 8:18: erro sintático: falta 'cava' antes de '{' | sim |
| `testes/sintatico/invalidos/e13_cava_antes_da_condicao.tel` | erro sintático. | 9:5: erro sintático: 'cava' sobrando; era esperado um de tipo, 'glanna', 'auta', 'ela', 'né_cava', 'car_heco', 'vola_né', 'vola_canat', entre outros | sim |
| `testes/sintatico/invalidos/e14_falta_ponto_e_virgula.tel` | erro sintático. | 9:1: erro sintático: falta ';' antes de '}' | sim |
| `testes/sintatico/invalidos/e15_condicao_sem_bloco.tel` | erro sintático. | 8:16: erro sintático: encontrado 'ela', mas era esperado um de 'cava', 'han' | sim |
| `testes/sintatico/invalidos/e16_para_sem_segundo_separador.tel` | erro sintático. | 8:21: erro sintático: falta ';' antes de ')' | sim |
| `testes/sintatico/invalidos/e17_faca_sem_ponto_e_virgula.tel` | erro sintático. | 9:1: erro sintático: falta ';' antes de '}' | sim |
| `testes/sintatico/invalidos/e18_lanca_com_parenteses.tel` | erro sintático. | 8:10: erro sintático: encontrado '(', mas era esperado ';' | sim |
| `testes/sintatico/invalidos/e19_operando_faltando.tel` | erro sintático. | 8:27: erro sintático: encontrado ';', mas era esperado uma expressão | sim |
| `testes/sintatico/invalidos/e20_local_sem_inicializador.tel` | erro sintático. | 8:20: erro sintático: encontrado ';', mas era esperado um de '<', identificador | sim |
| `testes/sintatico/invalidos/e21_ela_valor_igual.tel` | erro sintático. | 8:15: erro sintático: encontrado '=', mas era esperado '(' | sim |
| `testes/sintatico/invalidos/e22_parentese_aberto.tel` | erro sintático. | 8:29: erro sintático: falta ')' antes de ';' | sim |
| `testes/sintatico/invalidos/e23_pwm_na_ordem_errada.tel` | erro sintático. | 10:25: erro sintático: encontrado numeral '128', mas era esperado um de 'han', 'ye', 'heco_ye', '+', '-', '*', '/', '%', entre outros | sim |
| `testes/sintatico/invalidos/e24_han_antes_da_operacao.tel` | erro sintático. | 10:9: erro sintático: 'han' não era esperado aqui | sim |
| `testes/sintatico/invalidos/e25_escrita_sem_han.tel` | erro sintático. | 10:25: erro sintático: falta 'han' antes de identificador 'led' | sim |
| `testes/sintatico/invalidos/e26_destino_expressao.tel` | erro sintático. | 10:33: erro sintático: encontrado '+', mas era esperado um de 'han', 'ye', 'heco_ye', '+', '-', '*', '/', '%', entre outros | sim |
| `testes/sintatico/invalidos/e27_ela_resultado_igual.tel` | erro sintático. | 8:19: erro sintático: encontrado '=', mas era esperado '(' | sim |
| `testes/sintatico/invalidos/e28_ela_condicao.tel` | erro sintático. | 8:9: erro sintático: 'né_cava' não era esperado aqui | sim |
| `testes/sintatico/invalidos/e29_ela_entre_parenteses.tel` | erro sintático. | 8:9: erro sintático: '(' não era esperado aqui | sim |
| `testes/sintatico/invalidos/e30_chamada_sem_ela.tel` | erro sintático. | 8:12: erro sintático: chamada usada como comando precisa de 'ela': escreva ela mostrar(...); | sim |
| `testes/sintatico/invalidos/e31_comparacao_encadeada.tel` | erro sintático. | 8:36: erro sintático: comparações não podem ser encadeadas: '<' aparece depois de outra comparação (use ye para combinar) | sim |
| `testes/sintatico/invalidos/e32_atribuicao_encadeada.tel` | erro sintático. | 8:11: erro sintático: encontrado '=', mas era esperado um de 'ye', 'heco_ye', '+', '-', '*', '/', '%', '<=', entre outros | sim |
| `testes/sintatico/invalidos/e33_atribuicao_na_condicao.tel` | erro sintático. | 8:16: erro sintático: encontrado '=', mas era esperado um de 'ye', 'heco_ye', '+', '-', '*', '/', '%', '<=', entre outros | sim |
| `testes/sintatico/invalidos/e34_mais_unario.tel` | erro sintático. | 8:15: erro sintático: '+' sobrando; era esperado uma expressão | sim |
| `testes/sintatico/invalidos/e35_leitura_com_parenteses.tel` | erro sintático. | 10:31: erro sintático: '(' sobrando; era esperado identificador | sim |
| `testes/sintatico/invalidos/e36_leitura_de_construtor.tel` | erro sintático. | 8:34: erro sintático: encontrado 'leper_duinë', mas era esperado identificador | sim |
| `testes/sintatico/invalidos/e37_leitura_de_pino_numerico.tel` | erro sintático. | 8:32: erro sintático: encontrado numeral '2', mas era esperado identificador | sim |
| `testes/sintatico/invalidos/e38_indice_sobre_chamada.tel` | erro sintático. | 8:26: erro sintático: falta ';' antes de '[' | sim |
| `testes/sintatico/invalidos/e39_comando_vazio.tel` | erro sintático. | 8:5: erro sintático: ';' sobrando; era esperado um de tipo, 'glanna', 'auta', 'ela', 'né_cava', 'car_heco', 'vola_né', 'vola_canat', entre outros | sim |

## Etapa 2: erros só semânticos, que o parser aceita

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/sintatico/semanticos/01_erros_semanticos.tel` | aceito, com a árvore | código 0, árvore de 236 linhas | sim |
| `testes/sintatico/semanticos/e01_nome_nao_declarado.tel` | aceito, com a árvore | código 0, árvore de 42 linhas | sim |
| `testes/sintatico/semanticos/e02_nome_duplicado.tel` | aceito, com a árvore | código 0, árvore de 63 linhas | sim |
| `testes/sintatico/semanticos/e03_reatribui_constante.tel` | aceito, com a árvore | código 0, árvore de 63 linhas | sim |
| `testes/sintatico/semanticos/e04_logico_em_inteiro.tel` | aceito, com a árvore | código 0, árvore de 44 linhas | sim |
| `testes/sintatico/semanticos/e05_condicao_inteira.tel` | aceito, com a árvore | código 0, árvore de 43 linhas | sim |
| `testes/sintatico/semanticos/e06_largura_7.tel` | aceito, com a árvore | código 0, árvore de 48 linhas | sim |
| `testes/sintatico/semanticos/e07_256_em_canat_min.tel` | aceito, com a árvore | código 0, árvore de 44 linhas | sim |
| `testes/sintatico/semanticos/e08_lanca_fora_de_laco.tel` | aceito, com a árvore | código 0, árvore de 30 linhas | sim |
| `testes/sintatico/semanticos/e09_vola_minya_fora_de_laco.tel` | aceito, com a árvore | código 0, árvore de 30 linhas | sim |
| `testes/sintatico/semanticos/e10_vetor_com_menos_elementos.tel` | aceito, com a árvore | código 0, árvore de 72 linhas | sim |
| `testes/sintatico/semanticos/e11_argumento_faltando.tel` | aceito, com a árvore | código 0, árvore de 103 linhas | sim |
| `testes/sintatico/semanticos/e12_retorno_logico.tel` | aceito, com a árvore | código 0, árvore de 53 linhas | sim |
| `testes/sintatico/semanticos/e13_logico_em_saida_digital.tel` | aceito, com a árvore | código 0, árvore de 65 linhas | sim |
| `testes/sintatico/semanticos/e14_escrita_em_entrada.tel` | aceito, com a árvore | código 0, árvore de 54 linhas | sim |
| `testes/sintatico/semanticos/e15_real_em_inteiro.tel` | aceito, com a árvore | código 0, árvore de 44 linhas | sim |
| `testes/sintatico/semanticos/e16_resto_de_real.tel` | aceito, com a árvore | código 0, árvore de 49 linhas | sim |
| `testes/sintatico/semanticos/e17_nome_com_dois_sublinhados.tel` | aceito, com a árvore | código 0, árvore de 44 linhas | sim |
| `testes/sintatico/semanticos/e18_variavel_aba_car.tel` | aceito, com a árvore | código 0, árvore de 43 linhas | sim |
| `testes/sintatico/semanticos/e19_lista_vazia.tel` | aceito, com a árvore | código 0, árvore de 50 linhas | sim |
| `testes/sintatico/semanticos/e20_declaracao_antes_de_minya_lambe.tel` | aceito, com a árvore | código 0, árvore de 44 linhas | sim |
| `testes/sintatico/semanticos/e21_opcional_global.tel` | aceito, com a árvore | código 0, árvore de 31 linhas | sim |
| `testes/sintatico/semanticos/e22_lanca_em_funcao_sem_laco.tel` | aceito, com a árvore | código 0, árvore de 42 linhas | sim |
| `testes/sintatico/semanticos/e23_duracao_nao_inteira.tel` | aceito, com a árvore | código 0, árvore de 46 linhas | sim |
| `testes/sintatico/semanticos/e24_conversao_fora_de_faixa.tel` | aceito, com a árvore | código 0, árvore de 57 linhas | sim |
| `testes/sintatico/semanticos/e25_pwm_em_pino_sem_pwm.tel` | aceito, com a árvore | código 0, árvore de 47 linhas | sim |
| `testes/sintatico/semanticos/e26_conflito_de_pino.tel` | aceito, com a árvore | código 0, árvore de 47 linhas | sim |
| `testes/sintatico/semanticos/e27_saida_sem_valor_inicial.tel` | aceito, com a árvore | código 0, árvore de 36 linhas | sim |
| `testes/sintatico/semanticos/e28_pino_serial.tel` | aceito, com a árvore | código 0, árvore de 47 linhas | sim |
| `testes/sintatico/semanticos/e29_recursao_indireta.tel` | aceito, com a árvore | código 0, árvore de 85 linhas | sim |
| `testes/sintatico/semanticos/e30_sombreamento.tel` | aceito, com a árvore | código 0, árvore de 64 linhas | sim |
| `testes/sintatico/semanticos/e31_casos_duplicados.tel` | aceito, com a árvore | código 0, árvore de 98 linhas | sim |
| `testes/sintatico/semanticos/e32_deslocamento_invalido.tel` | aceito, com a árvore | código 0, árvore de 117 linhas | sim |
| `testes/sintatico/semanticos/e33_instante_lido_antes_de_iniciar.tel` | aceito, com a árvore | código 0, árvore de 68 linhas | sim |
| `testes/sintatico/semanticos/e34_procedimento_como_valor.tel` | aceito, com a árvore | código 0, árvore de 91 linhas | sim |

## Etapa 3: AST (`--ast`)

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/ast/01_precedencia.tel` | `01_precedencia.esperado` | 16 linhas, iguais | sim |
| `testes/ast/02_laco.tel` | `02_laco.esperado` | 25 linhas, iguais | sim |
| `testes/ast/03_funcao_chamada.tel` | `03_funcao_chamada.esperado` | 19 linhas, iguais | sim |

## Etapa 4: programas válidos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/semantico/validos/01_estrutura_minima.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/02_declaracoes_tipos.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/03_funcoes.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/04_condicao_selecao.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/05_repeticoes.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/06_vetores_expressoes.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/11_retorno_em_todos_os_caminhos.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e01_secao4_minimo.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e02_secao4_mensagem.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e03_secao4_2_paralelo.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e04_secao6_1_4_media.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e05_secao8_instante_global.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e06_secao18_2_3_somar_mostrar.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e07_secao19_1_led.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e08_secao19_2_pwm.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e09_secao25_programa_completo.tel` | aceito | código 0, sem erro | sim |
| `testes/semantico/validos/e10_trechos_das_secoes.tel` | aceito | código 0, sem erro | sim |

## Etapa 4: erros semânticos

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/semantico/invalidos/01_erros_semanticos.tel` | erro semântico na linha 9: Tipo inválido para variável global: aba_car | 9:1: erro semântico: Tipo inválido para variável global: aba_car | sim |
| `testes/semantico/invalidos/e01_nome_nao_declarado.tel` | erro semântico na linha 8: Não foi declarado: contador | 8:5: erro semântico: Não foi declarado: contador | sim |
| `testes/semantico/invalidos/e02_nome_duplicado.tel` | erro semântico na linha 9: Declaração duplicada: valor | 9:15: erro semântico: Declaração duplicada: valor | sim |
| `testes/semantico/invalidos/e03_reatribui_constante.tel` | erro semântico na linha 9: Não é gravável: limite | 9:5: erro semântico: Não é gravável: limite | sim |
| `testes/semantico/invalidos/e04_logico_em_inteiro.tel` | erro semântico na linha 8: Tipos incompatíveis: esperado canat_min recebido né_lambë | 8:23: erro semântico: Tipos incompatíveis: esperado canat_min recebido né_lambë | sim |
| `testes/semantico/invalidos/e05_condicao_inteira.tel` | erro semântico na linha 8: Condição deve ser né_lambë: canat | 8:13: erro semântico: Condição deve ser né_lambë: canat | sim |
| `testes/semantico/invalidos/e06_largura_7.tel` | erro semântico na linha 8: Largura inválida: 7 | 8:15: erro semântico: Largura inválida: 7 | sim |
| `testes/semantico/invalidos/e07_256_em_canat_min.tel` | erro semântico na linha 8: Valor fora da faixa de canat_min: 256 | 8:23: erro semântico: Valor fora da faixa de canat_min: 256 | sim |
| `testes/semantico/invalidos/e08_lanca_fora_de_laco.tel` | erro semântico na linha 8: lanca fora de laço | 8:5: erro semântico: lanca fora de laço | sim |
| `testes/semantico/invalidos/e09_vola_minya_fora_de_laco.tel` | erro semântico na linha 8: vola_minya fora de laço | 8:5: erro semântico: vola_minya fora de laço | sim |
| `testes/semantico/invalidos/e10_vetor_com_menos_elementos.tel` | erro semântico na linha 8: Lista vetorial espera 3 elemento(s), recebeu 2 | 8:30: erro semântico: Lista vetorial espera 3 elemento(s), recebeu 2 | sim |
| `testes/semantico/invalidos/e11_argumento_faltando.tel` | erro semântico na linha 11: Chamada de somar espera 2 argumento(s), recebeu 1 | 11:23: erro semântico: Chamada de somar espera 2 argumento(s), recebeu 1 | sim |
| `testes/semantico/invalidos/e12_retorno_logico.tel` | erro semântico na linha 5: Tipos incompatíveis: esperado canat_min recebido né_lambë | 5:10: erro semântico: Tipos incompatíveis: esperado canat_min recebido né_lambë | sim |
| `testes/semantico/invalidos/e13_logico_em_saida_digital.tel` | erro semântico na linha 10: Tipos incompatíveis: esperado duimë_dammë recebido né_lambë | 10:19: erro semântico: Tipos incompatíveis: esperado duimë_dammë recebido né_lambë | sim |
| `testes/semantico/invalidos/e14_escrita_em_entrada.tel` | erro semântico na linha 10: Recurso inadequado para car_duimë: botao é leper_mapa, exige leper_car | 10:29: erro semântico: Recurso inadequado para car_duimë: botao é leper_mapa, exige leper_car | sim |
| `testes/semantico/invalidos/e15_real_em_inteiro.tel` | erro semântico na linha 8: Tipos incompatíveis: esperado canat_min recebido duinë | 8:23: erro semântico: Tipos incompatíveis: esperado canat_min recebido duinë | sim |
| `testes/semantico/invalidos/e16_resto_de_real.tel` | erro semântico na linha 8: Operador % incompatível com duinë e duinë | 8:23: erro semântico: Operador % incompatível com duinë e duinë | sim |
| `testes/semantico/invalidos/e17_nome_com_dois_sublinhados.tel` | erro semântico na linha 8: Nome reservado: __interno | 8:11: erro semântico: Nome reservado: __interno | sim |
| `testes/semantico/invalidos/e18_variavel_aba_car.tel` | erro semântico na linha 8: Tipo inválido para variável: aba_car | 8:5: erro semântico: Tipo inválido para variável: aba_car | sim |
| `testes/semantico/invalidos/e19_lista_vazia.tel` | erro semântico na linha 8: Lista vetorial vazia | 8:24: erro semântico: Lista vetorial vazia | sim |
| `testes/semantico/invalidos/e20_declaracao_antes_de_minya_lambe.tel` | erro semântico na linha 6: minya_lambë deve ser o primeiro item de minya | 6:5: erro semântico: minya_lambë deve ser o primeiro item de minya | sim |
| `testes/semantico/invalidos/e21_opcional_global.tel` | erro semântico na linha 4: Tipo inválido para variável global: mapa_min | 4:1: erro semântico: Tipo inválido para variável global: mapa_min | sim |
| `testes/semantico/invalidos/e22_lanca_em_funcao_sem_laco.tel` | erro semântico na linha 5: lanca fora de laço | 5:5: erro semântico: lanca fora de laço | sim |
| `testes/semantico/invalidos/e23_duracao_nao_inteira.tel` | erro semântico na linha 8: Duração inválida: lúmë(1, 3) | 8:20: erro semântico: Duração inválida: lúmë(1, 3) | sim |
| `testes/semantico/invalidos/e24_conversao_fora_de_faixa.tel` | erro semântico na linha 8: Valor fora da faixa de canat_min: 256 | 8:19: erro semântico: Valor fora da faixa de canat_min: 256 | sim |
| `testes/semantico/invalidos/e25_pwm_em_pino_sem_pwm.tel` | erro semântico na linha 4: Pino sem PWM: 22 | 4:29: erro semântico: Pino sem PWM: 22 (duinë_car aceita 2 a 13 ou 44 a 46) | sim |
| `testes/semantico/invalidos/e26_conflito_de_pino.tel` | erro semântico na linha 5: Conflito de pino físico 54: b usa o mesmo pino de a | 5:20: erro semântico: Conflito de pino físico 54: b usa o mesmo pino de a | sim |
| `testes/semantico/invalidos/e27_saida_sem_valor_inicial.tel` | erro semântico na linha 4: Valor inicial obrigatório: led | 4:15: erro semântico: Valor inicial obrigatório: led (leper_car exige duimë ou dammë) | sim |
| `testes/semantico/invalidos/e28_pino_serial.tel` | erro semântico na linha 4: Pino reservado pela serial: 1 | 4:26: erro semântico: Pino reservado pela serial: 1 (os pinos 0 e 1 são da UART0) | sim |
| `testes/semantico/invalidos/e29_recursao_indireta.tel` | erro semântico na linha 8: Recursão proibida: a -> b -> a | 8:10: erro semântico: Recursão proibida: a -> b -> a | sim |
| `testes/semantico/invalidos/e30_sombreamento.tel` | erro semântico na linha 9: Sombreamento proibido: valor | 9:11: erro semântico: Sombreamento proibido: valor | sim |
| `testes/semantico/invalidos/e31_casos_duplicados.tel` | erro semântico na linha 11: Caso duplicado: 1 | 11:17: erro semântico: Caso duplicado: 1 | sim |
| `testes/semantico/invalidos/e32_deslocamento_invalido.tel` | erro semântico na linha 8: Valor fora da faixa de canat_min: 256 | 8:19: erro semântico: Valor fora da faixa de canat_min: 256 | sim |
| `testes/semantico/invalidos/e33_instante_lido_antes_de_iniciar.tel` | erro semântico na linha 6: Instante global lido antes de ser inicializado: inicio | 6:25: erro semântico: Instante global lido antes de ser inicializado: inicio | sim |
| `testes/semantico/invalidos/e34_procedimento_como_valor.tel` | erro semântico na linha 11: Procedimento mostrar não produz valor | 11:27: erro semântico: Procedimento mostrar não produz valor | sim |
| `testes/semantico/invalidos/e35_funcao_sem_retorno.tel` | erro semântico na linha 4: Nem todos os caminhos retornam: sinal | 4:11: erro semântico: Nem todos os caminhos retornam: sinal | sim |
| `testes/semantico/invalidos/e36_recursao_direta.tel` | erro semântico na linha 5: Recursão proibida: a -> a | 5:10: erro semântico: Recursão proibida: a -> a | sim |

## Etapa 5: representação (`--ri`)

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/ri/01_expressao.tel` | `01_expressao.esperado` | 13 linhas, iguais | sim |
| `testes/ri/02_decisao.tel` | `02_decisao.esperado` | 14 linhas, iguais | sim |
| `testes/ri/03_lacos.tel` | `03_lacos.esperado` | 41 linhas, iguais | sim |
| `testes/ri/04_chamada.tel` | `04_chamada.esperado` | 14 linhas, iguais | sim |
| `testes/ri/05_ordem_de_avaliacao.tel` | `05_ordem_de_avaliacao.esperado` | 18 linhas, iguais | sim |
| `testes/ri/06_lanca_e_vola_minya.tel` | `06_lanca_e_vola_minya.esperado` | 24 linhas, iguais | sim |
| `testes/ri/07_selecao.tel` | `07_selecao.esperado` | 13 linhas, iguais | sim |
| `testes/ri/08_byte_opcional.tel` | `08_byte_opcional.esperado` | 10 linhas, iguais | sim |

## Etapa 6: comportamento do código gerado, no simulador

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/geracao/01_calculos_e_serial.tel` | 4 eventos de `01_calculos_e_serial.esperado` | 4 eventos, iguais | sim |
| `testes/geracao/02_lacos_e_selecao.tel` | 20 eventos de `02_lacos_e_selecao.esperado` | 20 eventos, iguais | sim |
| `testes/geracao/03_botao_adc_e_pwm.tel` | 26 eventos de `03_botao_adc_e_pwm.esperado` | 26 eventos, iguais | sim |
| `testes/geracao/04_valores_de_referencia.tel` | 20 eventos de `04_valores_de_referencia.esperado` | 20 eventos, iguais | sim |
| `testes/geracao/05_ordem_de_avaliacao.tel` | 11 eventos de `05_ordem_de_avaliacao.esperado` | 11 eventos, iguais | sim |
| `testes/geracao/06_vetores_por_valor.tel` | 13 eventos de `06_vetores_por_valor.esperado` | 13 eventos, iguais | sim |
| `testes/geracao/07_lacos_e_saltos.tel` | 11 eventos de `07_lacos_e_saltos.esperado` | 11 eventos, iguais | sim |
| `testes/geracao/08_impressao.tel` | 18 eventos de `08_impressao.esperado` | 18 eventos, iguais | sim |
| `testes/geracao/09_nomes_em_conflito.tel` | 9 eventos de `09_nomes_em_conflito.esperado` | 9 eventos, iguais | sim |
| `testes/geracao/10_selecao_opcional_e_tempo.tel` | 20 eventos de `10_selecao_opcional_e_tempo.esperado` | 20 eventos, iguais | sim |

## Etapa 6: falhas de execução, no simulador

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/geracao/falhas/b_shift.tel` | ERR B-SHIFT 7 19; último evento `parado` | ERR B-SHIFT 7 19; último evento `parado` | sim |
| `testes/geracao/falhas/dentro_de_funcao.tel` | ERR I-ZERO 3 43; último evento `parado` | ERR I-ZERO 3 43; último evento `parado` | sim |
| `testes/geracao/falhas/f_range.tel` | ERR F-RANGE 7 11; último evento `parado` | ERR F-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/f_zero.tel` | ERR F-ZERO 7 19; último evento `parado` | ERR F-ZERO 7 19; último evento `parado` | sim |
| `testes/geracao/falhas/i_range.tel` | ERR I-RANGE 7 11; último evento `parado` | ERR I-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_conversao.tel` | ERR I-RANGE 7 19; último evento `parado` | ERR I-RANGE 7 19; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_de_duine.tel` | ERR I-RANGE 7 19; último evento `parado` | ERR I-RANGE 7 19; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_deslocamento.tel` | ERR I-RANGE 7 9; último evento `parado` | ERR I-RANGE 7 9; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_menor_por_menos_um.tel` | ERR I-RANGE 7 11; último evento `parado` | ERR I-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_produto_16_bits.tel` | ERR I-RANGE 7 11; último evento `parado` | ERR I-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/i_range_subtracao_sem_sinal.tel` | ERR I-RANGE 7 11; último evento `parado` | ERR I-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/i_zero.tel` | ERR I-ZERO 7 18; último evento `parado` | ERR I-ZERO 7 18; último evento `parado` | sim |
| `testes/geracao/falhas/r_count.tel` | ERR R-COUNT 7 16; último evento `parado` | ERR R-COUNT 7 16; último evento `parado` | sim |
| `testes/geracao/falhas/sem_serial.tel` | sem linha ERR; último evento `parado` | sem linha ERR; último evento `parado` | sim |
| `testes/geracao/falhas/t_range.tel` | ERR T-RANGE 7 11; último evento `parado` | ERR T-RANGE 7 11; último evento `parado` | sim |
| `testes/geracao/falhas/v_index.tel` | ERR V-INDEX 7 5; último evento `parado` | ERR V-INDEX 7 5; último evento `parado` | sim |
| `testes/geracao/falhas/v_index_negativo.tel` | ERR V-INDEX 7 19; último evento `parado` | ERR V-INDEX 7 19; último evento `parado` | sim |

## Etapa 7: compilação para `arduino:avr:mega`

| Entrada | Esperado | Observado | Passou |
|---|---|---|---|
| `testes/geracao/01_calculos_e_serial.tel` | compila para o Mega | código 0, 2292 bytes de flash, 185 de RAM global | sim |
| `testes/geracao/02_lacos_e_selecao.tel` | compila para o Mega | código 0, 3164 bytes de flash, 205 de RAM global | sim |
| `testes/geracao/03_botao_adc_e_pwm.tel` | compila para o Mega | código 0, 3868 bytes de flash, 201 de RAM global | sim |
