package com.comp.web.service.generator;

/** A problem's input/output generator failed. The message is safe to show to the problem's author. */
public class GeneratorException extends RuntimeException {
    public GeneratorException(String message) {
        super(message);
    }
}
