package com.qtaura.trace.candidate;

public enum InvestigationState {
    NEW,
    INVESTIGATING,
    CONFIRMED,
    IGNORED;

    public static int precedence(InvestigationState state) {
        return switch (state) {
            case CONFIRMED -> 3;
            case INVESTIGATING -> 2;
            case NEW -> 1;
            case IGNORED -> 0;
        };
    }

    public boolean isActive() {
        return this != IGNORED;
    }
}
