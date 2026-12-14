import assert from 'node:assert/strict';
import { MetricAggregatorService, MetricAggregatorError, MTR_STATUS } from '../../src/services/MetricAggregator.js';

export function runMetricAggregatorTests() {
  const service = new MetricAggregatorService({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize MetricPoint pipeline',
    description: 'Configure baseline parameters for MetricAggregator',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, MTR_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, MTR_STATUS.ACTIVE);
  assert.equal(active.status, MTR_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, MTR_STATUS.DRAFT);
  }, MetricAggregatorError);

  const queried = service.query({ status: MTR_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
