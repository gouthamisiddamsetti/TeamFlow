import assert from 'node:assert/strict';
import { TimeTrackerService, TimeTrackerError, TMG_STATUS } from '../../src/services/TimeTracker.js';

export function runTimeTrackerTests() {
  const service = new TimeTrackerService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize WorkLog pipeline',
    description: 'Configure baseline parameters for TimeTracker',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, TMG_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, TMG_STATUS.ACTIVE);
  assert.equal(active.status, TMG_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, TMG_STATUS.DRAFT);
  }, TimeTrackerError);

  const queried = service.query({ status: TMG_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
