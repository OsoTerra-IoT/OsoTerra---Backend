package com.osoterra.ososense.iam.domain.exceptions;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;

/**
 * Raised when someone tries to accept a family invitation after its validity window of
 * {@link FamilyInvitation#VALIDITY_DAYS} days: the farmer must send a new one.
 */
public class FamilyInvitationExpiredException extends BusinessRuleViolationException {

    public FamilyInvitationExpiredException() {
        super("error.family-invitation.expired", FamilyInvitation.VALIDITY_DAYS);
    }
}
