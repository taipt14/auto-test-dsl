package com.autotest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCase {

    private String name;
    private String description;

    @Builder.Default
    private List<TestStep> steps = Collections.emptyList();

    public int getTotalSteps() {
        return steps == null ? 0 : steps.size();
    }
}
