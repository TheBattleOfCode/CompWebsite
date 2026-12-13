package com.comp.web.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerMatcherTest {

    @Test
    void ignoresSurroundingWhitespaceAndLineEndings() {
        assertThat(AnswerMatcher.matches("  42 \r\n", "42")).isTrue();
        assertThat(AnswerMatcher.matches("a  \r\nb\r\n\r\n", "a\nb")).isTrue();
    }

    @Test
    void comparesSingleNumbersByValue() {
        assertThat(AnswerMatcher.matches("20.0", "20")).isTrue();
        assertThat(AnswerMatcher.matches("2e1", "20")).isTrue();
        assertThat(AnswerMatcher.matches("20.5", "20")).isFalse();
    }

    @Test
    void keepsInnerWhitespaceAndCase() {
        assertThat(AnswerMatcher.matches("a b", "a  b")).isFalse();
        assertThat(AnswerMatcher.matches("Paris", "paris")).isFalse();
    }

    @Test
    void nullNeverMatches() {
        assertThat(AnswerMatcher.matches(null, "1")).isFalse();
        assertThat(AnswerMatcher.matches("1", null)).isFalse();
    }
}
