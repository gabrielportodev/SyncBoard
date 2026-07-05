package me.gabrielporto.syncboard.backend.board.domain;

public enum CardCategory {
    TASK("Tarefa"),
    BUG("Bug"),
    FEATURE("Funcionalidade"),
    IMPROVEMENT("Melhoria"),
    DOCUMENTATION("Documentação");

    private final String label;

    CardCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
