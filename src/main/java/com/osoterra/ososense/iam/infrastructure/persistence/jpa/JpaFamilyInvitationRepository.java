package com.osoterra.ososense.iam.infrastructure.persistence.jpa;

import com.osoterra.ososense.iam.domain.model.EmailAddress;
import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.FamilyInvitationId;
import com.osoterra.ososense.iam.domain.model.InvitationStatus;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.repositories.FamilyInvitationRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaFamilyInvitationRepository implements FamilyInvitationRepository {

    private final SpringDataFamilyInvitationJpaRepository springDataRepository;

    JpaFamilyInvitationRepository(SpringDataFamilyInvitationJpaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public FamilyInvitation save(FamilyInvitation invitation) {
        FamilyInvitationJpaEntity saved = springDataRepository.save(FamilyInvitationMapper.toEntity(invitation));
        return FamilyInvitationMapper.toDomain(saved);
    }

    @Override
    public Optional<FamilyInvitation> findById(FamilyInvitationId id) {
        return springDataRepository.findById(id.value()).map(FamilyInvitationMapper::toDomain);
    }

    @Override
    public List<FamilyInvitation> findByFarmerId(UserAccountId farmerId) {
        return springDataRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId.value()).stream()
                .map(FamilyInvitationMapper::toDomain)
                .toList();
    }

    @Override
    public List<FamilyInvitation> findByInviteeEmail(EmailAddress inviteeEmail) {
        return springDataRepository.findByInviteeEmailOrderByCreatedAtDesc(inviteeEmail.value()).stream()
                .map(FamilyInvitationMapper::toDomain)
                .toList();
    }

    @Override
    public List<FamilyInvitation> findAcceptedByMemberId(UserAccountId memberId) {
        return springDataRepository.findByMemberIdAndStatus(memberId.value(), InvitationStatus.ACCEPTED).stream()
                .map(FamilyInvitationMapper::toDomain)
                .toList();
    }
}
