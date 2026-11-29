package com.osoterra.ososense.iam.interfaces.rest.controllers;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.services.AcceptFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.AcceptFamilyInvitationCommandService;
import com.osoterra.ososense.iam.domain.services.FamilyInvitationQueryService;
import com.osoterra.ososense.iam.domain.services.RevokeFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.RevokeFamilyInvitationCommandService;
import com.osoterra.ososense.iam.domain.services.SendFamilyInvitationCommand;
import com.osoterra.ososense.iam.domain.services.SendFamilyInvitationCommandService;
import com.osoterra.ososense.iam.interfaces.rest.resources.FamilyInvitationResource;
import com.osoterra.ososense.iam.interfaces.rest.resources.FamilyInvitationResourceAssembler;
import com.osoterra.ososense.iam.interfaces.rest.resources.SendFamilyInvitationResource;
import com.osoterra.ososense.shared.interfaces.rest.CurrentUserId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * US14: a farmer invites a relative by email to follow their plots read-only. The relative
 * accepts with the account registered under that email within 7 days, and the farmer can
 * revoke the invitation at any time, which also ends the access.
 */
@RestController
@RequestMapping("/api/v1/family-invitations")
class FamilyInvitationController {

    private final SendFamilyInvitationCommandService sendFamilyInvitationCommandService;
    private final AcceptFamilyInvitationCommandService acceptFamilyInvitationCommandService;
    private final RevokeFamilyInvitationCommandService revokeFamilyInvitationCommandService;
    private final FamilyInvitationQueryService familyInvitationQueryService;
    private final FamilyInvitationResourceAssembler familyInvitationResourceAssembler;

    FamilyInvitationController(
            SendFamilyInvitationCommandService sendFamilyInvitationCommandService,
            AcceptFamilyInvitationCommandService acceptFamilyInvitationCommandService,
            RevokeFamilyInvitationCommandService revokeFamilyInvitationCommandService,
            FamilyInvitationQueryService familyInvitationQueryService,
            FamilyInvitationResourceAssembler familyInvitationResourceAssembler) {
        this.sendFamilyInvitationCommandService = sendFamilyInvitationCommandService;
        this.acceptFamilyInvitationCommandService = acceptFamilyInvitationCommandService;
        this.revokeFamilyInvitationCommandService = revokeFamilyInvitationCommandService;
        this.familyInvitationQueryService = familyInvitationQueryService;
        this.familyInvitationResourceAssembler = familyInvitationResourceAssembler;
    }

    @PostMapping
    ResponseEntity<FamilyInvitationResource> send(
            @Valid @RequestBody SendFamilyInvitationResource request, @CurrentUserId Long farmerId) {
        FamilyInvitation invitation = sendFamilyInvitationCommandService.handle(
                new SendFamilyInvitationCommand(farmerId, request.inviteeEmail()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(familyInvitationResourceAssembler.toResource(invitation));
    }

    /**
     * The invitations the caller sent as a farmer plus the ones sent to their email, newest first.
     */
    @GetMapping
    List<FamilyInvitationResource> mine(@CurrentUserId Long userId) {
        return familyInvitationQueryService.findInvitationsOf(new UserAccountId(userId)).stream()
                .map(familyInvitationResourceAssembler::toResource)
                .toList();
    }

    @PostMapping("/{id}/acceptance")
    ResponseEntity<FamilyInvitationResource> accept(@PathVariable Long id, @CurrentUserId Long requestingUserId) {
        FamilyInvitation invitation = acceptFamilyInvitationCommandService.handle(
                new AcceptFamilyInvitationCommand(id, requestingUserId));
        return ResponseEntity.ok(familyInvitationResourceAssembler.toResource(invitation));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> revoke(@PathVariable Long id, @CurrentUserId Long requestingUserId) {
        revokeFamilyInvitationCommandService.handle(new RevokeFamilyInvitationCommand(id, requestingUserId));
        return ResponseEntity.noContent().build();
    }
}
