package org.eclipse.cargotracker.domain.model.handling;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import org.eclipse.cargotracker.domain.model.cargo.Cargo;
import org.eclipse.cargotracker.domain.model.cargo.Delivery;
import org.eclipse.cargotracker.domain.model.cargo.HandlingActivity;
import org.eclipse.cargotracker.domain.model.cargo.Itinerary;
import org.eclipse.cargotracker.domain.model.cargo.Leg;
import org.eclipse.cargotracker.domain.model.cargo.TrackingId;
import org.eclipse.cargotracker.domain.model.cargo.TransportStatus;
import org.eclipse.cargotracker.domain.model.location.Location;
import org.eclipse.cargotracker.domain.model.voyage.Voyage;

/**
 * A HandlingEvent is used to register the event when, for instance, a cargo is unloaded from a
 * carrier at a some location at a given time.
 *
 * <p>The HandlingEvent's are sent from different Incident Logging Applications some time after the
 * event occurred and contain information about the null {@link TrackingId}, {@link Location}, time
 * stamp of the completion of the event, and possibly, if applicable a {@link Voyage}.
 *
 * <p>This class is the only member, and consequently the root, of the HandlingEvent aggregate.
 *
 * <p>HandlingEvent's could contain information about a {@link Voyage} and if so, the event type
 * must be either {@link Type#LOAD} or {@link Type#UNLOAD}.
 *
 * <p>All other events must be of {@link Type#RECEIVE}, {@link Type#CLAIM} or {@link Type#CUSTOMS}.
 */
@Entity
@NamedQuery(
    name = "HandlingEvent.findByTrackingId",
    query = "Select e from HandlingEvent e where e.cargo.trackingId = :trackingId")
public class HandlingEvent implements Serializable {

  private static final long serialVersionUID = 1L;

  @Id @GeneratedValue private Long id;

  @Enumerated(EnumType.STRING)
  @NotNull
  private Type type;

  @ManyToOne
  @JoinColumn(name = "voyage_id")
  private Voyage voyage;

  @ManyToOne
  @JoinColumn(name = "location_id")
  @NotNull
  private Location location;

  @NotNull
  @Column(name = "completionTime")
  private LocalDateTime completionTime;

  @NotNull
  @Column(name = "registration")
  private LocalDateTime registrationTime;

  @ManyToOne
  @JoinColumn(name = "cargo_id")
  @NotNull
  private Cargo cargo;

  @Transient private String summary;

  public HandlingEvent() {
    // Nothing to initialize.
  }

  /**
   * @param cargo The cargo
   * @param completionTime completion time, the reported time that the event actually happened (e.g.
   *     the receive took place).
   * @param registrationTime registration time, the time the message is received
   * @param type type of event
   * @param location where the event took place
   * @param voyage the voyage
   */
  public HandlingEvent(
      Cargo cargo,
      LocalDateTime completionTime,
      LocalDateTime registrationTime,
      Type type,
      Location location,
      Voyage voyage) {
    Objects.requireNonNull(cargo, "Cargo is required");
    Objects.requireNonNull(completionTime, "Completion time is required");
    Objects.requireNonNull(registrationTime, "Registration time is required");
    Objects.requireNonNull(type, "Handling event type is required");
    Objects.requireNonNull(location, "Location is required");
    Objects.requireNonNull(voyage, "Voyage is required");

    if (type.prohibitsVoyage()) {
      throw new IllegalArgumentException("Voyage is not allowed with event type " + type);
    }

    this.voyage = voyage;

    // This is a workaround to a Hibernate issue. when the `LocalDateTime` field is persisted into
    // the DB, and retrieved from the DB, the values are different by nanoseconds.
    this.completionTime = completionTime.truncatedTo(ChronoUnit.SECONDS);
    this.registrationTime = registrationTime.truncatedTo(ChronoUnit.SECONDS);
    this.type = type;
    this.location = location;
    this.cargo = cargo;
  }

  /**
   * @param cargo cargo
   * @param completionTime completion time, the reported time that the event actually happened (e.g.
   *     the receive took place).
   * @param registrationTime registration time, the time the message is received
   * @param type type of event
   * @param location where the event took place
   */
  public HandlingEvent(
      Cargo cargo,
      LocalDateTime completionTime,
      LocalDateTime registrationTime,
      Type type,
      Location location) {
    Objects.requireNonNull(cargo, "Cargo is required");
    Objects.requireNonNull(completionTime, "Completion time is required");
    Objects.requireNonNull(registrationTime, "Registration time is required");
    Objects.requireNonNull(type, "Handling event type is required");
    Objects.requireNonNull(location, "Location is required");

    if (type.requiresVoyage()) {
      throw new IllegalArgumentException("Voyage is required for event type " + type);
    }

    // This is a workaround to a Hibernate issue. when the `LocalDateTime` field is persisted into
    // the DB, and retrieved from the DB, the values are different by nanoseconds.
    this.completionTime = completionTime.truncatedTo(ChronoUnit.SECONDS);
    this.registrationTime = registrationTime.truncatedTo(ChronoUnit.SECONDS);
    this.type = type;
    this.location = location;
    this.cargo = cargo;
    this.voyage = null;
  }

  public Type getType() {
    return this.type;
  }

  public Voyage getVoyage() {
    return this.voyage == null ? Voyage.NONE : this.voyage;
  }

  public LocalDateTime getCompletionTime() {
    return completionTime;
  }

  public LocalDateTime getRegistrationTime() {
    return registrationTime;
  }

  public Location getLocation() {
    return this.location;
  }

  public Cargo getCargo() {
    return this.cargo;
  }

  public String getSummary() {
    StringBuilder builder =
        new StringBuilder(location.getName())
            .append("\n")
            .append(completionTime)
            .append("\n")
            .append("Type: ")
            .append(type)
            .append("\n")
            .append("Reg.: ")
            .append(registrationTime)
            .append("\n");

    if (voyage != null) {
      builder.append("Voyage: ").append(voyage.getVoyageNumber());
    }

    return builder.toString();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o == null || !(o instanceof HandlingEvent)) {
      return false;
    }

    HandlingEvent event = (HandlingEvent) o;

    return sameEventAs(event);
  }

  private boolean sameEventAs(HandlingEvent other) {
    return other != null
        && Objects.equals(this.cargo, other.cargo)
        && Objects.equals(this.voyage, other.voyage)
        && Objects.equals(this.completionTime, other.completionTime)
        && Objects.equals(this.location, other.location)
        && Objects.equals(this.type, other.type);
  }

  @Override
  public int hashCode() {
    return Objects.hash(cargo, voyage, completionTime, location, type);
  }

  @Override
  public String toString() {
    StringBuilder builder =
        new StringBuilder("\n--- Handling event ---\n")
            .append("Cargo: ")
            .append(cargo.getTrackingId())
            .append("\n")
            .append("Type: ")
            .append(type)
            .append("\n")
            .append("Location: ")
            .append(location.getName())
            .append("\n")
            .append("Completed on: ")
            .append(completionTime)
            .append("\n")
            .append("Registered on: ")
            .append(registrationTime)
            .append("\n");

    if (voyage != null) {
      builder.append("Voyage: ").append(voyage.getVoyageNumber()).append("\n");
    }

    return builder.toString();
  }

  /**
   * Handling event type. Either requires or prohibits a carrier movement association, it's never
   * optional.
   */
  public enum Type {
    LOAD(true) {
      @Override
      public TransportStatus transportStatus() {
        return TransportStatus.ONBOARD_CARRIER;
      }

      @Override
      public boolean isExpectedBy(Itinerary itinerary, HandlingEvent event) {
        return itinerary.getLegs().stream()
            .anyMatch(
                leg ->
                    leg.getLoadLocation().equals(event.getLocation())
                        && leg.getVoyage().equals(event.getVoyage()));
      }

      @Override
      public HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary) {
        for (Leg leg : itinerary.getLegs()) {
          if (leg.getLoadLocation().sameIdentityAs(last.getLocation())) {
            return new HandlingActivity(UNLOAD, leg.getUnloadLocation(), leg.getVoyage());
          }
        }
        return Delivery.NO_ACTIVITY;
      }
    },
    UNLOAD(true) {
      @Override
      public TransportStatus transportStatus() {
        return TransportStatus.IN_PORT;
      }

      @Override
      public boolean isExpectedBy(Itinerary itinerary, HandlingEvent event) {
        return itinerary.getLegs().stream()
            .anyMatch(
                leg ->
                    leg.getUnloadLocation().equals(event.getLocation())
                        && leg.getVoyage().equals(event.getVoyage()));
      }

      @Override
      public HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary) {
        for (Iterator<Leg> it = itinerary.getLegs().iterator(); it.hasNext(); ) {
          Leg leg = it.next();
          if (leg.getUnloadLocation().sameIdentityAs(last.getLocation())) {
            if (it.hasNext()) {
              Leg next = it.next();
              return new HandlingActivity(LOAD, next.getLoadLocation(), next.getVoyage());
            }
            return new HandlingActivity(CLAIM, leg.getUnloadLocation());
          }
        }
        return Delivery.NO_ACTIVITY;
      }
    },
    RECEIVE(false) {
      @Override
      public TransportStatus transportStatus() {
        return TransportStatus.IN_PORT;
      }

      @Override
      public boolean isExpectedBy(Itinerary itinerary, HandlingEvent event) {
        return itinerary.getLegs().get(0).getLoadLocation().equals(event.getLocation());
      }

      @Override
      public HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary) {
        Leg first = itinerary.getLegs().get(0);
        return new HandlingActivity(LOAD, first.getLoadLocation(), first.getVoyage());
      }
    },
    CLAIM(false) {
      @Override
      public TransportStatus transportStatus() {
        return TransportStatus.CLAIMED;
      }

      @Override
      public boolean isExpectedBy(Itinerary itinerary, HandlingEvent event) {
        List<Leg> legs = itinerary.getLegs();
        return legs.get(legs.size() - 1).getUnloadLocation().equals(event.getLocation());
      }

      @Override
      public HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary) {
        return Delivery.NO_ACTIVITY;
      }
    },
    CUSTOMS(false) {
      @Override
      public TransportStatus transportStatus() {
        return TransportStatus.IN_PORT;
      }

      @Override
      public boolean isExpectedBy(Itinerary itinerary, HandlingEvent event) {
        return true;
      }

      @Override
      public HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary) {
        return Delivery.NO_ACTIVITY;
      }
    };

    private final boolean voyageRequired;

    private Type(boolean voyageRequired) {
      this.voyageRequired = voyageRequired;
    }

    public abstract TransportStatus transportStatus();

    public abstract boolean isExpectedBy(Itinerary itinerary, HandlingEvent event);

    public abstract HandlingActivity nextExpectedActivity(HandlingEvent last, Itinerary itinerary);

    public boolean requiresVoyage() {
      return voyageRequired;
    }

    public boolean prohibitsVoyage() {
      return !requiresVoyage();
    }

    public boolean sameValueAs(Type other) {
      return other != null && this.equals(other);
    }
  }
}
