import assert from 'node:assert/strict';
import { DependencyGraphService, DependencyGraphError, DEP_STATUS } from '../../src/services/DependencyGraph.js';

export function runDependencyGraphTests() {
  const service = new DependencyGraphService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Edge pipeline',
    description: 'Configure baseline parameters for DependencyGraph',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, DEP_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, DEP_STATUS.ACTIVE);
  assert.equal(active.status, DEP_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, DEP_STATUS.DRAFT);
  }, DependencyGraphError);

  const queried = service.query({ status: DEP_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
