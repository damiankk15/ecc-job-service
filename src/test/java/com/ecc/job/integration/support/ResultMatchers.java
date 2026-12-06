package com.ecc.job.integration.support;

import org.springframework.test.web.servlet.ResultMatcher;

public final class ResultMatchers {

    private ResultMatchers() {}

    public static ResultMatcher matchAll(ResultMatcher... matchers) {
        return result -> {
            for (ResultMatcher matcher : matchers) {
                matcher.match(result);
            }
        };
    }
}
