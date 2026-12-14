import assert from 'node:assert/strict';
import { NotificationHubService, NotificationHubError, NTF_STATUS } from '../../src/services/NotificationHub.js';

export function runNotificationHubTests() {
  const service = new NotificationHubService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Alert pipeline',
    description: 'Configure baseline parameters for NotificationHub',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, NTF_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, NTF_STATUS.ACTIVE);
  assert.equal(active.status, NTF_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, NTF_STATUS.DRAFT);
  }, NotificationHubError);

  const queried = service.query({ status: NTF_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
