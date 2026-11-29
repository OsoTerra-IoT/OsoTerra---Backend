package com.osoterra.ososense.iam.domain.model;

/**
 * Lifecycle of a family invitation. {@link #EXPIRED} is reached by time alone: a pending
 * invitation that nobody accepted within its validity window.
 */
public enum InvitationStatus {
    PENDING,
    ACCEPTED,
    REVOKED,
    EXPIRED
}
