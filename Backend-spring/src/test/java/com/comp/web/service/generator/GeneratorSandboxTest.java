package com.comp.web.service.generator;

import com.comp.web.service.generator.GeneratorSandbox.GeneratedChallenge;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeneratorSandboxTest {

    private final GeneratorSandbox sandbox = new GeneratorSandbox(1000, 5_000_000, 10_000);

    @Test
    void functionStyleGeneratorsReceiveTheInput() {
        GeneratedChallenge result = sandbox.generate(
                "function generateInput() { return 21; }",
                "function generateOutput(input) { return input * 2; }");

        assertThat(result.input()).isEqualTo("21");
        assertThat(result.output()).isEqualTo("42");
    }

    @Test
    void expressionStyleGeneratorsUseTheGlobalInput() {
        GeneratedChallenge result = sandbox.generate("[3, 4]", "input[0] + input[1]");

        assertThat(result.input()).isEqualTo("[3,4]");
        assertThat(result.output()).isEqualTo("7");
    }

    @Test
    void outputGeneratorAloneGivesAnEmptyInput() {
        GeneratedChallenge result = sandbox.generate(null, "'Paris'");

        assertThat(result.input()).isEmpty();
        assertThat(result.output()).isEqualTo("Paris");
    }

    @Test
    void randomInputsVaryButOutputsFollowThem() {
        String in = "function generateInput() { return Math.floor(Math.random() * 1e9); }";
        String out = "function generateOutput(n) { return n + 1; }";
        GeneratedChallenge a = sandbox.generate(in, out);

        assertThat(Long.parseLong(a.output())).isEqualTo(Long.parseLong(a.input()) + 1);
    }

    @Test
    void infiniteLoopsAreStopped() {
        assertThatThrownBy(() -> sandbox.generate(null, "while (true) {}"))
                .isInstanceOf(GeneratorException.class);
    }

    @Test
    void javaClassesAreNotReachable() {
        assertThatThrownBy(() -> sandbox.generate(null, "java.lang.System.exit(1)"))
                .isInstanceOf(GeneratorException.class);
        assertThatThrownBy(() -> sandbox.generate(null, "Packages.java.io.File"))
                .isInstanceOf(GeneratorException.class);
    }

    @Test
    void oversizedOutputIsRejected() {
        assertThatThrownBy(() -> sandbox.generate(null, "'x'.repeat(20000)"))
                .isInstanceOf(GeneratorException.class);
    }

    @Test
    void syntaxErrorsAreReportedToTheAuthor() {
        assertThatThrownBy(() -> sandbox.generate(null, "function ("))
                .isInstanceOf(GeneratorException.class)
                .hasMessageContaining("Generator error");
    }

    @Test
    void missingOutputGeneratorIsRejected() {
        assertThatThrownBy(() -> sandbox.generate("1", " "))
                .isInstanceOf(GeneratorException.class)
                .hasMessageContaining("required");
    }

    @Test
    void undefinedResultIsRejected() {
        assertThatThrownBy(() -> sandbox.generate(null, "function generateOutput() {}"))
                .isInstanceOf(GeneratorException.class)
                .hasMessageContaining("returned nothing");
    }
}
