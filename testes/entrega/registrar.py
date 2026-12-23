#!/usr/bin/env python3
"""Roda os testes de todas as etapas e grava, para cada um, a entrada, o esperado e o observado.

Uso, depois de mvn clean package:
    python3 testes/entrega/registrar.py                         # Etapas 1 a 6
    python3 testes/entrega/registrar.py --arduino arduino-cli   # inclui a compilação para o Mega

Grava docs/entrega/resultados.md e, com --arduino, docs/entrega/compilacao/. Precisa de g++.
Termina com código 1 se algum teste falhar.
"""
import argparse
import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
JAR = "target/telerin.jar"
SAIDA = Path("docs/entrega")
PARES = ["01_calculos_e_serial", "02_lacos_e_selecao", "03_botao_adc_e_pwm"]
PLACA = "arduino:avr:mega"


def executar(*comando):
    r = subprocess.run([str(c) for c in comando], capture_output=True, timeout=300)
    return r.returncode, r.stdout.decode("utf-8", "replace"), r.stderr.decode("utf-8", "replace")


def telerin(*argumentos):
    return executar("java", "-XX:TieredStopAtLevel=1", "-jar", JAR, *argumentos)


def programas(pasta):
    return sorted(Path(pasta).glob("*.tel"))


def cabecalho(arquivo, chave):
    achado = re.search(rf"^// {chave}: (.*)$", arquivo.read_text("utf-8"), re.M)
    return achado.group(1).strip() if achado else ""


def primeiro_erro(erro, arquivo):
    """A primeira mensagem, sem o caminho do arquivo, que já está na coluna da entrada."""
    linhas = erro.strip().splitlines()
    return linhas[0].replace(f"{arquivo}:", "").strip() if linhas else "nenhuma mensagem"


def tabela_do_readme():
    """As linhas de testes/lexico/README.md: arquivo -> (esperado, observado registrado à mão)."""
    casos = {}
    secao = ""
    for linha in Path("testes/lexico/README.md").read_text("utf-8").splitlines():
        if linha.startswith("## "):
            secao = "validos" if linha.startswith("## Válidos") else "invalidos"
        colunas = [c.strip() for c in linha.strip("|").split(" | ")]
        if linha.startswith("| `") and len(colunas) == 4:
            casos[f"{secao}/{colunas[0].strip('`')}"] = (colunas[2], colunas[3].strip("`"))
    return casos


# Cada função de teste devolve (passou, esperado, observado).

def lexico_valido(arquivo, esperado):
    codigo, saida, erro = telerin("--tokens", arquivo)
    return codigo == 0 and not erro, esperado, f"código {codigo}, {len(saida.splitlines())} linhas de tokens, " + (
        "com erro" if erro else "sem erro")


def lexico_invalido(arquivo, esperado, mensagem):
    codigo, _, erro = telerin("--tokens", arquivo)
    return codigo == 1 and mensagem in erro, esperado, primeiro_erro(erro, arquivo)


def sintatico_valido(arquivo):
    codigo, saida, _ = telerin("--sintatico", arquivo)
    return codigo == 0 and bool(saida), "aceito, com a árvore", f"código {codigo}, árvore de {len(saida.splitlines())} linhas"


def sintatico_invalido(arquivo):
    esperado = cabecalho(arquivo, "Esperado")
    codigo, saida, erro = telerin("--sintatico", arquivo)
    linha = re.search(r"na linha (\d+)", esperado)
    certo = codigo == 1 and not saida and "erro sintático" in erro
    if linha:
        certo = certo and f"{arquivo}:{linha.group(1)}:" in erro
    return certo, esperado, primeiro_erro(erro, arquivo)


def igual_ao_arquivo(modo, arquivo):
    esperado = arquivo.with_suffix(".esperado")
    codigo, saida, _ = telerin(modo, arquivo)
    igual = codigo == 0 and saida.replace("\r\n", "\n") == esperado.read_text("utf-8")
    return igual, f"`{esperado.name}`", f"{len(saida.splitlines())} linhas, " + ("iguais" if igual else "DIFERENTES")


def semantico_valido(arquivo):
    codigo, _, erro = telerin(arquivo)
    return codigo == 0, "aceito", f"código {codigo}, " + ("com erro" if erro else "sem erro")


def semantico_invalido(arquivo):
    esperado = cabecalho(arquivo, "Esperado")
    linha, trecho = re.match(r"erro semântico na linha (\d+): (.*)", esperado).groups()
    codigo, saida, erro = telerin(arquivo)
    achados = [m for m in erro.splitlines()
               if re.match(rf"{re.escape(str(arquivo))}:{linha}:\d+: erro semântico: ", m) and trecho in m]
    return codigo == 1 and not saida and bool(achados), esperado, primeiro_erro("\n".join(achados) or erro, arquivo)


def comportamento(arquivo, pasta):
    codigo, ino, erro = telerin("--saida", pasta, arquivo)
    if codigo != 0:
        return False, "gera o .ino", primeiro_erro(erro, arquivo)
    entrada = arquivo.with_suffix(".entrada")
    codigo, obtido, erro = executar("sh", "testes/simulador/executar.sh", ino.strip(),
                                    *([entrada] if entrada.exists() else []))
    esperado = arquivo.with_suffix(".esperado").read_text("utf-8")
    igual = codigo == 0 and obtido == esperado
    if arquivo.parent.name == "falhas":
        return igual, fim_de_falha(esperado), fim_de_falha(obtido)
    return igual, f"{len(esperado.splitlines())} eventos de `{arquivo.stem}.esperado`", (
        f"{len(obtido.splitlines())} eventos, " + ("iguais" if igual else "DIFERENTES"))


def fim_de_falha(eventos):
    linhas = eventos.splitlines()
    erros = re.findall(r"ERR [^\\\"]*", eventos)
    return f"{', '.join(erros) or 'sem linha ERR'}; último evento `{linhas[-1] if linhas else 'nenhum'}`"


def nao_gera(arquivo, pasta):
    """Com um .ino antigo já na pasta, uma entrada inválida não pode deixar nenhum."""
    antigo = pasta / arquivo.stem / f"{arquivo.stem}.ino"
    antigo.parent.mkdir(parents=True)
    antigo.write_text("// antigo\n", "utf-8")
    codigo, saida, _ = telerin("--saida", pasta, arquivo)
    return codigo == 1 and not saida and not list(pasta.rglob("*.ino"))


def compilar(cli, nome, pasta):
    codigo, ino, erro = telerin("--saida", pasta, f"testes/geracao/{nome}.tel")
    if codigo != 0:
        return False, "compila", erro.strip()
    codigo, saida, erro = executar(cli, "compile", "-b", PLACA, Path(ino.strip()).parent)
    # Só as duas linhas de memória: o resto pode trazer caminhos da máquina.
    memoria = [m for m in saida.splitlines() if re.search(r"\d+ bytes", m)]
    registro = SAIDA / "compilacao" / f"{nome}.txt"
    registro.parent.mkdir(parents=True, exist_ok=True)
    registro.write_text("\n".join([
        f"$ java -jar {JAR} --saida saida testes/geracao/{nome}.tel",
        f"$ arduino-cli compile -b {PLACA} saida/{nome}",
        *memoria, f"código de saída: {codigo}", ""]), "utf-8")
    flash, ram = ([re.search(r"(\d+) bytes", m).group(1) for m in memoria] + ["?", "?"])[:2]
    return codigo == 0 and len(memoria) == 2, "compila para o Mega", f"código {codigo}, {flash} bytes de flash, {ram} de RAM global"


def versoes(cli):
    java = executar("java", "-version")[2].splitlines()[0]
    gpp = executar("g++", "-dumpfullversion")[1].strip()
    linhas = [f"- Java: `{java}`", f"- g++: {gpp}", "- ANTLR (gerador e runtime): "
              + re.search(r"<antlr4?\.version>(.*?)<", Path("pom.xml").read_text("utf-8")).group(1)]
    if cli:
        texto = executar(cli, "version")[1]
        linhas.append("- arduino-cli: " + re.search(r"Version: (\S+)", texto).group(1))
        core = re.search(r"^arduino:avr\s+(\S+)", executar(cli, "core", "list")[1], re.M)
        linhas.append("- Core `arduino:avr`: " + core.group(1))
    return linhas


def celula(texto):
    return texto.replace("|", "\\|").replace("\n", " ")


def main():
    opcoes = argparse.ArgumentParser(description="Registra os testes das Etapas 1 a 7.")
    opcoes.add_argument("--arduino", metavar="CLI", help="caminho do arduino-cli, com o core arduino:avr instalado")
    cli = opcoes.parse_args().arduino
    os.chdir(RAIZ)
    if not Path(JAR).exists():
        sys.exit(f"{JAR} não encontrado; rode mvn clean package")

    lexico = tabela_do_readme()
    with tempfile.TemporaryDirectory() as temporaria, ThreadPoolExecutor(min(8, os.cpu_count() or 2)) as fila:
        pasta = Path(temporaria)
        secoes = []

        def secao(titulo, casos):
            secoes.append((titulo, [(arquivo, fila.submit(funcao, *argumentos)) for arquivo, funcao, *argumentos in casos]))

        secao("Etapa 1: programas válidos", [
            (a, lexico_valido, a, lexico[f"validos/{a.name}"][0]) for a in programas("testes/lexico/validos")])
        secao("Etapa 1: erros léxicos", [
            (a, lexico_invalido, a, *lexico[f"invalidos/{a.name}"]) for a in programas("testes/lexico/invalidos")])
        secao("Etapa 2: programas válidos", [
            (a, sintatico_valido, a) for a in programas("testes/sintatico/validos")])
        secao("Etapa 2: erros sintáticos", [
            (a, sintatico_invalido, a) for a in programas("testes/sintatico/invalidos")])
        secao("Etapa 2: erros só semânticos, que o parser aceita", [
            (a, sintatico_valido, a) for a in programas("testes/sintatico/semanticos")])
        secao("Etapa 3: AST (`--ast`)", [(a, igual_ao_arquivo, "--ast", a) for a in programas("testes/ast")])
        secao("Etapa 4: programas válidos", [
            (a, semantico_valido, a) for a in programas("testes/semantico/validos")])
        secao("Etapa 4: erros semânticos", [
            (a, semantico_invalido, a) for a in programas("testes/semantico/invalidos")])
        secao("Etapa 5: representação (`--ri`)", [
            (a, igual_ao_arquivo, "--ri", a) for a in programas("testes/ri")])
        secao("Etapa 6: comportamento do código gerado, no simulador", [
            (a, comportamento, a, pasta / f"g{i}") for i, a in enumerate(programas("testes/geracao"))])
        secao("Etapa 6: falhas de execução, no simulador", [
            (a, comportamento, a, pasta / f"f{i}") for i, a in enumerate(programas("testes/geracao/falhas"))])
        if cli:
            secao(f"Etapa 7: compilação para `{PLACA}`", [
                (Path(f"testes/geracao/{nome}.tel"), compilar, cli, nome, pasta / nome) for nome in PARES])
        invalidos = [a for etapa in ("lexico", "sintatico", "semantico") for a in programas(f"testes/{etapa}/invalidos")]
        sem_ino = [(a, fila.submit(nao_gera, a, pasta / f"n{i}")) for i, a in enumerate(invalidos)]

        resumo, corpo, falhas = [], [], []
        for titulo, casos in secoes:
            passaram = 0
            corpo += ["", f"## {titulo}", "", "| Entrada | Esperado | Observado | Passou |", "|---|---|---|---|"]
            for arquivo, futuro in casos:
                passou, esperado, observado = futuro.result()
                passaram += passou
                if not passou:
                    falhas.append(arquivo)
                corpo.append(f"| `{arquivo.as_posix()}` | {celula(esperado)} | {celula(observado)} | {'sim' if passou else '**NÃO**'} |")
            resumo.append(f"| {titulo} | {passaram} de {len(casos)} |")
        restaram = [a for a, futuro in sem_ino if not futuro.result()]
        falhas += restaram
        resumo.append(f"| Entradas inválidas com `--saida`: código 1 e nenhum `.ino`, nem o antigo | {len(sem_ino) - len(restaram)} de {len(sem_ino)} |")

    SAIDA.mkdir(parents=True, exist_ok=True)
    (SAIDA / "resultados.md").write_text("\n".join([
        "# Resultados dos testes", "",
        "Gerado por `testes/entrega/registrar.py`; não edite à mão. O observado é o que o compilador respondeu nesta execução.", "",
        *versoes(cli), "", "| Grupo | Passaram |", "|---|---|", *resumo, *corpo, ""]), "utf-8")
    print("\n".join(resumo))
    for arquivo in falhas:
        print(f"FALHOU: {arquivo}")
    sys.exit(1 if falhas else 0)


if __name__ == "__main__":
    main()
