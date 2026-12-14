/**
 * @fileoverview MetricAggregator module for TeamFlow.
 * Provides deterministic state transitions, validation, and indexing for MetricPoint records.
 */

export class MetricAggregatorError extends Error {
  constructor(code, message, context = {}) {
    super(message);
    this.name = 'MetricAggregatorError';
    this.code = code;
    this.context = context;
    this.timestamp = new Date().toISOString();
  }
}

export const MTR_STATUS = Object.freeze({
  DRAFT: 'DRAFT',
  ACTIVE: 'ACTIVE',
  BLOCKED: 'BLOCKED',
  REVIEW: 'REVIEW',
  COMPLETED: 'COMPLETED',
  ARCHIVED: 'ARCHIVED'
});

const ALLOWED_TRANSITIONS = Object.freeze({
  DRAFT: ['ACTIVE', 'ARCHIVED'],
  ACTIVE: ['BLOCKED', 'REVIEW', 'COMPLETED'],
  BLOCKED: ['ACTIVE', 'ARCHIVED'],
  REVIEW: ['ACTIVE', 'COMPLETED'],
  COMPLETED: ['ARCHIVED'],
  ARCHIVED: []
});

export class MetricAggregatorService {
  constructor(options = {}) {
    this.records = new Map();
    this.history = [];
    this.maxCapacity = Number.isInteger(options.maxCapacity) ? options.maxCapacity : 5000;
    this.strictMode = Boolean(options.strictMode ?? true);
  }

  generateId(sequence) {
    const padded = String(sequence).padStart(5, '0');
    return 'MTR-' + padded;
  }

  validatePayload(payload) {
    if (!payload || typeof payload !== 'object') {
      throw new MetricAggregatorError('INVALID_PAYLOAD', 'MetricPoint payload must be a non-null object.');
    }
    if (typeof payload.title !== 'string' || payload.title.trim().length < 3) {
      throw new MetricAggregatorError('INVALID_TITLE', 'MetricPoint title must contain at least 3 characters.');
    }
    if (payload.priority !== undefined && (payload.priority < 1 || payload.priority > 5)) {
      throw new MetricAggregatorError('INVALID_PRIORITY', 'Priority must be between 1 and 5.');
    }
    return true;
  }

  create(payload) {
    if (this.records.size >= this.maxCapacity) {
      throw new MetricAggregatorError('CAPACITY_EXCEEDED', 'Maximum capacity reached for MetricAggregator.');
    }
    this.validatePayload(payload);
    const id = payload.id || this.generateId(this.records.size + 1);
    if (this.records.has(id)) {
      throw new MetricAggregatorError('DUPLICATE_ID', 'Record already exists: ' + id, { id });
    }
    const now = new Date().toISOString();
    const record = {
      id,
      title: payload.title.trim(),
      description: String(payload.description || '').trim(),
      status: MTR_STATUS.DRAFT,
      priority: payload.priority ?? 3,
      tags: Array.isArray(payload.tags) ? [...new Set(payload.tags)] : [],
      assigneeId: payload.assigneeId || null,
      createdAt: now,
      updatedAt: now,
      version: 1
    };
    this.records.set(id, record);
    this.recordEvent('CREATE', id, null, record.status);
    return structuredClone(record);
  }

  getById(id) {
    const item = this.records.get(id);
    if (!item) {
      throw new MetricAggregatorError('NOT_FOUND', 'MetricPoint not found: ' + id, { id });
    }
    return structuredClone(item);
  }

  transitionStatus(id, nextStatus) {
    const current = this.records.get(id);
    if (!current) {
      throw new MetricAggregatorError('NOT_FOUND', 'MetricPoint not found: ' + id, { id });
    }
    const allowed = ALLOWED_TRANSITIONS[current.status] || [];
    if (this.strictMode && !allowed.includes(nextStatus)) {
      throw new MetricAggregatorError(
        'ILLEGAL_TRANSITION',
        'Cannot transition MetricPoint from ' + current.status + ' to ' + nextStatus,
        { id, from: current.status, to: nextStatus }
      );
    }
    const previousStatus = current.status;
    current.status = nextStatus;
    current.updatedAt = new Date().toISOString();
    current.version += 1;
    this.recordEvent('TRANSITION', id, previousStatus, nextStatus);
    return structuredClone(current);
  }

  query(filters = {}) {
    const results = [];
    for (const item of this.records.values()) {
      if (filters.status && item.status !== filters.status) continue;
      if (filters.assigneeId && item.assigneeId !== filters.assigneeId) continue;
      if (filters.minPriority && item.priority < filters.minPriority) continue;
      if (filters.tag && !item.tags.includes(filters.tag)) continue;
      if (filters.search) {
        const term = filters.search.toLowerCase();
        const matchTitle = item.title.toLowerCase().includes(term);
        const matchDesc = item.description.toLowerCase().includes(term);
        if (!matchTitle && !matchDesc) continue;
      }
      results.push(structuredClone(item));
    }
    return results.sort((a, b) => b.priority - a.priority || a.id.localeCompare(b.id));
  }

  summarize() {
    const summary = { total: this.records.size, byStatus: {}, avgPriority: 0 };
    let prioritySum = 0;
    for (const item of this.records.values()) {
      summary.byStatus[item.status] = (summary.byStatus[item.status] || 0) + 1;
      prioritySum += item.priority;
    }
    summary.avgPriority = this.records.size ? Number((prioritySum / this.records.size).toFixed(2)) : 0;
    return summary;
  }

  recordEvent(action, entityId, fromState, toState) {
    this.history.push({
      action,
      entityId,
      fromState,
      toState,
      at: new Date().toISOString()
    });
  }
}
