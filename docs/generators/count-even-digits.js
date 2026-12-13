// Example generators for a NUMBER_GEN problem: "How many of these digits are even?"
// Paste the input generator and the output generator into their own fields in the problem editor.

// ---- Input generator: runs once per user; its return value is that user's input.
function generateInput() {
  const digits = [];
  for (let i = 0; i < 1000; i++) {
    digits.push(Math.floor(Math.random() * 10));
  }
  return digits.join(' ');
}

// ---- Output generator: receives the value generateInput returned; returns the expected answer.
function generateOutput(input) {
  return input.split(' ').filter((d) => Number(d) % 2 === 0).length;
}
