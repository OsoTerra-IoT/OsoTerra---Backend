package com.osoterra.ososense.iam.interfaces.rest.resources;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.services.UserAccountQueryService;
import org.springframework.stereotype.Component;

/**
 * Builds the invitation resource with the name of the farmer, so the relative knows who is
 * inviting them before accepting.
 */
@Component
public class FamilyInvitationResourceAssembler {

    private final UserAccountQueryService userAccountQueryService;

    FamilyInvitationResourceAssembler(UserAccountQueryService userAccountQueryService) {
        this.userAccountQueryService = userAccountQueryService;
    }

    public FamilyInvitationResource toResource(FamilyInvitation invitation) {
        String farmerName = userAccountQueryService.findById(invitation.getFarmerId())
                .map(account -> account.getName().getFullName())
                .orElse(null);
        return new FamilyInvitationResource(
                invitation.getId().value(),
                invitation.getFarmerId().value(),
                farmerName,
                invitation.getInviteeEmail().value(),
                invitation.getStatus().name(),
                invitation.getCreatedAt(),
                invitation.getExpiresAt());
    }
}
