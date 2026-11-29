package com.osoterra.ososense.iam.domain.services;

/**
 * A farmer invites a relative, by email, to follow their plots read-only.
 */
public record SendFamilyInvitationCommand(Long farmerId, String inviteeEmail) {
}
