package com.osoterra.ososense.iam.infrastructure.persistence.jpa;

import com.osoterra.ososense.iam.domain.model.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface SpringDataFamilyInvitationJpaRepository extends JpaRepository<FamilyInvitationJpaEntity, Long> {

    List<FamilyInvitationJpaEntity> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    List<FamilyInvitationJpaEntity> findByInviteeEmailOrderByCreatedAtDesc(String inviteeEmail);

    List<FamilyInvitationJpaEntity> findByMemberIdAndStatus(Long memberId, InvitationStatus status);
}
