package com.osoterra.ososense.iam.application.internal.commandservices;

import com.osoterra.ososense.iam.domain.model.AdvisoryLink;
import com.osoterra.ososense.iam.domain.model.EmailAddress;
import com.osoterra.ososense.iam.domain.model.UserAccount;
import com.osoterra.ososense.iam.domain.model.UserAccountId;
import com.osoterra.ososense.iam.domain.repositories.AdvisoryLinkRepository;
import com.osoterra.ososense.iam.domain.repositories.UserAccountRepository;
import com.osoterra.ososense.iam.domain.services.RequestAdvisoryLinkCommand;
import com.osoterra.ososense.iam.domain.services.RequestAdvisoryLinkCommandService;
import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RequestAdvisoryLinkCommandServiceImpl implements RequestAdvisoryLinkCommandService {

    private final AdvisoryLinkRepository advisoryLinkRepository;
    private final UserAccountRepository userAccountRepository;

    RequestAdvisoryLinkCommandServiceImpl(
            AdvisoryLinkRepository advisoryLinkRepository, UserAccountRepository userAccountRepository) {
        this.advisoryLinkRepository = advisoryLinkRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public AdvisoryLink handle(RequestAdvisoryLinkCommand command) {
        UserAccountId advisorId = new UserAccountId(command.advisorId());

        UserAccount advisor = userAccountRepository
                .findById(advisorId)
                .orElseThrow(() -> new EntityNotFoundException("error.account.not-found", advisorId));
        UserAccount farmer = findFarmer(command);
        UserAccountId farmerId = farmer.getId();

        if (!advisor.isAdvisor()) {
            throw new BusinessRuleViolationException("error.advisory-link.advisor-only");
        }
        if (farmer.isAdvisor()) {
            throw new BusinessRuleViolationException("error.advisory-link.farmer-target");
        }

        boolean alreadyLinked = advisoryLinkRepository.findOpenByParticipant(advisorId).stream()
                .anyMatch(link -> link.getFarmerId().equals(farmerId));
        if (alreadyLinked) {
            throw new BusinessRuleViolationException("error.advisory-link.duplicate");
        }
        return advisoryLinkRepository.save(AdvisoryLink.request(advisorId, farmerId));
    }

    private UserAccount findFarmer(RequestAdvisoryLinkCommand command) {
        if (command.farmerId() != null) {
            return userAccountRepository
                    .findById(new UserAccountId(command.farmerId()))
                    .orElseThrow(() -> new EntityNotFoundException("error.account.not-found", command.farmerId()));
        }
        EmailAddress email = new EmailAddress(command.farmerEmail().trim());
        return userAccountRepository
                .findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("error.account.email-not-found", email.value()));
    }
}
