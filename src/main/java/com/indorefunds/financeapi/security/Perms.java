package com.indorefunds.financeapi.security;

/** SpEL expressions shared by @PreAuthorize annotations. */
public final class Perms {
    public static final String STAFF_OR_ADMIN = "hasAnyRole('ADMIN','STAFF')";
    public static final String ADMIN = "hasRole('ADMIN')";
    /** Staff/admin can see anyone; a USER can only see the customer record linked to their own account. */
    public static final String STAFF_OR_OWNER = "hasAnyRole('ADMIN','STAFF') or @access.isOwner(#id, authentication)";

    private Perms() {}
}
