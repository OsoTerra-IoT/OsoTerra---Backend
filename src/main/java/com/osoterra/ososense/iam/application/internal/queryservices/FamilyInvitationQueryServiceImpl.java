package com.osoterra.ososense.iam.application.internal.queryservices;

import com.osoterra.ososense.iam.domain.model.FamilyInvitation;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.repositories.FamilyInvitationRepository;
import com.osoterra.ososense.iam.domain.repositories.UserAccountRepository;
import com.osoterra.ososense.iam.domain.services.FamilyInvitationQueryService;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
class FamilyInvitationQueryServiceImpl implements FamilyInvitationQueryService {

    private final FamilyInvitationRepository familyInvitationRepository;
    private final UserAccountRepository userAccountRepository;

    FamilyInvitationQueryServiceImpl(
            FamilyInvitationRepository familyInvitationRepository, UserAccountRepository userAccountRepository) {
        this.familyInvitationRepository = familyInvitationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public List<FamilyInvitation> findInvitationsOf(UserAccountId userId) {
        Stream<FamilyInvitation> sent = familyInvitationRepository.findByFarmerId(userId).stream();
        Stream<FamilyInvitation> received = userAccountRepository.findById(userId).stream()
                .flatMap(account -> familyInvitationRepository.findByInviteeEmail(account.getEmail()).stream());

        Map<Long, FamilyInvitation> byId = new LinkedHashMap<>();
        Stream.concat(sent, received).forEach(invitation -> byId.putIfAbsent(invitation.getId().value(), invitation));
        return byId.values().stream()
                .sorted(Comparator.comparing(FamilyInvitation::getCreatedAt).reversed())
                .toList();
    }

    @Override
    public List<UserAccountId> findFarmersSharingWith(UserAccountId memberId) {
        return familyInvitationRepository.findAcceptedByMemberId(memberId).stream()
                .map(FamilyInvitation::getFarmerId)
                .distinct()
                .toList();
    }
}
