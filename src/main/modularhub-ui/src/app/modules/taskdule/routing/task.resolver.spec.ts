import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  convertToParamMap,
  RedirectCommand,
  RouterStateSnapshot,
} from '@angular/router';
import { firstValueFrom, Observable, of, throwError } from 'rxjs';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { taskResolver } from 'app/modules/taskdule/routing/task.resolver';

describe('taskResolver', () => {
  let taskService: { getTask: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    taskService = { getTask: vi.fn() };
    TestBed.configureTestingModule({
      providers: [{ provide: TaskService, useValue: taskService }],
    });
  });

  function resolve() {
    const route = {
      paramMap: convertToParamMap({ taskUuid: 'task-id' }),
      parent: { data: { project: { id: 'project-id' } } },
    } as unknown as ActivatedRouteSnapshot;
    return firstValueFrom(
      TestBed.runInInjectionContext(
        () => taskResolver(route, {} as RouterStateSnapshot) as Observable<unknown>,
      ),
    );
  }

  it('should resolve the task of the route in the project of the parent route', async () => {
    const task = { id: 'task-id' };
    taskService.getTask.mockReturnValue(of(task));

    expect(await resolve()).toBe(task);
    expect(taskService.getTask).toHaveBeenCalledWith('project-id', 'task-id');
  });

  it('should redirect to the tasks of the project when the task cannot be loaded', async () => {
    taskService.getTask.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 404 })));

    const result = await resolve();

    expect(result).toBeInstanceOf(RedirectCommand);
    expect((result as RedirectCommand).redirectTo.toString()).toBe(
      '/taskdule/projects/project-id/tasks',
    );
  });
});
