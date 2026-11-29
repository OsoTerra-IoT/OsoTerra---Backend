package com.osoterra.ososense.shared.domain.services;

/**
 * Who may see and change a farm's data, at three levels:
 * <ul>
 *   <li><b>read</b>: the farmer, an advisor with an accepted advisory link to the farmer, and a
 *   family member with an accepted family invitation from the farmer;</li>
 *   <li><b>operation</b> (acting on the farm's data: acknowledging alerts, registering
 *   corrective actions, calibrating, computing trends, generating reports): the farmer and a
 *   linked advisor, never a family member, whose access is read-only;</li>
 *   <li><b>write</b> (changing the farm's structure: farms, plots, devices): the farmer only.</li>
 * </ul>
 * Every check throws {@code ForbiddenOperationException} (403) when the user has no access and
 * {@code EntityNotFoundException} (404) when the resource does not exist.
 *
 * <p>Implemented by Farm Management, which owns farms, plots and devices; the other bounded
 * contexts depend only on this interface.
 */
public interface PlotAccessPolicy {

    void checkFarmRead(Long userId, Long farmId);

    void checkFarmWrite(Long userId, Long farmId);

    void checkPlotRead(Long userId, Long plotId);

    /** The farmer or a linked advisor may act on the plot's data; a family member may not. */
    void checkPlotOperation(Long userId, Long plotId);

    void checkPlotWrite(Long userId, Long plotId);

    /** A device not yet attached to a plot holds no farm data, so any signed-in user may see it. */
    void checkDeviceRead(Long userId, Long deviceId);

    /** Like {@link #checkDeviceRead}, but checks {@link #checkPlotOperation} on the device's plot. */
    void checkDeviceOperation(Long userId, Long deviceId);
}
