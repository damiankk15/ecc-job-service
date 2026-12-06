package com.ecc.job.service.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;
import com.ecc.job.service.execution.testcase.ForTypeTestCase;
import com.ecc.job.service.execution.testcase.JobTypeExecutionHandlerFactoryTestCase;
import com.ecc.job.service.execution.testcase.RecordingHandler;
import com.ecc.job.service.log.JobLogService;
import com.ecc.job.support.Outcome;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class JobTypeExecutionHandlerFactoryTest {

    @Mock
    private JobLogService jobLogService;

    @Mock
    private ApplicationEventPublisher events;

    @DisplayName(
        "[JobTypeExecutionHandlerFactory] -> Should map every job type to its handler or to a no-worker handler, or reject two handlers of one type"
    )
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(JobTypeExecutionHandlerFactoryTestCase.ArgumentsProvider.class)
    void shouldMapJobTypesToHandlers(JobTypeExecutionHandlerFactoryTestCase testCase) {
        // given

        // when
        Outcome<Map<JobType, String>> handlers = Outcome.of(() ->
            describe(new JobTypeExecutionHandlerFactory(testCase.handlers(), jobLogService, events))
        );

        // then
        assertEquals(testCase.expectedHandlers(), handlers);
    }

    @DisplayName("[forType] -> Should return the registered handler of a job type, or a no-worker handler for a type without one")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(ForTypeTestCase.ArgumentsProvider.class)
    void shouldReturnHandlerOfJobType(ForTypeTestCase testCase) {
        // given
        JobTypeExecutionHandlerFactory factory = new JobTypeExecutionHandlerFactory(
            List.of(new RecordingHandler(JobType.COMPANY_LIST_UPDATE)),
            jobLogService,
            events
        );

        // when
        JobTypeExecutionHandler handler = factory.forType(testCase.jobType());

        // then
        assertEquals(testCase.expectedHandler(), describe(handler));
    }

    private static Map<JobType, String> describe(JobTypeExecutionHandlerFactory factory) {
        Map<JobType, String> handlers = new LinkedHashMap<>();
        Arrays.stream(JobType.values()).forEach(jobType -> handlers.put(jobType, describe(factory.forType(jobType))));

        return handlers;
    }

    private static String describe(JobTypeExecutionHandler handler) {
        return handler.getClass().getSimpleName() + ":" + handler.supports();
    }
}
