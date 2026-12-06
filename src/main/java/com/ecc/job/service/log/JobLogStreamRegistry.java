package com.ecc.job.service.log;

import com.ecc.job.entity.JobLog;
import com.ecc.job.entity.JobRun;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.model.JobLogModel;
import com.ecc.job.repository.JobLogRepository;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.service.RunTerminatedEvent;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.ObjectMapper;

/**
 * Tracks clients streaming a run's logs live and pushes new lines to them as they're recorded. JVM-local only — like {@code JobDispatchService}'s
 * dispatch lock, this doesn't survive across instances, which is fine for the current single-instance deployment.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
public class JobLogStreamRegistry {

    private static final Logger log = LoggerFactory.getLogger(JobLogStreamRegistry.class);
    private static final String LOG_EVENT = "log";
    private static final String COMPLETE_EVENT = "complete";
    private static final String HEARTBEAT_COMMENT = "keepalive";
    private static final long STREAM_TIMEOUT_MS = Duration.ofHours(1).toMillis();

    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emittersByRunId = new ConcurrentHashMap<>();

    private final JobRunRepository jobRunRepository;
    private final JobLogRepository jobLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * Creates a new registry backed by the given repositories.
     *
     * @param jobRunRepository used to confirm a run exists, and to check whether it's already finished, when a client subscribes
     * @param jobLogRepository used to replay a run's log backlog when a client subscribes
     * @param objectMapper used to serialize each line to JSON before sending; {@link JobLogModel} extends {@code RepresentationModel}, which
     *     Spring's default message converters only know how to write as {@code hal+json}, not as a plain SSE data payload
     */
    public JobLogStreamRegistry(JobRunRepository jobRunRepository, JobLogRepository jobLogRepository, ObjectMapper objectMapper) {
        this.jobRunRepository = jobRunRepository;
        this.jobLogRepository = jobLogRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Opens a live log stream for {@code runId}: replays every existing log line, then either closes immediately (if the run has already reached a
     * terminal status) or stays open and receives new lines as they're recorded. The emitter is registered only after the backlog is sent, so a line
     * recorded concurrently is never missed — at the cost of, rarely, being delivered twice. The stream times out after one hour instead of the servlet
     * container's default async timeout (30 seconds on Tomcat); a client still watching then reconnects and gets the backlog replayed.
     *
     * @param runId the run to stream logs for
     * @return an emitter the caller returns directly from a controller method
     * @throws ResourceNotFoundException if no run with that id exists
     */
    public SseEmitter subscribe(long runId) {
        JobRun run = jobRunRepository.findById(runId).orElseThrow(() -> ResourceNotFoundException.forRun(runId));
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);

        for (JobLog jobLog : jobLogRepository.findByRunIdOrderByIdAsc(runId)) {
            send(emitter, jobLog);
        }

        if (!run.getRunStatus().isActive()) {
            complete(emitter);
        } else {
            register(runId, emitter);
        }

        return emitter;
    }

    /**
     * Pushes a newly-recorded log line to every client currently streaming its run's logs.
     *
     * @param event the event published when a line is recorded
     */
    @EventListener
    public void onJobLogCreated(JobLogCreatedEvent event) {
        JobLog jobLog = event.jobLog();

        for (SseEmitter emitter : emittersByRunId.getOrDefault(jobLog.getRunId(), new CopyOnWriteArrayList<>())) {
            send(emitter, jobLog);
        }
    }

    /**
     * Closes every open log stream for a run that just reached an end state.
     *
     * @param event the event published when a run terminates
     */
    @EventListener
    public void onRunTerminated(RunTerminatedEvent event) {
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRunId.remove(event.runId());

        if (emitters == null) {
            return;
        }

        for (SseEmitter emitter : emitters) {
            complete(emitter);
        }
    }

    /**
     * Sends a {@value #HEARTBEAT_COMMENT} comment to every open log stream every 15 seconds. SSE comments are ignored by clients, but they keep a
     * stream alive while a run records no lines: the frontend's {@code EventSource} drops a connection that stays silent for too long, as may proxies
     * in between. A send that fails because the client is gone is logged and swallowed, and the emitter is dropped by its error callback.
     */
    @Scheduled(fixedRate = 15, timeUnit = TimeUnit.SECONDS)
    public void sendHeartbeat() {
        for (CopyOnWriteArrayList<SseEmitter> emitters : emittersByRunId.values()) {
            for (SseEmitter emitter : emitters) {
                heartbeat(emitter);
            }
        }
    }

    /**
     * Registers {@code emitter} to receive live log lines for {@code runId}, and arranges for it to be dropped from the registry once it completes,
     * times out, or errors out — whichever happens first.
     *
     * @param runId the run the emitter is streaming logs for
     * @param emitter the emitter to register
     */
    private void register(long runId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRunId.computeIfAbsent(runId, key -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
    }

    /**
     * Serializes {@code jobLog} and sends it to {@code emitter} as a {@value #LOG_EVENT} event. If the send fails — most likely because the client
     * has already disconnected — the failure is logged and swallowed rather than propagated, since one dead client shouldn't affect any other.
     *
     * @param emitter the emitter to send to
     * @param jobLog the log line to send
     */
    private void send(SseEmitter emitter, JobLog jobLog) {
        try {
            String json = objectMapper.writeValueAsString(new JobLogModel(jobLog));
            emitter.send(SseEmitter.event().name(LOG_EVENT).data(json, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            log.debug("Dropping log stream client that failed to receive a line: {}", e.getMessage());
        }
    }

    /**
     * Sends {@code emitter} a {@value #HEARTBEAT_COMMENT} comment. If the send fails — most likely because the client has already disconnected — the
     * failure is logged and swallowed, like in {@link #send(SseEmitter, JobLog)}.
     *
     * @param emitter the emitter to send to
     */
    private void heartbeat(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().comment(HEARTBEAT_COMMENT));
        } catch (IOException | IllegalStateException e) {
            log.debug("Dropping log stream client that failed to receive a heartbeat: {}", e.getMessage());
        }
    }

    /**
     * Sends {@code emitter} a final {@value #COMPLETE_EVENT} event and closes it. Used both when a client subscribes to an already-finished run
     * (closing immediately after the backlog replay) and when a still-open stream's run reaches a terminal status.
     *
     * @param emitter the emitter to complete
     */
    private void complete(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().name(COMPLETE_EVENT));
        } catch (IOException | IllegalStateException e) {
            log.debug("Log stream client already gone before completion could be sent: {}", e.getMessage());
        }

        emitter.complete();
    }
}
