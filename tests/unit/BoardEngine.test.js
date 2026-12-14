import assert from 'node:assert/strict';
import { BoardEngineService, BoardEngineError, BRD_STATUS } from '../../src/services/BoardEngine.js';

export function runBoardEngineTests() {
  const service = new BoardEngineService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize Board pipeline',
    description: 'Configure baseline parameters for BoardEngine',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, BRD_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, BRD_STATUS.ACTIVE);
  assert.equal(active.status, BRD_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, BRD_STATUS.DRAFT);
  }, BoardEngineError);

  const queried = service.query({ status: BRD_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
