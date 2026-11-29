package com.osoterra.ososense.iam.domain.services;

public record RevokeFamilyInvitationCommand(Long invitationId, Long requestingUserId) {
}
