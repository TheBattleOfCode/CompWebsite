# Writing problem generators

Every user gets a personal input for each problem, so answers cannot be copied between users.
A problem has two JavaScript generators:

| Generator | Required | Runs | Returns |
|-----------|----------|------|---------|
| Input generator | no | once per user, on their first visit | the input shown to that user |
| Output generator | yes | right after the input generator | the expected answer for that input |

## Two styles

**Functions.** Define `generateInput()` and `generateOutput(input)`. The output generator receives the
exact value the input generator returned (a string, number, array or object).

**Expressions.** Write code whose last expression is the result. In the output generator, the input is
available as the global `input`.

```js
// input generator
[3, 4]
// output generator
input[0] + input[1]
```

## How values are shown and compared

- Strings are shown as they are. Numbers lose a needless `.0`. Arrays and objects are shown as JSON.
- An answer is correct when it equals the expected output after trimming surrounding whitespace and
  trailing spaces on each line, and ignoring `\r\n` versus `\n`. If both are single numbers they are compared
  by value, so `20`, `20.0` and `2e1` all match.

## Sandbox

Generators run on the server in a sandbox (Rhino, ES6):

- no access to Java, files, the network or timers;
- at most about 2 seconds and 50 million instructions per run;
- input and output are limited to 100 000 characters each.

A generator that fails, loops or returns nothing is rejected when the problem is saved. Use
**Try the generators** in the editor to run them once and see a sample input and answer.

Changing a problem's generators gives every user a fresh input. Points already earned are kept.

## Examples

- [count-even-digits.js](count-even-digits.js): random input, computed answer
- [fixed-answer.js](fixed-answer.js): no input, fixed answer
