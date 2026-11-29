package com.osoterra.ososense.farmmanagement.domain.gateways;

import java.util.List;

/**
 * Tells which farmers share their plots with a user through an accepted family invitation,
 * which grants that user read-only access to all of those farmers' farms and plots, never
 * write access. Implemented by an anti-corruption layer client into IAM.
 */
public interface FamilyAccessLookup {

    boolean isFamilyMember(Long userId, Long farmerId);

    List<Long> findFarmersSharingWith(Long userId);
}
