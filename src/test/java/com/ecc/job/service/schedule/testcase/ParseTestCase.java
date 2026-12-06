package com.ecc.job.service.schedule.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.support.Outcome;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;
import org.springframework.scheduling.support.CronExpression;

@Builder
public record ParseTestCase(
    // input
    String expression,
    // expected results
    Outcome<CronExpression> expectedCronExpression
) {
    private static final String WEEKDAYS_EXPRESSION_V = "30 17 * * 1-5";
    private static final String NO_FIELDS_R = "expected 5 fields (minute hour day-of-month month day-of-week), got 0";
    private static final String FOUR_FIELDS_R = "expected 5 fields (minute hour day-of-month month day-of-week), got 4";
    private static final String SIX_FIELDS_R = "expected 5 fields (minute hour day-of-month month day-of-week), got 6";
    private static final String INVALID_MINUTE_R =
        "Invalid value for MinuteOfHour (valid values 0 - 59): 61 '61' in cron expression \"0 61 * * * *\"";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("No expression", noExpressionTestCase()),
                argumentSet("Blank expression", blankExpressionTestCase()),
                argumentSet("Four fields", fourFieldsTestCase()),
                argumentSet("Six fields with seconds", sixFieldsTestCase()),
                argumentSet("Minute out of range", invalidMinuteTestCase()),

                // positive test cases
                argumentSet("Weekdays after the close", weekdaysTestCase()),
                argumentSet("Fields separated by several spaces", extraSpacesTestCase()),
                argumentSet("Every minute", everyMinuteTestCase())
            );
        }
    }

    private static ParseTestCase noExpressionTestCase() {
        return ParseTestCase.builder().expression(null).expectedCronExpression(thrown(IllegalArgumentException.class, NO_FIELDS_R)).build();
    }

    private static ParseTestCase blankExpressionTestCase() {
        return ParseTestCase.builder().expression("   ").expectedCronExpression(thrown(IllegalArgumentException.class, NO_FIELDS_R)).build();
    }

    private static ParseTestCase fourFieldsTestCase() {
        return ParseTestCase.builder().expression("30 17 * *").expectedCronExpression(thrown(IllegalArgumentException.class, FOUR_FIELDS_R)).build();
    }

    private static ParseTestCase sixFieldsTestCase() {
        return ParseTestCase.builder()
            .expression("0 30 17 * * 1-5")
            .expectedCronExpression(thrown(IllegalArgumentException.class, SIX_FIELDS_R))
            .build();
    }

    private static ParseTestCase invalidMinuteTestCase() {
        return ParseTestCase.builder()
            .expression("61 * * * *")
            .expectedCronExpression(thrown(IllegalArgumentException.class, INVALID_MINUTE_R))
            .build();
    }

    private static ParseTestCase weekdaysTestCase() {
        return ParseTestCase.builder()
            .expression(WEEKDAYS_EXPRESSION_V)
            .expectedCronExpression(returned(CronExpression.parse("0 30 17 * * 1-5")))
            .build();
    }

    private static ParseTestCase extraSpacesTestCase() {
        return ParseTestCase.builder()
            .expression("  30   17 * *  1-5 ")
            .expectedCronExpression(returned(CronExpression.parse("0 30 17 * * 1-5")))
            .build();
    }

    private static ParseTestCase everyMinuteTestCase() {
        return ParseTestCase.builder()
            .expression("* * * * *")
            .expectedCronExpression(returned(CronExpression.parse("0 * * * * *")))
            .build();
    }
}
