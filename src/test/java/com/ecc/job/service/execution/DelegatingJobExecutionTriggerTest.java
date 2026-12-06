package com.ecc.job.service.execution;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;
import com.ecc.job.service.execution.testcase.DelegateTestCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DelegatingJobExecutionTriggerTest {

    @Mock
    private JobTypeExecutionHandlerFactory handlerFactory;

    @Mock
    private JobTypeExecutionHandler handler;

    @InjectMocks
    private DelegatingJobExecutionTrigger trigger;

    @DisplayName("[trigger] -> Should hand the run to the handler of its job type")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(DelegateTestCase.ArgumentsProvider.class)
    void shouldTriggerRunWithHandlerOfItsType(DelegateTestCase testCase) {
        // given
        when(handlerFactory.forType(testCase.run().getJobType())).thenReturn(handler);

        // when
        trigger.trigger(testCase.run());

        // then
        verify(handler, times(1)).trigger(testCase.run());
    }

    @DisplayName("[cancel] -> Should tell the handler of its job type that the run was cancelled")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(DelegateTestCase.ArgumentsProvider.class)
    void shouldCancelRunWithHandlerOfItsType(DelegateTestCase testCase) {
        // given
        when(handlerFactory.forType(testCase.run().getJobType())).thenReturn(handler);

        // when
        trigger.cancel(testCase.run());

        // then
        verify(handler, times(1)).cancel(testCase.run());
    }
}
