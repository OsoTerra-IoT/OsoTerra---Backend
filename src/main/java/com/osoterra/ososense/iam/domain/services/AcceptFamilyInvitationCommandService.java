package com.osoterra.ososense.iam.domain.services;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;

public interface AcceptFamilyInvitationCommandService {

    FamilyInvitation handle(AcceptFamilyInvitationCommand command);
}
