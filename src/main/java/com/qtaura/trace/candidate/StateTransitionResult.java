package com.qtaura.trace.candidate;

public class StateTransitionResult {
    public enum Status { SUCCESS, NOT_FOUND, NO_CHANGE }

    private final Status status;
    private final int candidateId;
    private final InvestigationState oldState;
    private final InvestigationState newState;
    private final int demotedCandidateId;

    public StateTransitionResult(Status status, int candidateId, InvestigationState oldState, InvestigationState newState, int demotedCandidateId) {
        this.status = status;
        this.candidateId = candidateId;
        this.oldState = oldState;
        this.newState = newState;
        this.demotedCandidateId = demotedCandidateId;
    }

    public Status status() { return status; }
    public int candidateId() { return candidateId; }
    public InvestigationState oldState() { return oldState; }
    public InvestigationState newState() { return newState; }
    public int demotedCandidateId() { return demotedCandidateId; }
}
