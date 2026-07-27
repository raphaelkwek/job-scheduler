package com.raphaelkwek.jobscheduler.worker.handler;

import com.raphaelkwek.jobscheduler.common.handler.JobHandler;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobHandlerRegistryTest {

    private static class StubHandler implements JobHandler {
        @Override
        public String jobType() {
            return "stub";
        }

        @Override
        public String execute(String payload) {
            return payload;
        }
    }

    private static class DuplicateStubHandler implements JobHandler {
        @Override
        public String jobType() {
            return "stub";
        }

        @Override
        public String execute(String payload) {
            return payload;
        }
    }

    @Test
    void findsRegisteredHandlerByType() {
        JobHandlerRegistry registry = new JobHandlerRegistry(List.of(new StubHandler()));

        JobHandler handler = registry.find("stub");

        assertThat(handler.jobType()).isEqualTo("stub");
    }

    @Test
    void throwsWhenHandlerTypeUnknown() {
        JobHandlerRegistry registry = new JobHandlerRegistry(List.of(new StubHandler()));

        assertThatThrownBy(() -> registry.find("unknown"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void throwsWhenTwoHandlersShareTheSameJobType() {
        assertThatThrownBy(() -> new JobHandlerRegistry(List.of(new StubHandler(), new DuplicateStubHandler())))
                .isInstanceOf(IllegalStateException.class);
    }
}
