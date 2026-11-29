package com.osoterra.ososense.iam.application.internal.commandservices;

import com.osoterra.ososense.iam.domain.model.EmailAddress;
import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.UserAccount;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.repositories.FamilyInvitationRepository;
import com.osoterra.ososense.iam.domain.repositories.UserAccountRepository;
import com.osoterra.ososense.iam.domain.services.SendFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.SendFamilyInvitationCommandService;
import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import com.osoterra.ososense.shared.domain.exceptions.ForbiddenOperationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Only a farmer invites, never to their own email, and never twice to the same email while an
 * earlier invitation is still pending or accepted. The relative does not need an account yet:
 * they can register later with the invited email and accept then.
 */
@Service
@Transactional
class SendFamilyInvitationCommandServiceImpl implements SendFamilyInvitationCommandService {

    private final FamilyInvitationRepository familyInvitationRepository;
    private final UserAccountRepository userAccountRepository;

    SendFamilyInvitationCommandServiceImpl(
            FamilyInvitationRepository familyInvitationRepository, UserAccountRepository userAccountRepository) {
        this.familyInvitationRepository = familyInvitationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public FamilyInvitation handle(SendFamilyInvitationCommand command) {
        UserAccountId farmerId = new UserAccountId(command.farmerId());
        UserAccount farmer = userAccountRepository
                .findById(farmerId)
                .orElseThrow(() -> new EntityNotFoundException("error.account.not-found", farmerId));
        if (farmer.isAdvisor()) {
            throw new ForbiddenOperationException("error.family-invitation.farmer-only");
        }

        EmailAddress inviteeEmail = new EmailAddress(command.inviteeEmail().trim());
        if (farmer.getEmail().equals(inviteeEmail)) {
            throw new BusinessRuleViolationException("error.family-invitation.self");
        }
        boolean alreadyInvited = familyInvitationRepository.findByFarmerId(farmerId).stream()
                .anyMatch(invitation -> invitation.isAddressedTo(inviteeEmail) && invitation.isOpen());
        if (alreadyInvited) {
            throw new BusinessRuleViolationException("error.family-invitation.duplicate");
        }
        return familyInvitationRepository.save(FamilyInvitation.send(farmerId, inviteeEmail));
    }
}
