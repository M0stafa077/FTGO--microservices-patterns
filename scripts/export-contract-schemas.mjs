// Writes one JSON Schema file per message of @ftgo/contracts, for the Java Order Service.
// Runs after `tsc -b`, as part of `pnpm build`.
import { mkdir, rm, writeFile } from 'node:fs/promises';

import * as contracts from '../libs/contracts/dist/index.js';

const { CommandDefinition, EventDefinition, FailureReplyPayload } = contracts;

const outputDirectory = new URL('../libs/contracts/json-schema/', import.meta.url);

const messages = [];
for (const definition of Object.values(contracts)) {
  if (definition instanceof EventDefinition) {
    messages.push({ kind: 'events', type: definition.type, payload: definition.payload });
  }
  if (definition instanceof CommandDefinition) {
    messages.push({ kind: 'commands', type: definition.type, payload: definition.payload });
    messages.push({
      kind: 'replies',
      type: definition.reply.type,
      payload: definition.reply.payload,
    });
  }
}
messages.push({ kind: 'replies', type: 'FailureReply', payload: FailureReplyPayload });

const types = new Set(messages.map(({ type }) => type));
if (types.size !== messages.length) {
  throw new Error(
    'Two messages in @ftgo/contracts share a type, so their schema files would collide',
  );
}

await rm(outputDirectory, { recursive: true, force: true });
for (const { kind, type, payload } of messages) {
  const directory = new URL(`${kind}/`, outputDirectory);
  await mkdir(directory, { recursive: true });
  const schema = {
    $schema: 'https://json-schema.org/draft/2020-12/schema',
    $id: `urn:ftgo:contracts:${kind}:${type}`,
    title: type,
    ...payload,
  };
  await writeFile(new URL(`${type}.json`, directory), `${JSON.stringify(schema, null, 2)}\n`);
}

process.stdout.write(
  `Exported ${messages.length} JSON Schema files to libs/contracts/json-schema\n`,
);
