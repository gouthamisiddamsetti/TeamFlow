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
