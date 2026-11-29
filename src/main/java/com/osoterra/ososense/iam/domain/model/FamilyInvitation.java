package com.osoterra.ososense.iam.domain.model;

import com.osoterra.ososense.iam.domain.events.FamilyInvitationAcceptedEvent;
import com.osoterra.ososense.iam.domain.events.FamilyInvitationRevokedEvent;
import com.osoterra.ososense.iam.domain.exceptions.FamilyInvitationExpiredException;
import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;
import com.osoterra.ososense.shared.domain.model.AggregateRoot;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate root for a farmer's invitation to a relative, identified by email, to follow the
 * farmer's plots. Once the relative accepts it with the account registered under that email,
 * they get read-only access to every plot of the farmer (plot detail, readings and alerts)
 * until the farmer revokes it. An invitation can only be accepted within
 * {@link #VALIDITY_DAYS} days of being sent; after that the farmer must send a new one.
 */
public final class FamilyInvitation extends AggregateRoot<FamilyInvitationId> {

    /** Days a pending invitation stays valid after it is sent. */
    public static final int VALIDITY_DAYS = 7;

    private final UserAccountId farmerId;
    private final EmailAddress inviteeEmail;
    private UserAccountId memberId;
    private InvitationStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime respondedAt;

    private FamilyInvitation(
            FamilyInvitationId id,
            UserAccountId farmerId,
            EmailAddress inviteeEmail,
            UserAccountId memberId,
            InvitationStatus status,
            LocalDateTime createdAt,
            LocalDateTime respondedAt) {
        super(id);
        this.farmerId = Objects.requireNonNull(farmerId, "farmerId");
        this.inviteeEmail = Objects.requireNonNull(inviteeEmail, "inviteeEmail");
        this.memberId = memberId;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.respondedAt = respondedAt;
    }

    /**
     * Creates a new invitation in {@link InvitationStatus#PENDING}, sent now.
     */
    public static FamilyInvitation send(UserAccountId farmerId, EmailAddress inviteeEmail) {
        return send(farmerId, inviteeEmail, LocalDateTime.now());
    }

    /**
     * Creates a new invitation in {@link InvitationStatus#PENDING}, sent at the given time.
     */
    public static FamilyInvitation send(UserAccountId farmerId, EmailAddress inviteeEmail, LocalDateTime sentAt) {
        return new FamilyInvitation(null, farmerId, inviteeEmail, null, InvitationStatus.PENDING, sentAt, null);
    }

    /**
     * Rebuilds an invitation from persisted data without raising any domain event.
     */
    public static FamilyInvitation reconstruct(
            FamilyInvitationId id,
            UserAccountId farmerId,
            EmailAddress inviteeEmail,
            UserAccountId memberId,
            InvitationStatus status,
            LocalDateTime createdAt,
            LocalDateTime respondedAt) {
        return new FamilyInvitation(id, farmerId, inviteeEmail, memberId, status, createdAt, respondedAt);
    }

    /**
     * Records that the relative accepted now. See {@link #accept(UserAccountId, LocalDateTime)}.
     */
    public void accept(UserAccountId acceptingMemberId) {
        accept(acceptingMemberId, LocalDateTime.now());
    }

    /**
     * Records that the relative, signed in as {@code acceptingMemberId}, accepted the invitation
     * at {@code acceptedAt}: moves it to {@link InvitationStatus#ACCEPTED} and raises
     * {@link FamilyInvitationAcceptedEvent}.
     *
     * @throws FamilyInvitationExpiredException if more than {@link #VALIDITY_DAYS} days passed
     *                                          since it was sent
     * @throws BusinessRuleViolationException   if it was already accepted or revoked
     */
    public void accept(UserAccountId acceptingMemberId, LocalDateTime acceptedAt) {
        Objects.requireNonNull(acceptingMemberId, "acceptingMemberId");
        InvitationStatus current = statusAt(acceptedAt);
        if (current == InvitationStatus.EXPIRED) {
            throw new FamilyInvitationExpiredException();
        }
        if (current != InvitationStatus.PENDING) {
            throw new BusinessRuleViolationException("error.family-invitation.not-pending");
        }
        if (acceptingMemberId.equals(farmerId)) {
            throw new BusinessRuleViolationException("error.family-invitation.self");
        }
        this.status = InvitationStatus.ACCEPTED;
        this.memberId = acceptingMemberId;
        this.respondedAt = acceptedAt;
        registerEvent(new FamilyInvitationAcceptedEvent(id, farmerId, acceptingMemberId, Instant.now()));
    }

    /**
     * The farmer withdraws the invitation, whatever its state, and an accepted one stops giving
     * access. Raises {@link FamilyInvitationRevokedEvent}.
     *
     * @throws BusinessRuleViolationException if it is already revoked
     */
    public void revoke() {
        if (status == InvitationStatus.REVOKED) {
            throw new BusinessRuleViolationException("error.family-invitation.already-revoked");
        }
        this.status = InvitationStatus.REVOKED;
        this.respondedAt = LocalDateTime.now();
        registerEvent(new FamilyInvitationRevokedEvent(id, farmerId, Instant.now()));
    }

    /**
     * The status at the given moment: a pending invitation becomes {@link InvitationStatus#EXPIRED}
     * once more than {@link #VALIDITY_DAYS} days have passed since it was sent.
     */
    public InvitationStatus statusAt(LocalDateTime moment) {
        if (status == InvitationStatus.PENDING && moment.isAfter(getExpiresAt())) {
            return InvitationStatus.EXPIRED;
        }
        return status;
    }

    /** The status right now. */
    public InvitationStatus getStatus() {
        return statusAt(LocalDateTime.now());
    }

    /**
     * Returns {@code true} while the invitation gives the member read access to the farmer's plots.
     */
    public boolean grantsAccess() {
        return status == InvitationStatus.ACCEPTED;
    }

    /** Pending (and not yet expired) or accepted: what blocks sending a duplicate to the same email. */
    public boolean isOpen() {
        InvitationStatus current = getStatus();
        return current == InvitationStatus.PENDING || current == InvitationStatus.ACCEPTED;
    }

    public boolean isAddressedTo(EmailAddress email) {
        return inviteeEmail.equals(email);
    }

    public UserAccountId getFarmerId() {
        return farmerId;
    }

    public EmailAddress getInviteeEmail() {
        return inviteeEmail;
    }

    public Optional<UserAccountId> getMemberId() {
        return Optional.ofNullable(memberId);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** The last moment the invitation can be accepted. */
    public LocalDateTime getExpiresAt() {
        return createdAt.plusDays(VALIDITY_DAYS);
    }

    public Optional<LocalDateTime> getRespondedAt() {
        return Optional.ofNullable(respondedAt);
    }
}
