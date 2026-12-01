package br.com.simulador.irpf.calculos;

/**
 * Imposto de Renda Retido na Fonte (IRRF) mensal - tabela progressiva 2026.
 *
 * Base de cálculo = salário - dedução usada, onde a dedução usada é a MAIOR entre
 * as deduções legais (INSS + dependentes x dedução por dependente) e o desconto
 * simplificado mensal, como faz o simulador da Receita Federal.
 * IR = soma, faixa por faixa, de (parte da base na faixa x alíquota), menos o redutor da Lei 15.270/2025
 * (isenção efetiva até R$ 5.000,00 e redução gradual até R$ 7.350,00).
 */
public class CalculadoraIrpf {

    public static final double DEDUCAO_DEPENDENTE = 189.59;

    /** Desconto simplificado mensal (25% do limite da faixa isenta), usado quando supera as deduções legais. */
    public static final double DESCONTO_SIMPLIFICADO = 607.20;

    // Limite superior da base de cada faixa, alíquota e parcela a deduzir (esta só para exibir na tabela)
    private static final double[] LIMITES = {2428.80, 2826.65, 3751.05, 4664.68, Double.MAX_VALUE};
    private static final double[] ALIQUOTAS = {0.0, 0.075, 0.15, 0.225, 0.275};
    private static final double[] DEDUCOES = {0.0, 182.16, 394.16, 675.49, 908.73};

    // Redutor para rendimentos mensais até 7.350,00
    public static final double ISENTO_ATE = 5000.00;
    public static final double REDUTOR_ATE = 7350.00;
    private static final double REDUTOR_FIXO = 978.62;
    private static final double REDUTOR_COEF = 0.133145;

    /** Limites das faixas da base de cálculo (cópia; o último é "sem limite"). */
    public static double[] limites() { return LIMITES.clone(); }

    /** Alíquotas de cada faixa (cópia). */
    public static double[] aliquotas() { return ALIQUOTAS.clone(); }

    /** Parcela a deduzir de cada faixa (cópia). */
    public static double[] deducoes() { return DEDUCOES.clone(); }

    /** INSS + dedução por dependente. */
    public static double deducoesLegais(double inss, int dependentes) {
        return Arredondamento.centavos(inss + deducaoDependentes(dependentes));
    }

    /** Dependentes x dedução por dependente. */
    static double deducaoDependentes(int dependentes) {
        return Arredondamento.centavos(DEDUCAO_DEPENDENTE * dependentes);
    }

    /** Dedução abatida do salário: a maior entre as deduções legais e o desconto simplificado. */
    public static double deducaoUtilizada(double inss, int dependentes) {
        return deducaoUtilizada(inss, dependentes, true);
    }

    /**
     * Dedução abatida do rendimento. Com {@code permiteSimplificado} = false (13º salário, que tem
     * tributação exclusiva na fonte) só valem INSS + dependentes.
     */
    public static double deducaoUtilizada(double inss, int dependentes, boolean permiteSimplificado) {
        double legais = deducoesLegais(inss, dependentes);
        return permiteSimplificado ? Math.max(legais, DESCONTO_SIMPLIFICADO) : legais;
    }

    /** true quando o desconto simplificado é mais vantajoso que as deduções legais. */
    public static boolean usaDescontoSimplificado(double inss, int dependentes) {
        return DESCONTO_SIMPLIFICADO > deducoesLegais(inss, dependentes);
    }

    public static double baseCalculo(double salario, double inss, int dependentes) {
        return baseCalculo(salario, inss, dependentes, true);
    }

    public static double baseCalculo(double salario, double inss, int dependentes, boolean permiteSimplificado) {
        double base = Arredondamento.centavos(salario - deducaoUtilizada(inss, dependentes, permiteSimplificado));
        return Math.max(base, 0);
    }

    /** IR do mês, com 2 casas decimais cortadas (sem arredondar). */
    public static double calcular(double salario, double inss, int dependentes) {
        return calcular(salario, inss, dependentes, true);
    }

    /**
     * IR com 2 casas decimais cortadas (sem arredondar). {@code salario} é o rendimento bruto do mês
     * ou do 13º; o redutor da Lei 15.270/2025 é calculado sobre ele nos dois casos.
     */
    public static double calcular(double salario, double inss, int dependentes, boolean permiteSimplificado) {
        if (salario <= ISENTO_ATE) {
            return 0; // redutor da Lei 15.270/2025 zera o imposto
        }
        double base = baseCalculo(salario, inss, dependentes, permiteSimplificado);

        // Faixa por faixa, como o simulador da Receita: cada alíquota incide só sobre a parte da base
        // dentro da sua faixa. Não usa a "parcela a deduzir" porque ela vem arredondada na tabela
        // (908,73 em vez de 908,7215) e, cortando sem arredondar, isso tiraria 1 centavo do imposto.
        double imposto = 0;
        double limiteAnterior = 0;
        for (int i = 0; i < LIMITES.length && base > limiteAnterior; i++) {
            // o último limite é Double.MAX_VALUE, então Math.min devolve a própria base
            double parteNaFaixa = Math.min(base, LIMITES[i]) - limiteAnterior;
            imposto += parteNaFaixa * ALIQUOTAS[i];
            limiteAnterior = LIMITES[i];
        }
        imposto -= redutor(salario);

        return Arredondamento.duasCasas(Math.max(imposto, 0));
    }

    public static double aliquotaDaFaixa(double base) {
        for (int i = 0; i < LIMITES.length; i++) {
            if (base <= LIMITES[i]) {
                return ALIQUOTAS[i];
            }
        }
        return 0;
    }

    /** Redução gradual para salários acima de ISENTO_ATE e até REDUTOR_ATE (Lei 15.270/2025). */
    private static double redutor(double salario) {
        if (salario <= REDUTOR_ATE) {
            return REDUTOR_FIXO - REDUTOR_COEF * salario;
        }
        return 0;
    }
}
