package br.com.simulador.irpf;

public class Pessoa {

    /** Limite de dependentes aceito em todas as interfaces (console, JavaFX e HTML). */
    public static final int MAX_DEPENDENTES = 99;

    private String nome;
    private String cpf;
    private double salario;
    private int dependentes;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome.");
        }
        this.nome = nome.strip();
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        String digitos = cpf == null ? "" : cpf.replaceAll("[.\\-\\s]", "");
        if (!digitos.matches("\\d{11}")) {
            throw new IllegalArgumentException("CPF deve conter 11 dígitos numéricos.");
        }
        this.cpf = digitos;
    }

    public double getSalario() {
        return salario;
    }

    public void setSalario(double salario) {
        if (!Double.isFinite(salario)) {
            throw new IllegalArgumentException("Salário inválido.");
        }
        if (salario < 0) {
            throw new IllegalArgumentException("Salário não pode ser negativo.");
        }
        this.salario = salario;
    }

    public int getDependentes() {
        return dependentes;
    }

    public void setDependentes(int dependentes) {
        if (dependentes < 0) {
            throw new IllegalArgumentException("Número de dependentes não pode ser negativo.");
        }
        if (dependentes > MAX_DEPENDENTES) {
            throw new IllegalArgumentException("Número de dependentes deve ser no máximo " + MAX_DEPENDENTES + ".");
        }
        this.dependentes = dependentes;
    }
}
