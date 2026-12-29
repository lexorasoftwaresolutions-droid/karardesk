package com.propertyrenewal.manager.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionMessagesTest {

    @Test
    void eachExceptionKeepsItsMessage() {
        assertThat(new ResourceNotFoundException("a").getMessage()).isEqualTo("a");
        assertThat(new DuplicateResourceException("b").getMessage()).isEqualTo("b");
        assertThat(new BusinessRuleException("c").getMessage()).isEqualTo("c");
    }
}
