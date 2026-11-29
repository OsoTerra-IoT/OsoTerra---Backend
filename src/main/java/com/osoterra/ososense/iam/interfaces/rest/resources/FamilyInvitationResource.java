package com.osoterra.ososense.iam.interfaces.rest.resources;

import java.time.LocalDateTime;

/**
 * A family invitation as both sides see it. {@code status} is PENDING, ACCEPTED, REVOKED or
 * EXPIRED; {@code expiresAt} is the last moment it can be accepted.
 */
public record FamilyInvitationResource(
        Long id,
        Long farmerId,
        String farmerName,
        String inviteeEmail,
        String status,
        LocalDateTime createdAt,
        LocalDateTime expiresAt) {
}
