package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.Dao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.model.Identifiable;

/**
 * Base class of the entity DAOs: the generic {@link Dao} contract plus the connection
 * plumbing inherited from {@link JdbcSupport}.
 *
 * @param <T> the entity type handled by the DAO
 */
abstract class AbstractJdbcDao<T extends Identifiable> extends JdbcSupport implements Dao<T> {

    protected AbstractJdbcDao(ConnectionSource connections) {
        super(connections);
    }
}
