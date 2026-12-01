package br.com.simulador.irpf.calculos;

/**
 * Valores com 2 casas decimais SEM arredondar: as casas extras são cortadas (truncadas),
 * como faz o simulador da Receita Federal. Ex.: 1.536,7899 -> 1.536,78 e 16,1767% -> 16,17%.
 *
 * Cuidado com o double: ele guarda 8.892,80 como 8.892,7999999..., e cortar esse valor
 * direto daria 8.892,79. Por isso somamos uma tolerância minúscula (0,000000001 real) antes
 * de cortar: ela só corrige esse "erro de máquina" e é pequena demais para mudar um valor real.
 */
public final class Arredondamento {

    /** Tolerância em centavos (= 0,000000001 real) para absorver o erro de conta do double. */
    private static final double TOLERANCIA = 0.0000001;

    private Arredondamento() {
    }

    /** Corta um valor em 2 casas decimais, sem arredondar. Ex.: 1536,7899 -> 1536,78. */
    public static double duasCasas(double valor) {
        double centavos = valor * 100;
        if (valor >= 0) {
            centavos = Math.floor(centavos + TOLERANCIA);
        } else {
            centavos = Math.ceil(centavos - TOLERANCIA); // negativo: corta em direção ao zero
        }
        return centavos / 100;
    }

    /** Converte uma fração em porcentagem com 2 casas, sem arredondar. Ex.: 0,161767 -> 16,17. */
    public static double percentualDuasCasas(double fracao) {
        return duasCasas(fracao * 100);
    }

    /**
     * Ajusta para o centavo mais próximo o resultado de somas e subtrações entre valores que já
     * têm 2 casas. Ex.: 5500 - 571,51 - 190,47 dá 4738,0199999... no double; aqui vira 4738,02.
     */
    public static double centavos(double valor) {
        return Math.round(valor * 100) / 100.0;
    }
}
