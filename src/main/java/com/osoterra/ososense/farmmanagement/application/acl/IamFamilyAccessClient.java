package com.osoterra.ososense.farmmanagement.application.acl;

import com.osoterra.ososense.farmmanagement.domain.gateways.FamilyAccessLookup;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.services.FamilyInvitationQueryService;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Anti-corruption layer resolving accepted family invitations through IAM.
 */
@Component
class IamFamilyAccessClient implements FamilyAccessLookup {

    private final FamilyInvitationQueryService familyInvitationQueryService;

    IamFamilyAccessClient(FamilyInvitationQueryService familyInvitationQueryService) {
        this.familyInvitationQueryService = familyInvitationQueryService;
    }

    @Override
    public boolean isFamilyMember(Long userId, Long farmerId) {
        return findFarmersSharingWith(userId).contains(farmerId);
    }

    @Override
    public List<Long> findFarmersSharingWith(Long userId) {
        return familyInvitationQueryService.findFarmersSharingWith(new UserAccountId(userId)).stream()
                .map(UserAccountId::value)
                .toList();
    }
}
