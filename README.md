# Calculadora IRPF
___

##### _Projeto em andamento... Desenvolvido com foco no ensino acadêmico._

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

## Abrir no IntelliJ IDEA

1. `File > Open` e escolha a **pasta do repositório** (onde fica o `pom.xml` da raiz).
2. Se perguntar, clique em **Load Maven Project**.
3. Em `File > Project Structure > Project`, escolha um **SDK 23 ou mais novo**.
4. Rode pela configuração **Launcher** (já vem pronta) ou pelo painel Maven:
   `Interface > Plugins > javafx > javafx:run`.

## Gerar o executável (.exe, só Windows)

Execute `Interface\gerar-exe.bat`. O aplicativo fica em
`Interface\dist\Simulador IRPF\Simulador IRPF.exe`, com o Java embutido.

## Estrutura

```
pom.xml            POM da raiz (junta os módulos)
mvnw, mvnw.cmd     Maven Wrapper (baixa a versão certa do Maven)
Interface/         Código do simulador (JavaFX)
```
