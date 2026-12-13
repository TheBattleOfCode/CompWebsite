package com.comp.web.service.generator;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.EcmaError;
import org.mozilla.javascript.EvaluatorException;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.JavaScriptException;
import org.mozilla.javascript.NativeJSON;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Runs problem-author JavaScript (input/output generators) in a locked-down Rhino context.
 *
 * <p>Isolation guarantees:
 * <ul>
 *   <li>No access to Java: safe standard objects only (no {@code Packages}, {@code java}, {@code JavaImporter})
 *       and a {@code ClassShutter} that refuses every Java class.</li>
 *   <li>Bounded CPU: an instruction budget and a wall-clock deadline abort runaway scripts (e.g. infinite loops).</li>
 *   <li>Bounded output: generated input/output larger than {@code maxOutputChars} is rejected.</li>
 * </ul>
 *
 * <p>Supported generator styles (both are accepted for each generator):
 * <ul>
 *   <li>Function style: {@code function generateInput() {...}} and {@code function generateOutput(input) {...}}.</li>
 *   <li>Expression style (legacy): the value of the script's last expression; the output script sees the
 *       generated value as the global {@code input}.</li>
 * </ul>
 * Both generators run in the same context, so the output generator receives the input as the original
 * JavaScript value (array, object, number...), not as a re-parsed string.
 */
@Component
public class GeneratorSandbox {

    private static final int INSTRUCTION_CHECK_INTERVAL = 10_000;

    private final SandboxContextFactory contextFactory;
    private final int maxOutputChars;

    public GeneratorSandbox(
            @Value("${app.generator.timeout-ms:2000}") long timeoutMs,
            @Value("${app.generator.max-instructions:50000000}") long maxInstructions,
            @Value("${app.generator.max-output-chars:100000}") int maxOutputChars) {
        this.contextFactory = new SandboxContextFactory(timeoutMs, maxInstructions);
        this.maxOutputChars = maxOutputChars;
    }

    /** Result of running a problem's generators once. */
    public record GeneratedChallenge(String input, String output) { }

    /**
     * Runs the input generator (if any) then the output generator.
     *
     * @throws GeneratorException if either script fails, times out, or produces no/too much output
     */
    public GeneratedChallenge generate(String inputGeneratorCode, String outputGeneratorCode) {
        if (isBlank(outputGeneratorCode)) {
            throw new GeneratorException("The output generator is required.");
        }
        Context cx = contextFactory.enterContext();
        try {
            ((SandboxContext) cx).startClock();
            ScriptableObject scope = cx.initSafeStandardObjects();

            Object inputValue = "";
            if (!isBlank(inputGeneratorCode)) {
                inputValue = run(cx, scope, inputGeneratorCode, "input-generator", "generateInput", new Object[0]);
                if (inputValue == null || inputValue instanceof Undefined) {
                    throw new GeneratorException("The input generator returned nothing.");
                }
            }
            ScriptableObject.putProperty(scope, "input", inputValue);
            Object outputValue = run(cx, scope, outputGeneratorCode, "output-generator", "generateOutput",
                    new Object[]{inputValue});
            if (outputValue == null || outputValue instanceof Undefined) {
                throw new GeneratorException("The output generator returned nothing.");
            }
            return new GeneratedChallenge(
                    limit(stringify(cx, scope, inputValue), "input"),
                    limit(stringify(cx, scope, outputValue), "output"));
        } catch (SandboxLimitError e) {
            throw new GeneratorException(e.getMessage());
        } catch (JavaScriptException | EcmaError | EvaluatorException e) {
            throw new GeneratorException("Generator error: " + e.details() + lineInfo(e));
        } catch (RhinoException e) {
            throw new GeneratorException("Generator error: " + e.getMessage());
        } finally {
            Context.exit();
        }
    }

    /**
     * Evaluates a script. If it defines {@code functionName}, that function is called with {@code args};
     * otherwise the script's completion value is used.
     */
    private Object run(Context cx, ScriptableObject scope, String code, String sourceName,
                       String functionName, Object[] args) {
        // Remove a previous definition so a function from the input script can't leak into the output step.
        scope.delete(functionName);
        Object completion = cx.evaluateString(scope, code, sourceName, 1, null);
        Object fn = ScriptableObject.getProperty(scope, functionName);
        if (fn instanceof Function function) {
            return function.call(cx, scope, scope, args);
        }
        return completion;
    }

    /** Strings are used as-is; numbers without a needless ".0"; everything else as JSON. */
    private String stringify(Context cx, Scriptable scope, Object value) {
        if (value instanceof CharSequence) {
            return value.toString();
        }
        if (value instanceof Number number) {
            double d = number.doubleValue();
            if (d == Math.rint(d) && !Double.isInfinite(d) && Math.abs(d) < 1e15) {
                return String.valueOf((long) d);
            }
            return Context.toString(value);
        }
        if (value instanceof Boolean) {
            return value.toString();
        }
        Object json = NativeJSON.stringify(cx, scope, value, null, null);
        return json instanceof Undefined ? Context.toString(value) : json.toString();
    }

    private String limit(String value, String what) {
        if (value.length() > maxOutputChars) {
            throw new GeneratorException("The generated " + what + " is too large (max " + maxOutputChars + " characters).");
        }
        return value;
    }

    private static String lineInfo(RhinoException e) {
        return e.lineNumber() > 0 ? " (" + e.sourceName() + ", line " + e.lineNumber() + ")" : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // ---- Resource limits ----------------------------------------------------------------------

    /** Thrown (as an Error, so scripts cannot catch it) when a script exceeds its budget. */
    static final class SandboxLimitError extends Error {
        SandboxLimitError(String message) {
            super(message, null, false, false);
        }
    }

    static final class SandboxContext extends Context {
        private long deadline;
        private long instructions;

        SandboxContext(ContextFactory factory) {
            super(factory);
        }

        void startClock() {
            instructions = 0;
            deadline = System.currentTimeMillis() + ((SandboxContextFactory) getFactory()).timeoutMs;
        }
    }

    static final class SandboxContextFactory extends ContextFactory {
        private final long timeoutMs;
        private final long maxInstructions;

        SandboxContextFactory(long timeoutMs, long maxInstructions) {
            this.timeoutMs = timeoutMs;
            this.maxInstructions = maxInstructions;
        }

        @Override
        protected Context makeContext() {
            SandboxContext cx = new SandboxContext(this);
            cx.setLanguageVersion(Context.VERSION_ES6);
            // Interpreted mode is required for instruction counting (and avoids generating Java classes).
            cx.setOptimizationLevel(-1);
            cx.setInstructionObserverThreshold(INSTRUCTION_CHECK_INTERVAL);
            cx.setClassShutter(className -> false);
            cx.setMaximumInterpreterStackDepth(1_000);
            return cx;
        }

        @Override
        protected void observeInstructionCount(Context cx, int instructionCount) {
            SandboxContext scx = (SandboxContext) cx;
            scx.instructions += instructionCount;
            if (scx.instructions > maxInstructions) {
                throw new SandboxLimitError("The generator used too much computation (instruction limit reached).");
            }
            if (System.currentTimeMillis() > scx.deadline) {
                throw new SandboxLimitError("The generator took too long (time limit " + timeoutMs + " ms).");
            }
        }

        @Override
        protected boolean hasFeature(Context cx, int featureIndex) {
            if (featureIndex == Context.FEATURE_ENHANCED_JAVA_ACCESS) {
                return false;
            }
            return super.hasFeature(cx, featureIndex);
        }
    }
}
