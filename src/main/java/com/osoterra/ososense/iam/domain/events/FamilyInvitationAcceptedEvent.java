package com.osoterra.ososense.iam.domain.events;

import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.shared.domain.events.DomainEvent;

import java.time.Instant;

public record FamilyInvitationAcceptedEvent(
        FamilyInvitationId invitationId,
        UserAccountId farmerId,
        UserAccountId memberId,
        Instant occurredOn) implements DomainEvent {
}
