package com.osoterra.ososense.iam.infrastructure.persistence.jpa;

import com.osoterra.ososense.iam.domain.model.EmailAddress;
import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.model.UserAccountId;

final class FamilyInvitationMapper {

    private FamilyInvitationMapper() {
    }

    static FamilyInvitation toDomain(FamilyInvitationJpaEntity entity) {
        return FamilyInvitation.reconstruct(
                new FamilyInvitationId(entity.getId()),
                new UserAccountId(entity.getFarmerId()),
                new EmailAddress(entity.getInviteeEmail()),
                entity.getMemberId() == null ? null : new UserAccountId(entity.getMemberId()),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getRespondedAt());
    }

    static FamilyInvitationJpaEntity toEntity(FamilyInvitation invitation) {
        Long id = invitation.getId() == null ? null : invitation.getId().value();
        return new FamilyInvitationJpaEntity(
                id,
                invitation.getFarmerId().value(),
                invitation.getInviteeEmail().value(),
                invitation.getMemberId().map(UserAccountId::value).orElse(null),
                invitation.getStatus(),
                invitation.getCreatedAt(),
                invitation.getRespondedAt().orElse(null));
    }
}
