import assert from 'node:assert/strict';
import { MemberRegistryService, MemberRegistryError, MBR_STATUS } from '../../src/services/MemberRegistry.js';

export function runMemberRegistryTests() {
  const service = new MemberRegistryService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Member pipeline',
    description: 'Configure baseline parameters for MemberRegistry',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, MBR_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, MBR_STATUS.ACTIVE);
  assert.equal(active.status, MBR_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, MBR_STATUS.DRAFT);
  }, MemberRegistryError);

  const queried = service.query({ status: MBR_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
