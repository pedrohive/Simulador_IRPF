package br.com.simulador.irpf;

import br.com.simulador.irpf.calculos.Arredondamento;
import br.com.simulador.irpf.calculos.CalculadoraInss;
import br.com.simulador.irpf.calculos.CalculadoraIrpf;
import br.com.simulador.irpf.calculos.DecimoTerceiro;
import br.com.simulador.irpf.calculos.Simulacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ponte entre a interface HTML (web/index.html) e as classes de cálculo em Java.
 *
 * A página chama, pelo objeto window.irpf:
 * <ul>
 *   <li>{@code calcular(nome, cpf, salario, dependentes, tipo, admissao, descontarInss)} -> JSON</li>
 *   <li>{@code tabelas()} -> JSON com as faixas de INSS/IRRF e os textos das regras</li>
 * </ul>
 * Nenhuma regra é calculada aqui: os valores vêm de Simulacao, DecimoTerceiro, CalculadoraInss e
 * CalculadoraIrpf. Esta classe só valida a entrada (como o SimuladorController) e formata a saída.
 *
 * A classe e os métodos precisam ser públicos: o WebView os encontra por reflexão.
 */
public class IrpfBridge {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    /** Erro de validação ligado a um campo da tela. */
    private static final class ErroCampo extends RuntimeException {
        final String campo;

        ErroCampo(String campo, String mensagem) {
            super(mensagem);
            this.campo = campo;
        }
    }

    // =====================================================================
    // Métodos chamados pelo JavaScript
    // =====================================================================

    public String calcular(String nome, String cpf, String salario, String dependentes,
                           String tipo, String admissao, String descontarInss) {
        try {
            boolean decimo = "decimo".equals(tipo);
            Pessoa p = new Pessoa();
            validar("nome", () -> p.setNome(nome));
            validar("cpf", () -> p.setCpf(cpf));
            validar("salario", () -> p.setSalario(lerSalario(salario)));
            validar("dependentes", () -> p.setDependentes(lerDependentes(dependentes)));

            DecimoTerceiro d = null;
            Simulacao s;
            if (decimo) {
                int[] meses = {0};
                validar("admissao", () ->
                        meses[0] = DecimoTerceiro.mesesTrabalhados(lerAdmissao(admissao), LocalDate.now()));
                d = DecimoTerceiro.calcular(p.getSalario(), meses[0], p.getDependentes());
                s = d.calculo();
            } else {
                s = Simulacao.calcular(p.getSalario(), p.getDependentes(), !"false".equals(descontarInss));
            }
            return resultado(p, s, d);
        } catch (ErroCampo e) {
            return new Json().abre().logico("ok", false).texto("campo", e.campo)
                    .texto("mensagem", e.getMessage()).fecha().toString();
        } catch (RuntimeException e) {
            return new Json().abre().logico("ok", false).texto("campo", "")
                    .texto("mensagem", "Não foi possível calcular: " + e.getMessage()).fecha().toString();
        }
    }

    public String tabelas() {
        Json j = new Json().abre();

        j.chave("inss").abreLista();
        double[] limInss = CalculadoraInss.limites();
        double[] aliqInss = CalculadoraInss.aliquotas();
        double anterior = 0;
        for (int i = 0; i < limInss.length; i++) {
            String faixa = i == 0 ? "Até " + moeda(limInss[i])
                    : "De " + moeda(anterior + 0.01) + " até " + moeda(limInss[i]);
            j.abre().texto("faixa", faixa).texto("aliquota", percentual(aliqInss[i])).fecha();
            anterior = limInss[i];
        }
        j.fechaLista();

        j.chave("irrf").abreLista();
        double[] limIr = CalculadoraIrpf.limites();
        double[] aliqIr = CalculadoraIrpf.aliquotas();
        double[] dedIr = CalculadoraIrpf.deducoes();
        anterior = 0;
        for (int i = 0; i < limIr.length; i++) {
            String faixa;
            if (i == 0) faixa = "Até " + moeda(limIr[i]);
            else if (i == limIr.length - 1) faixa = "Acima de " + moeda(anterior);
            else faixa = "De " + moeda(anterior + 0.01) + " até " + moeda(limIr[i]);
            j.abre().texto("faixa", faixa)
                    .texto("aliquota", aliqIr[i] == 0 ? "Isento" : percentual(aliqIr[i]))
                    .texto("deduzir", dedIr[i] == 0 ? "–" : moeda(dedIr[i]))
                    .fecha();
            anterior = limIr[i];
        }
        j.fechaLista();

        // Mesmos textos da interface JavaFX (SimuladorController.preencherTextos)
        String deducao = moeda(CalculadoraIrpf.DEDUCAO_DEPENDENTE);
        String isento = moeda(CalculadoraIrpf.ISENTO_ATE);
        String redutor = moeda(CalculadoraIrpf.REDUTOR_ATE);
        String simplificado = moeda(CalculadoraIrpf.DESCONTO_SIMPLIFICADO);

        j.chave("textos").abre()
                .texto("dica", "Cada dependente reduz " + deducao + " da base de cálculo do Imposto de Renda.");
        j.chave("regras").lista(List.of(
                "Dedução por dependente: " + deducao + " por mês.",
                "Desconto simplificado: " + simplificado
                        + " por mês, usado no lugar de INSS + dependentes quando for maior.",
                "Quem ganha até " + isento + " por mês fica isento de IR (Lei 15.270/2025).",
                "Entre " + isento + " e " + redutor + " o imposto recebe uma redução gradual.",
                "Acima de " + redutor + " vale a tabela progressiva normal.",
                "13º salário: proporcional à data de admissão (mês com 15 dias ou mais trabalhados conta). "
                        + "Calculado separado do mês, com a mesma tabela e o mesmo redutor, mas sem "
                        + "desconto simplificado (só INSS + dependentes). A 1ª parcela sai sem descontos e a 2ª leva "
                        + "todo o INSS e o IR."));
        j.chave("passos").lista(List.of(
                "O INSS é progressivo: cada alíquota (7,5% a 14%) incide só sobre a parte do salário "
                        + "dentro da sua faixa. Acima do teto, o desconto para de aumentar.",
                "Do salário bruto tiramos o INSS e " + deducao + " por dependente, ou o desconto "
                        + "simplificado de " + simplificado + " se ele for maior (como faz a Receita). "
                        + "O que sobra é a base de cálculo do Imposto de Renda.",
                "A base entra na tabela do IRRF faixa por faixa: cada alíquota incide só sobre a parte "
                        + "da base dentro da sua faixa. "
                        + "Até " + isento + " de salário o IR é zero, e até " + redutor + " há um redutor.",
                "Salário líquido = bruto − INSS − IR. A alíquota efetiva mostra quanto do bruto "
                        + "foi realmente para o Imposto de Renda."));
        j.fecha();

        return j.fecha().toString();
    }

    // =====================================================================
    // Resultado
    // =====================================================================

    private static String resultado(Pessoa p, Simulacao s, DecimoTerceiro d) {
        boolean decimo = d != null;
        double total = s.salario() > 0 ? s.salario() : 1;
        // soma em decimal exato, como o líquido em Simulacao
        double descontos = BigDecimal.valueOf(s.inss()).add(BigDecimal.valueOf(s.ir())).doubleValue();

        String textoDeducao;
        if (decimo) textoDeducao = "Só INSS + dependentes";
        else if (s.descontoSimplificado()) textoDeducao = "Desconto simplificado";
        else textoDeducao = s.inssDescontado() ? "INSS + dependentes" : "Dependentes";

        double[] limInss = CalculadoraInss.limites();
        String teto = "";
        if (!s.inssDescontado()) teto = " (sem desconto de INSS)";
        else if (s.salario() > limInss[limInss.length - 1]) teto = " (acima do teto: o INSS para de crescer)";

        double salarioMensal = decimo ? d.salarioMensal() : s.salario();

        return new Json().abre()
                .logico("ok", true)
                .texto("tipo", decimo ? "decimo" : "mensal")
                .texto("nome", p.getNome())
                .texto("cpf", mascaraCpf(p.getCpf()))
                .texto("salarioDigitado", moeda(salarioMensal))
                .texto("salarioMensal", moeda(salarioMensal))
                .inteiro("meses", decimo ? d.mesesTrabalhados() : 0)
                .inteiro("dependentes", s.dependentes())
                .logico("inssDescontado", s.inssDescontado())
                .logico("irIsento", s.ir() == 0)
                .texto("bruto", moeda(s.salario()))
                .texto("inss", moeda(s.inss()))
                .texto("ir", moeda(s.ir()))
                .texto("liquido", moeda(s.liquido()))
                .texto("descontos", moeda(descontos))
                .texto("percLiquido", percentual(s.liquido() / total))
                .texto("percDescontos", percentual(descontos / total))
                .texto("deducaoDependentes", moeda(s.deducaoDependentes()))
                .texto("textoDeducao", textoDeducao)
                .texto("deducaoUsada", moeda(s.deducaoUtilizada()))
                .texto("base", moeda(s.base()))
                .texto("aliquotaFaixa", percentual(s.aliquotaFaixa()))
                .texto("aliquotaEfetiva", percentual(s.aliquotaEfetiva()))
                .texto("parcela1", decimo ? moeda(d.primeiraParcela()) : "")
                .texto("parcela2", decimo ? moeda(d.segundaParcela()) : "")
                .numero("fracLiquido", s.liquido() / total)
                .numero("fracInss", s.inss() / total)
                .numero("fracIr", s.ir() / total)
                .inteiro("faixaInss", indiceFaixa(limInss, s.salario()))
                .inteiro("faixaIr", indiceFaixa(CalculadoraIrpf.limites(), s.base()))
                .texto("avisoTabela", "Sua simulação: salário de " + moeda(s.salario()) + " e base do IR de "
                        + moeda(s.base()) + teto + ". As faixas aparecem destacadas.")
                .fecha().toString();
    }

    private static int indiceFaixa(double[] limites, double valor) {
        for (int i = 0; i < limites.length; i++) {
            if (valor <= limites[i]) return i;
        }
        return limites.length - 1;
    }

    // =====================================================================
    // Leitura dos campos (mesmas regras e mensagens do SimuladorController)
    // =====================================================================

    private static void validar(String campo, Runnable acao) {
        try {
            acao.run();
        } catch (ErroCampo e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new ErroCampo(campo, e.getMessage());
        }
    }

    /**
     * Lê o salário no formato brasileiro (4.500,00 ou R$ 4.500,00). Também usado pelo SimuladorController.
     *
     * Um único ponto seguido de 1 ou 2 dígitos (ex.: 5500.00 ou 5500.5) é tratado como vírgula decimal,
     * senão o formato brasileiro leria o ponto como milhar e 5500.00 viraria R$ 550.000,00.
     */
    static double lerSalario(String salario) {
        String texto = salario == null ? "" : salario.replace(' ', ' ').replace("R$", "").strip();
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("Informe o salário bruto.");
        }
        if (texto.matches("\\d+\\.\\d{1,2}")) {
            texto = texto.replace('.', ',');
        }
        // Com ponto de milhar, os grupos precisam ter 3 dígitos (recusa "5.500.00" e "55.00,00")
        if (texto.contains(".") && !texto.matches("\\d{1,3}(\\.\\d{3})+(,\\d*)?")) {
            throw new IllegalArgumentException("Salário inválido. Use o formato 4.500,00.");
        }
        ParsePosition pos = new ParsePosition(0);
        Number valor = NumberFormat.getNumberInstance(PT_BR).parse(texto, pos);
        // isFinite: o formato brasileiro também aceita "NaN" e "∞"
        if (valor == null || pos.getIndex() != texto.length() || !Double.isFinite(valor.doubleValue())) {
            throw new IllegalArgumentException("Salário inválido. Use o formato 4.500,00.");
        }
        return valor.doubleValue();
    }

    private static int lerDependentes(String dependentes) {
        String texto = dependentes == null ? "" : dependentes.strip();
        if (texto.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de dependentes inválido.");
        }
    }

    private static LocalDate lerAdmissao(String admissao) {
        if (admissao == null || admissao.isBlank()) {
            throw new IllegalArgumentException("Informe a data de admissão.");
        }
        try {
            return LocalDate.parse(admissao.strip(), DATA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data de admissão inválida. Use o formato dd/mm/aaaa.");
        }
    }

    // =====================================================================
    // Formatação: 2 casas CORTADAS, sem arredondar (como na interface JavaFX)
    // =====================================================================

    /** R$ com 2 casas, sem arredondar. Usa espaço comum depois do R$ (o campo de salário reaproveita o texto). */
    static String moeda(double valor) {
        NumberFormat f = NumberFormat.getCurrencyInstance(PT_BR);
        f.setRoundingMode(RoundingMode.DOWN);
        return f.format(Arredondamento.duasCasas(valor)).replace(' ', ' ');
    }

    /** Fração como porcentagem com 2 casas, sem arredondar. Ex.: 0,161767 -> 16,17%. */
    static String percentual(double fracao) {
        NumberFormat f = NumberFormat.getNumberInstance(PT_BR);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        f.setRoundingMode(RoundingMode.DOWN);
        return f.format(Arredondamento.percentualDuasCasas(fracao)) + "%";
    }

    private static String mascaraCpf(String d) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            if (i == 3 || i == 6) sb.append('.');
            if (i == 9) sb.append('-');
            sb.append(d.charAt(i));
        }
        return sb.toString();
    }

    // =====================================================================
    // JSON simples (sem bibliotecas externas)
    // =====================================================================

    private static final class Json {
        private final StringBuilder sb = new StringBuilder();
        private final List<Boolean> primeiro = new ArrayList<>();

        private void separador() {
            int topo = primeiro.size() - 1;
            if (topo >= 0) {
                if (!primeiro.get(topo)) sb.append(',');
                primeiro.set(topo, false);
            }
        }

        Json abre() {
            if (!sb.isEmpty() && sb.charAt(sb.length() - 1) != ':') separador();
            sb.append('{');
            primeiro.add(true);
            return this;
        }

        Json fecha() {
            sb.append('}');
            primeiro.remove(primeiro.size() - 1);
            return this;
        }

        Json abreLista() {
            sb.append('[');
            primeiro.add(true);
            return this;
        }

        Json fechaLista() {
            sb.append(']');
            primeiro.remove(primeiro.size() - 1);
            return this;
        }

        /** Escreve "chave": e deixa o próximo valor (objeto ou lista) logo em seguida. */
        Json chave(String nome) {
            separador();
            sb.append(aspas(nome)).append(':');
            return this;
        }

        Json texto(String nome, String valor) {
            return chave(nome).valor(aspas(valor));
        }

        Json logico(String nome, boolean valor) {
            return chave(nome).valor(String.valueOf(valor));
        }

        Json inteiro(String nome, int valor) {
            return chave(nome).valor(String.valueOf(valor));
        }

        Json numero(String nome, double valor) {
            boolean finito = !Double.isNaN(valor) && !Double.isInfinite(valor);
            return chave(nome).valor(finito ? String.valueOf(valor) : "0");
        }

        Json lista(List<String> itens) {
            sb.append('[');
            for (int i = 0; i < itens.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(aspas(itens.get(i)));
            }
            sb.append(']');
            return this;
        }

        private Json valor(String bruto) {
            sb.append(bruto);
            return this;
        }

        private static String aspas(String s) {
            StringBuilder r = new StringBuilder("\"");
            for (char c : (s == null ? "" : s).toCharArray()) {
                switch (c) {
                    case '"' -> r.append("\\\"");
                    case '\\' -> r.append("\\\\");
                    case '\n' -> r.append("\\n");
                    case '\r' -> r.append("\\r");
                    case '\t' -> r.append("\\t");
                    default -> {
                        if (c < 0x20) r.append(String.format("\\u%04x", (int) c));
                        else r.append(c);
                    }
                }
            }
            return r.append('"').toString();
        }

        @Override
        public String toString() {
            return sb.toString();
        }
    }
}
