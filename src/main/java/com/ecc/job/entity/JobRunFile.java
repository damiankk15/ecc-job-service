package com.ecc.job.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A daily CSV exported from stooq.pl and uploaded with a run of a stooq file backfill: the quote history of one scope entry of the run (a
 * company, or a market for its main index).
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Entity
@Table(name = "job_run_file", uniqueConstraints = @UniqueConstraint(name = "uk_job_run_file_symbol", columnNames = { "run_id", "symbol" }))
public class JobRunFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private Long runId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String fileName;

    @Column(name = "first_session", nullable = false)
    private LocalDate firstSession;

    @Column(name = "last_session", nullable = false)
    private LocalDate lastSession;

    @Column(nullable = false)
    private int sessions;

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(nullable = false)
    private String content;

    /**
     * No-arg constructor required by Hibernate; not for application use.
     */
    protected JobRunFile() {}

    /**
     * Creates a new, not yet persisted file of a run.
     *
     * @param runId the run the file was uploaded with
     * @param symbol the scope entry the file is for
     * @param fileName the name of the uploaded file
     * @param firstSession the first session of the file
     * @param lastSession the last session of the file
     * @param sessions how many sessions the file has
     * @param content the CSV text
     */
    public JobRunFile(Long runId, String symbol, String fileName, LocalDate firstSession, LocalDate lastSession, int sessions, String content) {
        this.runId = runId;
        this.symbol = symbol;
        this.fileName = fileName;
        this.firstSession = firstSession;
        this.lastSession = lastSession;
        this.sessions = sessions;
        this.content = content;
    }

    /** @return the file id, or {@code null} if not yet persisted */
    public Long getId() {
        return id;
    }

    /** @return the run the file was uploaded with */
    public Long getRunId() {
        return runId;
    }

    /** @return the scope entry the file is for */
    public String getSymbol() {
        return symbol;
    }

    /** @return the name of the uploaded file */
    public String getFileName() {
        return fileName;
    }

    /** @return the first session of the file */
    public LocalDate getFirstSession() {
        return firstSession;
    }

    /** @return the last session of the file */
    public LocalDate getLastSession() {
        return lastSession;
    }

    /** @return how many sessions the file has */
    public int getSessions() {
        return sessions;
    }

    /** @return the CSV text */
    public String getContent() {
        return content;
    }
}
