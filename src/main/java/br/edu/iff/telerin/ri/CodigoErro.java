package br.edu.iff.telerin.ri;

// As falhas de execução da seção 22.7.
public enum CodigoErro {
    I_RANGE("I-RANGE"),
    I_ZERO("I-ZERO"),
    F_RANGE("F-RANGE"),
    F_ZERO("F-ZERO"),
    B_SHIFT("B-SHIFT"),
    T_RANGE("T-RANGE"),
    R_COUNT("R-COUNT"),
    V_INDEX("V-INDEX");

    private final String codigo;

    CodigoErro(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public String toString() {
        return this.codigo;
    }
}
