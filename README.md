# Simulador IRPF

Aplicativo de desktop que simula o desconto de **INSS** e o **Imposto de Renda Retido na Fonte (IRRF)** sobre o salário mensal e sobre o **13º salário** de um trabalhador CLT, seguindo as regras e as tabelas de 2026.

> _Projeto desenvolvido com foco no ensino acadêmico (atividade A3). Os resultados são uma simulação e não substituem o simulador oficial da Receita Federal nem orientação contábil._

## O que ele faz

Você informa nome, CPF, salário bruto e número de dependentes, e o programa mostra:

- **Salário mensal:** INSS, base de cálculo do IR, alíquota da faixa, IR e salário líquido.
- **13º salário:** valor bruto proporcional à data de admissão, INSS e IR próprios, e o valor da 1ª e da 2ª parcela.
- **Tabelas:** as faixas de INSS e de IRRF usadas, com os textos das regras.

Os campos são validados (nome obrigatório, CPF com 11 dígitos, salário no formato `4.500,00`, no máximo 99 dependentes, data de admissão no formato `dd/mm/aaaa` e não futura).

## Regras de cálculo

**INSS (empregado CLT)** — alíquotas progressivas: cada alíquota incide só sobre a parte do salário dentro da sua faixa.

| Faixa do salário (R$) | Alíquota |
|---|---|
| até 1.621,00 | 7,5% |
| de 1.621,01 a 2.902,84 | 9% |
| de 2.902,85 a 4.354,27 | 12% |
| de 4.354,28 a 8.475,55 | 14% |

**IRRF mensal**

1. **Base de cálculo** = salário − dedução usada. A dedução usada é a **maior** entre as deduções legais (INSS + R$ 189,59 por dependente) e o **desconto simplificado** de R$ 607,20.
2. O imposto é somado **faixa por faixa** (alíquotas de 0% a 27,5%), sem usar a "parcela a deduzir", que vem arredondada na tabela e tiraria 1 centavo do resultado.
3. Aplica-se o **redutor da Lei 15.270/2025**: isenção efetiva até R$ 5.000,00 e redução gradual até R$ 7.350,00.

**13º salário** — tributado exclusivamente na fonte, separado do salário do mês:

- Valor bruto = salário × meses trabalhados ÷ 12. O mês da admissão só conta se o funcionário trabalhou 15 dias ou mais nele.
- INSS e IR calculados sobre o valor do 13º, **sem** o desconto simplificado (só INSS + dependentes).
- **1ª parcela** (até 30/11): metade do bruto, sem descontos. **2ª parcela** (até 20/12): a outra metade, menos todo o INSS e todo o IR.

**Arredondamento:** os valores são **truncados** em 2 casas (não arredondados), como faz o simulador da Receita. Ex.: R$ 1.536,7899 vira R$ 1.536,78.

## O que você precisa

- **JDK 23 ou mais novo** (recomendado: [JDK 25](https://adoptium.net/)).
  Confira com `java -version`. Se o Java for antigo, o build para e avisa.
- Mais nada: o **Maven** e o **JavaFX** são baixados sozinhos na primeira execução
  (o JavaFX certo para Windows, Linux ou Mac).

## Como rodar

Clone o repositório e, na pasta dele, execute:

**Windows (PowerShell ou CMD)**

```powershell
.\mvnw javafx:run
```

**Linux / Mac**

```bash
./mvnw javafx:run
```

A primeira execução demora um pouco porque baixa as dependências.

### Modo terminal

Para usar sem interface gráfica, gere o JAR e rode com `--console`:

```powershell
.\mvnw -f Interface/pom.xml package -DskipTests
java -jar Interface\target\simulador-irpf.jar --console
```

## Abrir no IntelliJ IDEA

1. `File > Open` e escolha a **pasta do repositório** (onde fica o `pom.xml` da raiz).
2. Se perguntar, clique em **Load Maven Project**.
3. Em `File > Project Structure > Project`, escolha um **SDK 23 ou mais novo**.
4. Rode pela configuração **Launcher** (já vem pronta) ou pelo painel Maven:
   `Interface > Plugins > javafx > javafx:run`.

## Gerar o executável (.exe, só Windows)

Execute `Interface\gerar-exe.bat`. O aplicativo fica em
`Interface\dist\Simulador IRPF\Simulador IRPF.exe`, com o Java embutido (não precisa ter Java instalado para abrir).

## Como o projeto é organizado

A tela é uma página **HTML/CSS/JS** exibida dentro de uma janela JavaFX (`WebView`). O JavaScript chama o Java por uma ponte (`IrpfBridge`), e o Java devolve o resultado em JSON. Nenhuma regra de cálculo fica na página: tudo é calculado em Java.

```
pom.xml                 POM da raiz (junta os módulos)
mvnw, mvnw.cmd          Maven Wrapper (baixa a versão certa do Maven)
Interface/
  gerar-exe.bat         Gera o .exe com o jpackage
  src/main/java/br/com/simulador/irpf/
    Launcher.java               Ponto de entrada: HTML por padrão, --console para o terminal
    SimuladorWebApplication.java  Janela JavaFX com o WebView
    IrpfBridge.java             Ponte JS -> Java: valida a entrada e formata a saída em JSON
    ConsoleApp.java             Versão em linha de comando
    Pessoa.java                 Dados e validação (nome, CPF, salário, dependentes)
    calculos/
      CalculadoraInss.java      INSS progressivo
      CalculadoraIrpf.java      IRRF, deduções e redutor
      DecimoTerceiro.java       13º salário e parcelas
      Simulacao.java            Resultado completo de um cálculo
      Arredondamento.java       Truncamento em 2 casas
  src/main/resources/.../web/index.html   Interface em HTML
```

## Tecnologias

Java 23+, JavaFX 25 (controls e WebView), Maven (com Maven Wrapper) e `jpackage` para o executável.

## Licença

Distribuído sob a licença [MIT](LICENSE).
