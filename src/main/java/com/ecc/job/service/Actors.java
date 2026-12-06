package com.ecc.job.service;

/**
 * Who creates, changes and starts jobs and runs, as recorded in {@code createdBy}, {@code modUser} and {@code triggeredBy}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class Actors {

    /**
     * The user of every request until the gateway passes the signed-in user on.
     */
    public static final String USER = "mock-user";

    /**
     * The starter of the runs the schedule queues.
     */
    public static final String SCHEDULER = "scheduler";

    private Actors() {}
}
