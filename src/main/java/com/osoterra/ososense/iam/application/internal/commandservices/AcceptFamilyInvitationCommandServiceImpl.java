package com.osoterra.ososense.iam.application.internal.commandservices;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.model.UserAccount;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.repositories.FamilyInvitationRepository;
import com.osoterra.ososense.iam.domain.repositories.UserAccountRepository;
import com.osoterra.ososense.iam.domain.services.AcceptFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.AcceptFamilyInvitationCommandService;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import com.osoterra.ososense.shared.domain.exceptions.ForbiddenOperationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Only the account registered under the invited email may accept, and only within the
 * validity window of the invitation.
 */
@Service
@Transactional
class AcceptFamilyInvitationCommandServiceImpl implements AcceptFamilyInvitationCommandService {

    private final FamilyInvitationRepository familyInvitationRepository;
    private final UserAccountRepository userAccountRepository;

    AcceptFamilyInvitationCommandServiceImpl(
            FamilyInvitationRepository familyInvitationRepository, UserAccountRepository userAccountRepository) {
        this.familyInvitationRepository = familyInvitationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public FamilyInvitation handle(AcceptFamilyInvitationCommand command) {
        FamilyInvitationId id = new FamilyInvitationId(command.invitationId());
        FamilyInvitation invitation = familyInvitationRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("error.family-invitation.not-found", id));
        UserAccountId memberId = new UserAccountId(command.requestingUserId());
        UserAccount member = userAccountRepository
                .findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("error.account.not-found", memberId));

        if (!invitation.isAddressedTo(member.getEmail())) {
            throw new ForbiddenOperationException("error.family-invitation.not-invitee");
        }

        invitation.accept(memberId);
        return familyInvitationRepository.save(invitation);
    }
}
