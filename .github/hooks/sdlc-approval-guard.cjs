const fs = require('node:fs');

const event = JSON.parse(fs.readFileSync(0, 'utf8'));
const toolName = typeof event.toolName === 'string' ? event.toolName : '';
const isShellTool = /terminal|shell|command|execute|bash|powershell/i.test(toolName);

if (!isShellTool) {
  process.stdout.write('{}');
  process.exit(0);
}

const toolInput = event.toolInput ?? event.toolArgs ?? event.arguments ?? event.input ?? {};
const commandText = typeof toolInput === 'string' ? toolInput : JSON.stringify(toolInput);
const gatedCommand =
  /\bgit\s+(?:commit|push|merge|tag)\b/im.test(commandText) ||
  /\bgh\s+pr\s+create\b/im.test(commandText);

if (gatedCommand) {
  process.stdout.write(JSON.stringify({
    permissionDecision: 'ask',
    permissionDecisionReason:
      'This action changes or publishes Git history or creates a pull request. Confirm explicit, action-specific human authorization before proceeding.'
  }));
} else {
  process.stdout.write('{}');
}
