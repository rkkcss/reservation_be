package hu.daniinc.reservation.domain;

import hu.daniinc.reservation.domain.enumeration.SubscriptionStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    Plan plan;

    @Column(unique = true)
    String stripeSubscriptionId; // FREE sornál null

    @Enumerated(EnumType.STRING)
    SubscriptionStatus status;

    Instant currentPeriodEnd;
    boolean cancelAtPeriodEnd;

    @Column(name = "created_date", updatable = false)
    Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public String getStripeSubscriptionId() {
        return stripeSubscriptionId;
    }

    public void setStripeSubscriptionId(String stripeSubscriptionId) {
        this.stripeSubscriptionId = stripeSubscriptionId;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }

    public void setCurrentPeriodEnd(Instant currentPeriodEnd) {
        this.currentPeriodEnd = currentPeriodEnd;
    }

    public boolean isCancelAtPeriodEnd() {
        return cancelAtPeriodEnd;
    }

    public void setCancelAtPeriodEnd(boolean cancelAtPeriodEnd) {
        this.cancelAtPeriodEnd = cancelAtPeriodEnd;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Subscription that)) return false;
        return (
            cancelAtPeriodEnd == that.cancelAtPeriodEnd &&
            Objects.equals(id, that.id) &&
            Objects.equals(business, that.business) &&
            Objects.equals(plan, that.plan) &&
            Objects.equals(stripeSubscriptionId, that.stripeSubscriptionId) &&
            status == that.status &&
            Objects.equals(currentPeriodEnd, that.currentPeriodEnd) &&
            Objects.equals(createdAt, that.createdAt)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, business, plan, stripeSubscriptionId, status, currentPeriodEnd, cancelAtPeriodEnd, createdAt);
    }
}
