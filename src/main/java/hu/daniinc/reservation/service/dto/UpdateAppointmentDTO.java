package hu.daniinc.reservation.service.dto;

import hu.daniinc.reservation.domain.enumeration.AppointmentStatus;
import java.time.Instant;
import java.time.Instant;

public class UpdateAppointmentDTO {

    private Long id;
    private Instant startDate;
    private Instant endDate;
    private String note;
    private Long guestId;
    private Long offeringId;
    private Long businessEmployeeId;
    private AppointmentStatus status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getStartDate() {
        return startDate;
    }

    public void setStartDate(Instant startDate) {
        this.startDate = startDate;
    }

    public Instant getEndDate() {
        return endDate;
    }

    public void setEndDate(Instant endDate) {
        this.endDate = endDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getGuestId() {
        return guestId;
    }

    public void setGuestId(Long guestId) {
        this.guestId = guestId;
    }

    public Long getOfferingId() {
        return offeringId;
    }

    public void setOfferingId(Long offeringId) {
        this.offeringId = offeringId;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public Long getBusinessEmployeeId() {
        return businessEmployeeId;
    }

    public void setBusinessEmployeeId(Long businessEmployeeId) {
        this.businessEmployeeId = businessEmployeeId;
    }
}
