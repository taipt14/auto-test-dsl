package com.autotest.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class TestCaseResultTest {

    @Test
    void isSuccess_whenAllPass_returnsTrue() {
        TestCaseResult r = buildResult(pass(1), pass(2), pass(3));
        assertThat(r.isSuccess()).isTrue();
        assertThat(r.getPassRate()).isEqualTo(100.0);
    }

    @Test
    void isSuccess_whenAnyFail_returnsFalse() {
        TestCaseResult r = buildResult(pass(1), fail(2), pass(3));
        assertThat(r.isSuccess()).isFalse();
    }

    @Test
    void getPassRate_mixedSteps_calculatesCorrectly() {
        // 2 pass, 1 fail, 1 skip → 4 total, pass rate = 50%
        TestCaseResult r = buildResult(pass(1), pass(2), fail(3), skip(4));
        assertThat(r.getPassRate()).isEqualTo(50.0);
        assertThat(r.getPassedSteps()).isEqualTo(2);
        assertThat(r.getFailedSteps()).isEqualTo(1);
        assertThat(r.getSkippedSteps()).isEqualTo(1);
        assertThat(r.getTotalSteps()).isEqualTo(4);
    }

    @Test
    void getPassRate_noSteps_returnsZero() {
        TestCaseResult r = TestCaseResult.builder().testCaseName("empty").build();
        assertThat(r.getPassRate()).isEqualTo(0.0);
        assertThat(r.isSuccess()).isFalse();
    }

    private TestCaseResult buildResult(StepResult... steps) {
        return TestCaseResult.builder()
                .testCaseName("Test")
                .stepResults(List.of(steps))
                .build();
    }

    private StepResult pass(int n) {
        return StepResult.builder().stepNumber(n).action("A").status(StepStatus.PASS).build();
    }

    private StepResult fail(int n) {
        return StepResult.builder().stepNumber(n).action("A").status(StepStatus.FAIL).build();
    }

    private StepResult skip(int n) {
        return StepResult.builder().stepNumber(n).action("A").status(StepStatus.SKIP).build();
    }
}
