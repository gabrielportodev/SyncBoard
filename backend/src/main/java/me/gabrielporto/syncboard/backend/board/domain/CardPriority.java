package me.gabrielporto.syncboard.backend.board.domain;

public enum CardPriority {
    LOW("Baixa"),
    MEDIUM("Média"),
    HIGH("Alta"),
    URGENT("Urgente");

    private final String label;

    CardPriority(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
