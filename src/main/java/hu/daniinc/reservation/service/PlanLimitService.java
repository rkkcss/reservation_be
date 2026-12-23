package hu.daniinc.reservation.service;

public interface PlanLimitService {
    boolean hasSmsReminders(Long businessId);
    boolean canAddProvider(Long businessId);
}
