package com.propertyrenewal.manager.service;

public interface CodeSequenceService {

    /** Next readable code for an organization, e.g. prefix "CL" gives CL-0001, CL-0002, ... */
    String nextCode(Long organizationId, String sequenceName, String prefix);
}
