package com.osoterra.ososense.iam.interfaces.rest.resources;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * The email of the relative the farmer invites to follow their plots.
 */
public record SendFamilyInvitationResource(@NotBlank @Email String inviteeEmail) {
}
