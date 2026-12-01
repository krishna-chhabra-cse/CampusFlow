package com.campus.model;

/**
 * Interface representing entities or workflows requiring multi-tier approvals.
 * Demonstrates Topic 4: Interfaces and Polymorphism.
 */
public interface Approvable {

    boolean requiresApproval();

    Role getRequiredApproverRole();

    int getSlaHours();

    boolean requiresHodEscalation();
}
