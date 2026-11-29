package com.osoterra.ososense.farmmanagement.interfaces.rest.controllers;

import com.osoterra.ososense.farmmanagement.domain.gateways.FamilyAccessLookup;
import com.osoterra.ososense.farmmanagement.domain.services.FarmManagementQueryService;
import com.osoterra.ososense.farmmanagement.interfaces.rest.resources.PlotResource;
import com.osoterra.ososense.farmmanagement.interfaces.rest.resources.PlotResourceAssembler;
import com.osoterra.ososense.shared.interfaces.rest.CurrentUserId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * US14: the plots that farmers share with the caller through an accepted family invitation,
 * in the same shape as the plot endpoints. The caller reads them, their readings and alerts
 * with the usual endpoints, but cannot change anything.
 */
@RestController
@RequestMapping("/api/v1/shared-plots")
class SharedPlotController {

    private final FamilyAccessLookup familyAccessLookup;
    private final FarmManagementQueryService farmManagementQueryService;
    private final PlotResourceAssembler plotResourceAssembler;

    SharedPlotController(
            FamilyAccessLookup familyAccessLookup,
            FarmManagementQueryService farmManagementQueryService,
            PlotResourceAssembler plotResourceAssembler) {
        this.familyAccessLookup = familyAccessLookup;
        this.farmManagementQueryService = farmManagementQueryService;
        this.plotResourceAssembler = plotResourceAssembler;
    }

    @GetMapping
    List<PlotResource> sharedWithMe(@CurrentUserId Long userId) {
        return familyAccessLookup.findFarmersSharingWith(userId).stream()
                .flatMap(farmerId -> farmManagementQueryService.findFarmsByOwnerId(farmerId).stream())
                .flatMap(farm -> farmManagementQueryService.findPlotsByFarmId(farm.getId()).stream())
                .map(plotResourceAssembler::toResource)
                .toList();
    }
}
