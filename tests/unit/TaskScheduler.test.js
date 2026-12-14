import assert from 'node:assert/strict';
import { TaskSchedulerService, TaskSchedulerError, TSK_STATUS } from '../../src/services/TaskScheduler.js';

export function runTaskSchedulerTests() {
  const service = new TaskSchedulerService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Task pipeline',
    description: 'Configure baseline parameters for TaskScheduler',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, TSK_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, TSK_STATUS.ACTIVE);
  assert.equal(active.status, TSK_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, TSK_STATUS.DRAFT);
  }, TaskSchedulerError);

  const queried = service.query({ status: TSK_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
