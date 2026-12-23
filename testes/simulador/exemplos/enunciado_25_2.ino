// Paralelo Arduino C++ da seção 25.2 do enunciado, copiado como está. Deve produzir os mesmos
// eventos do par testes/geracao/02_lacos_e_selecao, gerado pelo compilador.
const uint8_t led = 13; // Identifica o pino usado pela saída digital.
const uint8_t limite = 3; // Mantém a constante do programa Telerin.

uint8_t somar(uint8_t primeiro, uint8_t segundo) { // Recebe dois valores.
    return primeiro + segundo; // Retorna 2 para a chamada somar(1, 1).
} // Encerra a função somar.

void mostrar(uint8_t valor) { // Procedimento sem valor de retorno.
    Serial.print(valor); // Imprime o número em formato decimal.
    Serial.write(10); // Envia LF, como pet_lanca.
} // Encerra o procedimento mostrar.

void setup() { // Executa uma vez, ao iniciar a placa.
    digitalWrite(led, LOW); // Define o nível inicial baixo da saída.
    pinMode(led, OUTPUT); // Configura o pino como saída digital.
    Serial.begin(9600); // Corresponde a minya_lambë 9600 no bloco minya.
} // Encerra a inicialização.

void loop() { // Corresponde ao bloco vola, repetido continuamente.
    uint8_t valores[3] = {1, 2, 3}; // Cria o vetor de três elementos.

    for (uint8_t indice = 0; // Inicializa o índice em zero.
            indice < limite; // Continua enquanto o índice for menor que 3.
            indice = indice + 1) { // Incrementa após cada iteração.
        if (indice == 1) { // Identifica o segundo elemento.
            continue; // Pula o restante e segue para o incremento.
        } // Encerra a condição.
        mostrar(valores[indice]); // Imprime 1 e depois 3.
    } // Encerra o percurso do vetor.

    uint8_t valor = somar(1, 1); // Guarda o resultado 2.

    switch (valor) { // Seleciona um caso conforme o valor.
        case 2: { // Corresponde ao caso car_min 2.
            digitalWrite(led, HIGH); // Coloca a saída em nível alto.
            break; // Impede a passagem ao próximo caso em C++.
        } // Encerra o bloco do caso 2.
        default: { // Corresponde ao caso padrão heco.
            digitalWrite(led, LOW); // Coloca a saída em nível baixo.
            break; // Encerra a seleção.
        } // Encerra o bloco do caso padrão.
    } // Encerra o switch.

    do { // Executa o corpo antes do primeiro teste.
        valor = valor - 1; // Reduz valor até chegar a zero.
    } while (valor > 0); // Repete enquanto valor for positivo.

    while (true) { // Corresponde a vola_né né.
        mostrar(valor); // Imprime 0 seguido de LF.
        break; // Corresponde a lanca e sai deste laço.
    } // Encerra o laço.

    for (uint8_t repeticao = 0; // Contador auxiliar para vola_canat 2.
            repeticao < 2; // Limita a execução a duas repetições.
            repeticao = repeticao + 1) { // Avança o contador auxiliar.
        Serial.print("Ola"); // Imprime o texto sem quebra automática.
        Serial.write(10); // Acrescenta LF, como pet_lanca.
    } // Encerra a repetição contada.

    delay(1000); // Aguarda 1000 ms, equivalentes a lúmë(1, 1).
} // Encerra o ciclo; loop será chamado novamente.
