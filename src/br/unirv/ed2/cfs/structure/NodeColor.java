package br.unirv.ed2.cfs.structure;

public enum NodeColor {
    RED("Vermelho"),
    BLACK("Preto");

    private final String label;

    NodeColor(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
