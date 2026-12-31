import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, Router } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Menu } from 'primeng/menu';
import { Table } from 'primeng/table';
import { BehaviorSubject, Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  ProjectMemberResponse,
  ProjectResponse,
  ProjectRoleSummary,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { ProjectMemberAddComponent } from 'app/modules/taskdule/pages/project-member-add/project-member-add.component';
import { ProjectMemberRemoveComponent } from 'app/modules/taskdule/pages/project-member-remove/project-member-remove.component';
import { ProjectMemberRoleComponent } from 'app/modules/taskdule/pages/project-member-role/project-member-role.component';
import { ProjectMembersComponent } from 'app/modules/taskdule/pages/project-members/project-members.component';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectMembersComponent', () => {
  const PAGE = 'modules.taskdule.pages.project-members';
  const ADD = `${PAGE}.add`;
  const CHANGE_ROLE = `${PAGE}.change-role`;
  const REMOVE = `${PAGE}.remove`;
  const MORE = 'general.button.label.more';
  const project: ProjectResponse = {
    id: 'project-id' as UUID,
    name: 'ModularHub',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };
  const me = memberWith('anna', ADMIN_ROLE);
  const bruno = memberWith('bruno', MEMBER_ROLE);
  const carla = memberWith('carla', ADMIN_ROLE);

  function memberWith(username: string, role: ProjectRoleSummary): ProjectMemberResponse {
    return { userId: `${username}-id` as UUID, firstname: username, lastname: 'R', username, role };
  }

  let fixture: ComponentFixture<ProjectMembersComponent>;
  let route: { data: BehaviorSubject<{ project: ProjectResponse }> };
  let router: { navigate: Mock; navigateByUrl: Mock };
  let dialogClose: Subject<unknown>;
  let dialogService: {
    open: Mock<(component: unknown, config: { data: unknown }) => { onClose: Observable<unknown> }>;
  };
  let projectMemberService: { getMembers: Mock };
  let notifications: { success: Mock };

  beforeEach(() => {
    route = { data: new BehaviorSubject({ project }) };
    router = { navigate: vi.fn(), navigateByUrl: vi.fn() };
    dialogClose = new Subject();
    dialogService = { open: vi.fn(() => ({ onClose: dialogClose })) };
    projectMemberService = { getMembers: vi.fn().mockReturnValue(of([me, bruno, carla])) };
    notifications = { success: vi.fn() };
  });

  function createComponent() {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: NotificationService, useValue: notifications },
        { provide: ActivatedRoute, useValue: route },
        { provide: Router, useValue: router },
        { provide: DialogService, useValue: dialogService },
        { provide: ProjectMemberService, useValue: projectMemberService },
        {
          provide: AccountService,
          useValue: {
            account: () => ({ username: me.username }),
          },
        },
      ],
    });
    fixture = TestBed.createComponent(ProjectMembersComponent);
  }

  async function setUp() {
    createComponent();
    await fixture.whenStable();
  }

  function shownIds(): UUID[] {
    const table: Table = fixture.debugElement.query(By.directive(Table)).componentInstance;
    return table.value.map((row: ProjectMemberResponse) => row.userId);
  }

  function manageableIds(): UUID[] {
    const menus = fixture.debugElement
      .queryAll(By.directive(Menu))
      .map((debug) => (debug.componentInstance as Menu).model);
    const table: Table = fixture.debugElement.query(By.directive(Table)).componentInstance;
    return table.value.filter((row) => menus.includes(row.menuItems)).map((row) => row.userId);
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  function buttons(): Button[] {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button);
  }

  function choose(member: ProjectMemberResponse, label: string) {
    const menu: Menu = fixture.debugElement.queryAll(By.directive(Menu))[
      shownIds().indexOf(member.userId)
    ].componentInstance;
    menu.model!.find((item) => item.label === label)!.command!({});
  }

  function addClick() {
    buttons()
      .find((button) => button.label === ADD)!
      .onClick.emit(new MouseEvent('click'));
  }

  async function closeWith(result: unknown) {
    dialogClose.next(result);
    await fixture.whenStable();
  }

  describe('loading', () => {
    it('should show the members of the project', async () => {
      await setUp();

      expect(projectMemberService.getMembers).toHaveBeenCalledWith(project.id);
      expect(shownIds()).toEqual([me.userId, bruno.userId, carla.userId]);
    });

    it('should load the members again on retry when they cannot be loaded', async () => {
      projectMemberService.getMembers.mockReturnValueOnce(
        throwError(() => new Error('unavailable')),
      );
      await setUp();

      await retry();

      expect(loadError()).toBeUndefined();
      expect(shownIds()).toEqual([me.userId, bruno.userId, carla.userId]);
    });

    it('should keep the members already shown when they cannot be reloaded', async () => {
      await setUp();
      projectMemberService.getMembers.mockReturnValue(throwError(() => new Error('unavailable')));

      addClick();
      await closeWith([carla]);

      expect(loadError()).toBeUndefined();
      expect(shownIds()).toEqual([me.userId, bruno.userId, carla.userId]);
    });

    it('should not allow to change or remove the only admin', async () => {
      projectMemberService.getMembers.mockReturnValue(of([me, bruno]));

      await setUp();

      const disabled = buttons()
        .filter((button) => button.ariaLabel === MORE)
        .map((button) => button.disabled);
      expect(disabled).toEqual([true, false]);
    });

    it('should offer the actions on an admin only to an admin', async () => {
      await setUp();
      expect(manageableIds()).toEqual([me.userId, bruno.userId, carla.userId]);

      route.data.next({ project: { ...project, role: MEMBER_ROLE } });
      await fixture.whenStable();

      expect(manageableIds()).toEqual([bruno.userId]);
    });
  });

  describe('add', () => {
    it('should reload the members only once they are added', async () => {
      await setUp();
      addClick();
      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectMemberAddComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ project });

      await closeWith(undefined);
      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(1);

      await closeWith([bruno, carla]);
      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(2);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        `${PAGE}.messages.added.other`,
        { count: 2 },
      );
    });
  });

  describe('change role', () => {
    it('should reload the members without leaving when the role of another member changes', async () => {
      await setUp();
      choose(bruno, CHANGE_ROLE);
      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectMemberRoleComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ project, member: bruno });

      await closeWith({ ...bruno, role: ADMIN_ROLE });

      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(2);
      expect(router.navigate).not.toHaveBeenCalled();
    });

    it('should reload the project of the route when the current user changes their role', async () => {
      await setUp();
      choose(me, CHANGE_ROLE);

      await closeWith({ ...me, role: MEMBER_ROLE });

      expect(router.navigate).toHaveBeenCalledWith([], {
        relativeTo: route,
        onSameUrlNavigation: 'reload',
      });
    });

    it('should do nothing when the dialog is cancelled', async () => {
      await setUp();
      choose(me, CHANGE_ROLE);

      await closeWith(undefined);

      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(1);
      expect(router.navigate).not.toHaveBeenCalled();
      expect(notifications.success).not.toHaveBeenCalled();
    });
  });

  describe('remove', () => {
    it('should reload the members when another member is removed', async () => {
      await setUp();
      choose(bruno, REMOVE);
      expect(dialogService.open.mock.lastCall![0]).toBe(ProjectMemberRemoveComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({
        projectId: project.id,
        member: bruno,
        isCurrentUser: false,
      });

      await closeWith(bruno);

      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(2);
      expect(router.navigateByUrl).not.toHaveBeenCalled();
    });

    it('should go to the project list when the current user leaves the project', async () => {
      await setUp();
      choose(me, REMOVE);
      expect(dialogService.open.mock.lastCall![1].data).toMatchObject({ isCurrentUser: true });

      await closeWith(me);

      expect(router.navigateByUrl).toHaveBeenCalledWith('/taskdule');
      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(1);
    });

    it('should do nothing when the dialog is cancelled', async () => {
      await setUp();
      choose(me, REMOVE);

      await closeWith(undefined);

      expect(router.navigateByUrl).not.toHaveBeenCalled();
      expect(projectMemberService.getMembers).toHaveBeenCalledTimes(1);
      expect(notifications.success).not.toHaveBeenCalled();
    });
  });
});
