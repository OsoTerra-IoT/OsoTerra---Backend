package com.osoterra.ososense.iam.domain.repositories;

import com.osoterra.ososense.iam.domain.model.EmailAddress;
import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.model.UserAccountId;

import java.util.List;
import java.util.Optional;

public interface FamilyInvitationRepository {

    FamilyInvitation save(FamilyInvitation invitation);

    Optional<FamilyInvitation> findById(FamilyInvitationId id);

    /** Every invitation the farmer sent, newest first. */
    List<FamilyInvitation> findByFarmerId(UserAccountId farmerId);

    /** Every invitation sent to the email, newest first. */
    List<FamilyInvitation> findByInviteeEmail(EmailAddress inviteeEmail);

    /** Accepted invitations that currently give the member read access to a farmer's plots. */
    List<FamilyInvitation> findAcceptedByMemberId(UserAccountId memberId);
}
