import assert from 'node:assert/strict';
import { RoleAccessControlService, RoleAccessControlError, ACL_STATUS } from '../../src/services/RoleAccessControl.js';

export function runRoleAccessControlTests() {
  const service = new RoleAccessControlService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Policy pipeline',
    description: 'Configure baseline parameters for RoleAccessControl',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, ACL_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, ACL_STATUS.ACTIVE);
  assert.equal(active.status, ACL_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, ACL_STATUS.DRAFT);
  }, RoleAccessControlError);

  const queried = service.query({ status: ACL_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
