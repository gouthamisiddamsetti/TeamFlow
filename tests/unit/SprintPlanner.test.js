import assert from 'node:assert/strict';
import { SprintPlannerService, SprintPlannerError, SPR_STATUS } from '../../src/services/SprintPlanner.js';

export function runSprintPlannerTests() {
  const service = new SprintPlannerService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Sprint pipeline',
    description: 'Configure baseline parameters for SprintPlanner',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, SPR_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, SPR_STATUS.ACTIVE);
  assert.equal(active.status, SPR_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, SPR_STATUS.DRAFT);
  }, SprintPlannerError);

  const queried = service.query({ status: SPR_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
