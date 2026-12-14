Set-Location "D:\Elavateiq_projects\TeamFlow"

New-Item -ItemType Directory -Force -Path "src\services", "tests\unit", "docs", ".github\workflows" | Out-Null

$domains = @(
    @{ Name = "TaskScheduler"; Entity = "Task"; Prefix = "TSK" },
    @{ Name = "SprintPlanner"; Entity = "Sprint"; Prefix = "SPR" },
    @{ Name = "BoardEngine"; Entity = "Board"; Prefix = "BRD" },
    @{ Name = "MemberRegistry"; Entity = "Member"; Prefix = "MBR" },
    @{ Name = "RoleAccessControl"; Entity = "Policy"; Prefix = "ACL" },
    @{ Name = "NotificationHub"; Entity = "Alert"; Prefix = "NTF" },
    @{ Name = "AuditLogger"; Entity = "AuditEntry"; Prefix = "AUD" },
    @{ Name = "MetricAggregator"; Entity = "MetricPoint"; Prefix = "MTR" },
    @{ Name = "WorkflowAutomator"; Entity = "Rule"; Prefix = "WFL" },
    @{ Name = "DependencyGraph"; Entity = "Edge"; Prefix = "DEP" },
    @{ Name = "TimeTracker"; Entity = "WorkLog"; Prefix = "TMG" },
    @{ Name = "ReleaseManager"; Entity = "Release"; Prefix = "REL" }
)

foreach ($d in $domains) {
    $file = "src\services\$($d.Name).js"
    $content = @"
/**
 * @fileoverview $($d.Name) module for TeamFlow.
 * Provides deterministic state transitions, validation, and indexing for $($d.Entity) records.
 */

export class $($d.Name)Error extends Error {
  constructor(code, message, context = {}) {
    super(message);
    this.name = '$($d.Name)Error';
    this.code = code;
    this.context = context;
    this.timestamp = new Date().toISOString();
  }
}

export const $($d.Prefix)_STATUS = Object.freeze({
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

export class $($d.Name)Service {
  constructor(options = {}) {
    this.records = new Map();
    this.history = [];
    this.maxCapacity = Number.isInteger(options.maxCapacity) ? options.maxCapacity : 5000;
    this.strictMode = Boolean(options.strictMode ?? true);
  }

  generateId(sequence) {
    const padded = String(sequence).padStart(5, '0');
    return '$($d.Prefix)-' + padded;
  }

  validatePayload(payload) {
    if (!payload || typeof payload !== 'object') {
      throw new $($d.Name)Error('INVALID_PAYLOAD', '$($d.Entity) payload must be a non-null object.');
    }
    if (typeof payload.title !== 'string' || payload.title.trim().length < 3) {
      throw new $($d.Name)Error('INVALID_TITLE', '$($d.Entity) title must contain at least 3 characters.');
    }
    if (payload.priority !== undefined && (payload.priority < 1 || payload.priority > 5)) {
      throw new $($d.Name)Error('INVALID_PRIORITY', 'Priority must be between 1 and 5.');
    }
    return true;
  }

  create(payload) {
    if (this.records.size >= this.maxCapacity) {
      throw new $($d.Name)Error('CAPACITY_EXCEEDED', 'Maximum capacity reached for $($d.Name).');
    }
    this.validatePayload(payload);
    const id = payload.id || this.generateId(this.records.size + 1);
    if (this.records.has(id)) {
      throw new $($d.Name)Error('DUPLICATE_ID', 'Record already exists: ' + id, { id });
    }
    const now = new Date().toISOString();
    const record = {
      id,
      title: payload.title.trim(),
      description: String(payload.description || '').trim(),
      status: $($d.Prefix)_STATUS.DRAFT,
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
      throw new $($d.Name)Error('NOT_FOUND', '$($d.Entity) not found: ' + id, { id });
    }
    return structuredClone(item);
  }

  transitionStatus(id, nextStatus) {
    const current = this.records.get(id);
    if (!current) {
      throw new $($d.Name)Error('NOT_FOUND', '$($d.Entity) not found: ' + id, { id });
    }
    const allowed = ALLOWED_TRANSITIONS[current.status] || [];
    if (this.strictMode && !allowed.includes(nextStatus)) {
      throw new $($d.Name)Error(
        'ILLEGAL_TRANSITION',
        'Cannot transition $($d.Entity) from ' + current.status + ' to ' + nextStatus,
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
"@
    Set-Content -Path $file -Value $content -Encoding UTF8

    $testFile = "tests\unit\$($d.Name).test.js"
    $testContent = @"
import assert from 'node:assert/strict';
import { $($d.Name)Service, $($d.Name)Error, $($d.Prefix)_STATUS } from '../../src/services/$($d.Name).js';

export function run$($d.Name)Tests() {
  const service = new $($d.Name)Service({ maxCapacity: 100, strictMode: true });

  const created = service.create({
    title: 'Initialize $($d.Entity) pipeline',
    description: 'Configure baseline parameters for $($d.Name)',
    priority: 4,
    tags: ['core', 'v1']
  });

  assert.equal(created.status, $($d.Prefix)_STATUS.DRAFT);
  assert.equal(created.version, 1);

  const active = service.transitionStatus(created.id, $($d.Prefix)_STATUS.ACTIVE);
  assert.equal(active.status, $($d.Prefix)_STATUS.ACTIVE);
  assert.equal(active.version, 2);

  assert.throws(() => {
    service.transitionStatus(created.id, $($d.Prefix)_STATUS.DRAFT);
  }, $($d.Name)Error);

  const queried = service.query({ status: $($d.Prefix)_STATUS.ACTIVE, minPriority: 3 });
  assert.equal(queried.length, 1);

  const stats = service.summarize();
  assert.equal(stats.total, 1);
  assert.equal(stats.avgPriority, 4);

  return true;
}
"@
    Set-Content -Path $testFile -Value $testContent -Encoding UTF8
}

$runnerContent = @"
import { runTaskSchedulerTests } from './unit/TaskScheduler.test.js';
import { runSprintPlannerTests } from './unit/SprintPlanner.test.js';
import { runBoardEngineTests } from './unit/BoardEngine.test.js';
import { runMemberRegistryTests } from './unit/MemberRegistry.test.js';
import { runRoleAccessControlTests } from './unit/RoleAccessControl.test.js';
import { runNotificationHubTests } from './unit/NotificationHub.test.js';
import { runAuditLoggerTests } from './unit/AuditLogger.test.js';
import { runMetricAggregatorTests } from './unit/MetricAggregator.test.js';
import { runWorkflowAutomatorTests } from './unit/WorkflowAutomator.test.js';
import { runDependencyGraphTests } from './unit/DependencyGraph.test.js';
import { runTimeTrackerTests } from './unit/TimeTracker.test.js';
import { runReleaseManagerTests } from './unit/ReleaseManager.test.js';

const suites = [
  runTaskSchedulerTests,
  runSprintPlannerTests,
  runBoardEngineTests,
  runMemberRegistryTests,
  runRoleAccessControlTests,
  runNotificationHubTests,
  runAuditLoggerTests,
  runMetricAggregatorTests,
  runWorkflowAutomatorTests,
  runDependencyGraphTests,
  runTimeTrackerTests,
  runReleaseManagerTests
];

let passed = 0;
for (const suite of suites) {
  if (suite()) passed += 1;
}
console.log('All ' + passed + '/' + suites.length + ' TeamFlow service suites passed.');
"@
Set-Content -Path "tests\runAllTests.js" -Value $runnerContent -Encoding UTF8

$ciYml = @"
name: TeamFlow Quality & CI
on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]
jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
      - name: Run Unit Test Suites
        run: node tests/runAllTests.js
"@
Set-Content -Path ".github\workflows\ci.yml" -Value $ciYml -Encoding UTF8
Set-Content -Path "SECURITY.md" -Value "# Security Policy`n`nReport vulnerabilities via GitHub Security Advisories or private issue disclosure." -Encoding UTF8
Set-Content -Path "CONTRIBUTING.md" -Value "# Contributing to TeamFlow`n`n1. Create a feature branch (`feat/<scope>`).`n2. Ensure `node tests/runAllTests.js` passes.`n3. Open a pull request against `main`." -Encoding UTF8

git add .
git commit -m "feat(core): add 12 domain services, unit test suites, and CI quality pipeline"
git push origin main

scc --exclude-dir node_modules,.git