package org.eclipse.cargotracker.application;

import jakarta.ejb.ApplicationException;
import org.eclipse.cargotracker.domain.model.cargo.TrackingId;

@ApplicationException(rollback = true)
public class CargoNotFoundException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public CargoNotFoundException(TrackingId trackingId) {
    super("Cargo " + trackingId + " does not exist.");
  }
}
