package com.osoterra.ososense.iam.application.internal.commandservices;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.repositories.FamilyInvitationRepository;
import com.osoterra.ososense.iam.domain.services.RevokeFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.RevokeFamilyInvitationCommandService;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import com.osoterra.ososense.shared.domain.exceptions.ForbiddenOperationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RevokeFamilyInvitationCommandServiceImpl implements RevokeFamilyInvitationCommandService {

    private final FamilyInvitationRepository familyInvitationRepository;

    RevokeFamilyInvitationCommandServiceImpl(FamilyInvitationRepository familyInvitationRepository) {
        this.familyInvitationRepository = familyInvitationRepository;
    }

    @Override
    public FamilyInvitation handle(RevokeFamilyInvitationCommand command) {
        FamilyInvitationId id = new FamilyInvitationId(command.invitationId());
        FamilyInvitation invitation = familyInvitationRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("error.family-invitation.not-found", id));

        if (!invitation.getFarmerId().value().equals(command.requestingUserId())) {
            throw new ForbiddenOperationException("error.family-invitation.farmer-only-revoke");
        }

        invitation.revoke();
        return familyInvitationRepository.save(invitation);
    }
}
