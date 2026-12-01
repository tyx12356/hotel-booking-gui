package com.cjlu.hotel.model;

/**
 * Contract for every domain object that carries a stable business identifier.
 *
 * <p>Having a single interface for identity lets the persistence layer
 * ({@code Repository<T extends Identifiable>}) be written once, generically,
 * instead of once per entity type (Dependency Inversion + DRY).</p>
 */
public interface Identifiable {

    /**
     * @return the immutable business identifier of this entity (never {@code null}).
     */
    String getId();
}
