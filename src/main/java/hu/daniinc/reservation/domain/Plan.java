package hu.daniinc.reservation.domain;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(unique = true, nullable = false)
    String code;

    String name;
    String stripePriceId;
    long priceInMinorUnits;
    String currency;
    int maxProviders;
    int maxAppointmentsPerMonth;
    boolean smsReminders;
    boolean active;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStripePriceId() {
        return stripePriceId;
    }

    public void setStripePriceId(String stripePriceId) {
        this.stripePriceId = stripePriceId;
    }

    public long getPriceInMinorUnits() {
        return priceInMinorUnits;
    }

    public void setPriceInMinorUnits(long priceInMinorUnits) {
        this.priceInMinorUnits = priceInMinorUnits;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getMaxProviders() {
        return maxProviders;
    }

    public void setMaxProviders(int maxProviders) {
        this.maxProviders = maxProviders;
    }

    public int getMaxAppointmentsPerMonth() {
        return maxAppointmentsPerMonth;
    }

    public void setMaxAppointmentsPerMonth(int maxAppointmentsPerMonth) {
        this.maxAppointmentsPerMonth = maxAppointmentsPerMonth;
    }

    public boolean isSmsReminders() {
        return smsReminders;
    }

    public void setSmsReminders(boolean smsReminders) {
        this.smsReminders = smsReminders;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Plan plan = (Plan) o;
        return (
            priceInMinorUnits == plan.priceInMinorUnits &&
            maxProviders == plan.maxProviders &&
            maxAppointmentsPerMonth == plan.maxAppointmentsPerMonth &&
            smsReminders == plan.smsReminders &&
            active == plan.active &&
            Objects.equals(id, plan.id) &&
            Objects.equals(code, plan.code) &&
            Objects.equals(name, plan.name) &&
            Objects.equals(stripePriceId, plan.stripePriceId) &&
            Objects.equals(currency, plan.currency)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            code,
            name,
            stripePriceId,
            priceInMinorUnits,
            currency,
            maxProviders,
            maxAppointmentsPerMonth,
            smsReminders,
            active
        );
    }
}
