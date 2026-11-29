package com.osoterra.ososense.iam.domain.model;

import com.osoterra.ososense.iam.domain.events.FamilyInvitationAcceptedEvent;
import com.osoterra.ososense.iam.domain.events.FamilyInvitationRevokedEvent;
import com.osoterra.ososense.iam.domain.exceptions.FamilyInvitationExpiredException;
import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FamilyInvitationTest {

    private static final UserAccountId FARMER_ID = new UserAccountId(1L);
    private static final UserAccountId RELATIVE_ID = new UserAccountId(2L);
    private static final EmailAddress RELATIVE_EMAIL = new EmailAddress("hija@example.com");
    private static final LocalDateTime SENT_AT = LocalDateTime.of(2026, 11, 1, 9, 0);

    @Test
    void sendCreatesAPendingInvitationThatExpiresSevenDaysLater() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);

        assertThat(invitation.statusAt(SENT_AT)).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getExpiresAt()).isEqualTo(SENT_AT.plusDays(7));
        assertThat(invitation.grantsAccess()).isFalse();
        assertThat(invitation.getMemberId()).isEmpty();
        assertThat(invitation.pullDomainEvents()).isEmpty();
    }

    @Test
    void anInvitationIsStillPendingExactlySevenDaysAfterItWasSent() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);

        assertThat(invitation.statusAt(SENT_AT.plusDays(7))).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.statusAt(SENT_AT.plusDays(7).plusSeconds(1))).isEqualTo(InvitationStatus.EXPIRED);
    }

    @Test
    void acceptWithinSevenDaysGrantsAccessAndPublishesFamilyInvitationAcceptedEvent() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);

        invitation.accept(RELATIVE_ID, SENT_AT.plusDays(7));

        assertThat(invitation.statusAt(SENT_AT.plusDays(30))).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.grantsAccess()).isTrue();
        assertThat(invitation.getMemberId()).contains(RELATIVE_ID);
        assertThat(invitation.getRespondedAt()).contains(SENT_AT.plusDays(7));
        assertThat(invitation.pullDomainEvents()).hasSize(1).first()
                .isInstanceOf(FamilyInvitationAcceptedEvent.class);
    }

    @Test
    void acceptAfterSevenDaysIsRejectedAsExpired() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);

        assertThatThrownBy(() -> invitation.accept(RELATIVE_ID, SENT_AT.plusDays(8)))
                .isInstanceOf(FamilyInvitationExpiredException.class)
                .hasMessage("error.family-invitation.expired");
        assertThat(invitation.grantsAccess()).isFalse();
        assertThat(invitation.pullDomainEvents()).isEmpty();
    }

    @Test
    void anExpiredInvitationCarriesTheValidityDaysForItsMessage() {
        FamilyInvitationExpiredException expired = new FamilyInvitationExpiredException();

        assertThat(expired.getMessageArguments()).containsExactly(FamilyInvitation.VALIDITY_DAYS);
        assertThat(expired).isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void acceptFailsWhenTheInvitationWasAlreadyAccepted() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);
        invitation.accept(RELATIVE_ID, SENT_AT.plusDays(1));

        assertThatThrownBy(() -> invitation.accept(RELATIVE_ID, SENT_AT.plusDays(2)))
                .isInstanceOf(BusinessRuleViolationException.class)
                .isNotInstanceOf(FamilyInvitationExpiredException.class);
    }

    @Test
    void acceptFailsWhenTheInvitationWasRevoked() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);
        invitation.revoke();

        assertThatThrownBy(() -> invitation.accept(RELATIVE_ID, SENT_AT.plusDays(1)))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("error.family-invitation.not-pending");
    }

    @Test
    void theFarmerCannotAcceptTheirOwnInvitation() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);

        assertThatThrownBy(() -> invitation.accept(FARMER_ID, SENT_AT.plusDays(1)))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void revokingAnAcceptedInvitationRemovesTheAccessAndPublishesFamilyInvitationRevokedEvent() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);
        invitation.accept(RELATIVE_ID, SENT_AT.plusDays(1));
        invitation.pullDomainEvents();

        invitation.revoke();

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.REVOKED);
        assertThat(invitation.grantsAccess()).isFalse();
        assertThat(invitation.pullDomainEvents()).hasSize(1).first()
                .isInstanceOf(FamilyInvitationRevokedEvent.class);
    }

    @Test
    void anExpiredInvitationCanStillBeRevoked() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT.minusDays(10));

        invitation.revoke();

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.REVOKED);
    }

    @Test
    void revokeFailsWhenTheInvitationIsAlreadyRevoked() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, SENT_AT);
        invitation.revoke();

        assertThatThrownBy(invitation::revoke).isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void onlyPendingOrAcceptedInvitationsCountAsOpen() {
        FamilyInvitation pending = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL);
        FamilyInvitation expired = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL, LocalDateTime.now().minusDays(8));
        FamilyInvitation revoked = FamilyInvitation.send(FARMER_ID, RELATIVE_EMAIL);
        revoked.revoke();

        assertThat(pending.isOpen()).isTrue();
        assertThat(expired.isOpen()).isFalse();
        assertThat(expired.getStatus()).isEqualTo(InvitationStatus.EXPIRED);
        assertThat(revoked.isOpen()).isFalse();
    }

    @Test
    void anInvitationIsAddressedToTheEmailRegardlessOfCase() {
        FamilyInvitation invitation = FamilyInvitation.send(FARMER_ID, new EmailAddress("Hija@Example.com"));

        assertThat(invitation.isAddressedTo(RELATIVE_EMAIL)).isTrue();
        assertThat(invitation.isAddressedTo(new EmailAddress("otra@example.com"))).isFalse();
    }
}
