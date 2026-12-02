package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Identifiable;

import java.util.List;
import java.util.Optional;

/**
 * The generic data-access contract every entity DAO implements.
 *
 * <p>The same shape as the {@code Repository<T>} of Project 1, but with the file-oriented
 * {@code load()} / {@code persist()} pair removed: a database is always "open", so a change
 * is written by {@link #save(Object)} at the moment it happens instead of being flushed
 * later. Keeping the generic contract means the services did not have to change when the
 * storage moved from CSV to Derby - only the implementations did.</p>
 *
 * @param <T> the entity type handled by this DAO
 */
public interface Dao<T extends Identifiable> {

    /**
     * Inserts the entity, or updates the existing row with the same identifier.
     *
     * @param entity the entity to store
     */
    void save(T entity);

    /**
     * @param id the identifier
     * @return the entity, if a row with that identifier exists
     */
    Optional<T> findById(String id);

    /**
     * @return every entity, in the order the DAO defines for that entity
     */
    List<T> findAll();

    /**
     * @return how many rows the table holds
     */
    int count();

    /**
     * @param id the identifier of the row to delete
     * @return {@code true} when a row was removed
     */
    boolean deleteById(String id);
}
