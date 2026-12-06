package com.ecc.job.service.schedule.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.support.Outcome;
import java.time.Instant;
import java.time.zone.ZoneRulesException;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record NextTestCase(
    // input
    String expression,
    String timeZone,
    Instant after,
    // expected results
    Outcome<Instant> expectedNext
) {
    private static final String WEEKDAYS_EXPRESSION_V = "30 17 * * 1-5";
    private static final String WARSAW_V = "Europe/Warsaw";
    private static final String UNKNOWN_ZONE_R = "Unknown time-zone ID: Mars/Olympus";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Unknown time zone", unknownTimeZoneTestCase()),

                // positive test cases
                argumentSet("Later the same weekday in winter time", sameDayWinterTestCase()),
                argumentSet("Friday evening to Monday", fridayToMondayTestCase()),
                argumentSet("Exactly at an occurrence", atOccurrenceTestCase()),
                argumentSet("Summer time", summerTimeTestCase()),
                argumentSet("UTC", utcTestCase())
            );
        }
    }

    private static NextTestCase unknownTimeZoneTestCase() {
        return NextTestCase.builder()
            .expression(WEEKDAYS_EXPRESSION_V)
            .timeZone("Mars/Olympus")
            .after(Instant.parse("2026-12-04T10:00:00Z"))
            .expectedNext(thrown(ZoneRulesException.class, UNKNOWN_ZONE_R))
            .build();
    }

    private static NextTestCase sameDayWinterTestCase() {
        return NextTestCase.builder()
            .expression(WEEKDAYS_EXPRESSION_V)
            .timeZone(WARSAW_V)
            .after(Instant.parse("2026-12-04T10:00:00Z"))
            .expectedNext(returned(Instant.parse("2026-12-04T16:30:00Z")))
            .build();
    }

    private static NextTestCase fridayToMondayTestCase() {
        return NextTestCase.builder()
            .expression(WEEKDAYS_EXPRESSION_V)
            .timeZone(WARSAW_V)
            .after(Instant.parse("2026-12-04T17:00:00Z"))
            .expectedNext(returned(Instant.parse("2026-12-07T16:30:00Z")))
            .build();
    }

    private static NextTestCase atOccurrenceTestCase() {
        return NextTestCase.builder()
            .expression(WEEKDAYS_EXPRESSION_V)
            .timeZone(WARSAW_V)
            .after(Instant.parse("2026-12-04T16:30:00Z"))
            .expectedNext(returned(Instant.parse("2026-12-07T16:30:00Z")))
            .build();
    }

    private static NextTestCase summerTimeTestCase() {
        return NextTestCase.builder()
            .expression("0 8 * * *")
            .timeZone(WARSAW_V)
            .after(Instant.parse("2026-07-01T00:00:00Z"))
            .expectedNext(returned(Instant.parse("2026-07-01T06:00:00Z")))
            .build();
    }

    private static NextTestCase utcTestCase() {
        return NextTestCase.builder()
            .expression("0 8 * * *")
            .timeZone("UTC")
            .after(Instant.parse("2026-07-01T00:00:00Z"))
            .expectedNext(returned(Instant.parse("2026-07-01T08:00:00Z")))
            .build();
    }
}
