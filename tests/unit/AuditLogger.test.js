import assert from 'node:assert/strict';
import { AuditLoggerService, AuditLoggerError, AUD_STATUS } from '../../src/services/AuditLogger.js';

export function runAuditLoggerTests() {
  const service = new AuditLoggerService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize AuditEntry pipeline',
    description: 'Configure baseline parameters for AuditLogger',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, AUD_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, AUD_STATUS.ACTIVE);
  assert.equal(active.status, AUD_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, AUD_STATUS.DRAFT);
  }, AuditLoggerError);

  const queried = service.query({ status: AUD_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
