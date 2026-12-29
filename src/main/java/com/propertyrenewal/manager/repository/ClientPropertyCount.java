package com.propertyrenewal.manager.repository;

/** Projection: number of properties owned by one client. */
public interface ClientPropertyCount {

    Long getClientId();

    Long getTotal();
}
