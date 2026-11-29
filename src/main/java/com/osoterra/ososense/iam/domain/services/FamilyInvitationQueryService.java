package com.osoterra.ososense.iam.domain.services;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.UserAccountId;

import java.util.List;

public interface FamilyInvitationQueryService {

    /**
     * Invitations the user sent as a farmer plus the ones sent to the email of the user, newest first.
     */
    List<FamilyInvitation> findInvitationsOf(UserAccountId userId);

    /**
     * Farmers whose plots the user may read through an accepted family invitation.
     */
    List<UserAccountId> findFarmersSharingWith(UserAccountId memberId);
}
