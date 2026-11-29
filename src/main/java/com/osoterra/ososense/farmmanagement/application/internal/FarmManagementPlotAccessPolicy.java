package com.osoterra.ososense.farmmanagement.application.internal;

import com.osoterra.ososense.farmmanagement.domain.gateways.AdvisoryAccessLookup;
import com.osoterra.ososense.farmmanagement.domain.gateways.FamilyAccessLookup;
import com.osoterra.ososense.farmmanagement.domain.model.Device;
import com.osoterra.ososense.farmmanagement.domain.model.DeviceId;
import com.osoterra.ososense.farmmanagement.domain.model.Farm;
import com.osoterra.ososense.farmmanagement.domain.model.FarmId;
import com.osoterra.ososense.farmmanagement.domain.model.Plot;
import com.osoterra.ososense.farmmanagement.domain.model.PlotId;
import com.osoterra.ososense.farmmanagement.domain.services.FarmManagementQueryService;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import com.osoterra.ososense.shared.domain.exceptions.ForbiddenOperationException;
import com.osoterra.ososense.shared.domain.services.PlotAccessPolicy;
import org.springframework.stereotype.Component;

/**
 * Resolves access from the farm's owner, the owner's accepted advisory links and the owner's
 * accepted family invitations. Family members only ever pass read checks.
 */
@Component
class FarmManagementPlotAccessPolicy implements PlotAccessPolicy {

    private final FarmManagementQueryService farmManagementQueryService;
    private final AdvisoryAccessLookup advisoryAccessLookup;
    private final FamilyAccessLookup familyAccessLookup;

    FarmManagementPlotAccessPolicy(
            FarmManagementQueryService farmManagementQueryService,
            AdvisoryAccessLookup advisoryAccessLookup,
            FamilyAccessLookup familyAccessLookup) {
        this.farmManagementQueryService = farmManagementQueryService;
        this.advisoryAccessLookup = advisoryAccessLookup;
        this.familyAccessLookup = familyAccessLookup;
    }

    @Override
    public void checkFarmRead(Long userId, Long farmId) {
        Farm farm = farm(farmId);
        if (!canRead(userId, farm)) {
            throw new ForbiddenOperationException("error.farm.no-access", farmId);
        }
    }

    @Override
    public void checkFarmWrite(Long userId, Long farmId) {
        if (!farm(farmId).getOwnerId().equals(userId)) {
            throw new ForbiddenOperationException("error.farm.owner-only", farmId);
        }
    }

    @Override
    public void checkPlotRead(Long userId, Long plotId) {
        if (!canRead(userId, farm(plot(plotId).getFarmId().value()))) {
            throw new ForbiddenOperationException("error.plot.no-access", plotId);
        }
    }

    @Override
    public void checkPlotOperation(Long userId, Long plotId) {
        Farm farm = farm(plot(plotId).getFarmId().value());
        if (canOperate(userId, farm)) {
            return;
        }
        if (canRead(userId, farm)) {
            throw new ForbiddenOperationException("error.plot.read-only", plotId);
        }
        throw new ForbiddenOperationException("error.plot.no-access", plotId);
    }

    @Override
    public void checkPlotWrite(Long userId, Long plotId) {
        if (!farm(plot(plotId).getFarmId().value()).getOwnerId().equals(userId)) {
            throw new ForbiddenOperationException("error.plot.owner-only", plotId);
        }
    }

    @Override
    public void checkDeviceRead(Long userId, Long deviceId) {
        device(deviceId).getPlotId().ifPresent(plotId -> checkPlotRead(userId, plotId.value()));
    }

    @Override
    public void checkDeviceOperation(Long userId, Long deviceId) {
        device(deviceId).getPlotId().ifPresent(plotId -> checkPlotOperation(userId, plotId.value()));
    }

    private boolean canOperate(Long userId, Farm farm) {
        return farm.getOwnerId().equals(userId) || advisoryAccessLookup.isLinked(userId, farm.getOwnerId());
    }

    private boolean canRead(Long userId, Farm farm) {
        return canOperate(userId, farm) || familyAccessLookup.isFamilyMember(userId, farm.getOwnerId());
    }

    private Device device(Long deviceId) {
        return farmManagementQueryService
                .findDeviceById(new DeviceId(deviceId))
                .orElseThrow(() -> new EntityNotFoundException("error.device.not-found", deviceId));
    }

    private Farm farm(Long farmId) {
        return farmManagementQueryService
                .findFarmById(new FarmId(farmId))
                .orElseThrow(() -> new EntityNotFoundException("error.farm.not-found", farmId));
    }

    private Plot plot(Long plotId) {
        return farmManagementQueryService
                .findPlotById(new PlotId(plotId))
                .orElseThrow(() -> new EntityNotFoundException("error.plot.not-found", plotId));
    }
}
