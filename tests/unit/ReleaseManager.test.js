import assert from 'node:assert/strict';
import { ReleaseManagerService, ReleaseManagerError, REL_STATUS } from '../../src/services/ReleaseManager.js';

export function runReleaseManagerTests() {
  const service = new ReleaseManagerService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Release pipeline',
    description: 'Configure baseline parameters for ReleaseManager',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, REL_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, REL_STATUS.ACTIVE);
  assert.equal(active.status, REL_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, REL_STATUS.DRAFT);
  }, ReleaseManagerError);

  const queried = service.query({ status: REL_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
