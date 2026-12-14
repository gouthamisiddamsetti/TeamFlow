import assert from 'node:assert/strict';
import { WorkflowAutomatorService, WorkflowAutomatorError, WFL_STATUS } from '../../src/services/WorkflowAutomator.js';

export function runWorkflowAutomatorTests() {
  const service = new WorkflowAutomatorService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Rule pipeline',
    description: 'Configure baseline parameters for WorkflowAutomator',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, WFL_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, WFL_STATUS.ACTIVE);
  assert.equal(active.status, WFL_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, WFL_STATUS.DRAFT);
  }, WorkflowAutomatorError);

  const queried = service.query({ status: WFL_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
