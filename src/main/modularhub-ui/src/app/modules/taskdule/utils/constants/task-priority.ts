import { TaskPriority } from 'app/modules/taskdule/api/generated';

export const TASK_PRIORITIES: TaskPriority[] = [
  TaskPriority.Highest,
  TaskPriority.High,
  TaskPriority.Medium,
  TaskPriority.Low,
  TaskPriority.Lowest,
];

export const TASK_PRIORITY_ICONS: Record<TaskPriority, string> = {
  [TaskPriority.Highest]: 'pi pi-angle-double-up text-danger',
  [TaskPriority.High]: 'pi pi-angle-up text-accent',
  [TaskPriority.Medium]: 'pi pi-equals text-muted',
  [TaskPriority.Low]: 'pi pi-angle-down text-primary',
  [TaskPriority.Lowest]: 'pi pi-angle-double-down text-primary',
};
