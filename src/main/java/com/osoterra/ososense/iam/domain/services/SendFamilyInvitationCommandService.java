package com.osoterra.ososense.iam.domain.services;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;

public interface SendFamilyInvitationCommandService {

    FamilyInvitation handle(SendFamilyInvitationCommand command);
}
