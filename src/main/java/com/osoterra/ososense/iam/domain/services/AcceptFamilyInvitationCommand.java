package com.osoterra.ososense.iam.domain.services;

public record AcceptFamilyInvitationCommand(Long invitationId, Long requestingUserId) {
}
