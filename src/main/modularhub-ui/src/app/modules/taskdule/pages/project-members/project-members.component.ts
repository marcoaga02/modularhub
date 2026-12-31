import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { MenuItem } from 'primeng/api';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Menu } from 'primeng/menu';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { Tooltip } from 'primeng/tooltip';
import { map } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { TemplateItemDirective } from 'app/core/utils/directives/template-item.directive';
import { range } from 'app/core/utils/functions/collection.utils';
import { isCurrentAccount } from 'app/core/utils/functions/account.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { RoleNamePipe } from 'app/core/utils/pipes/role-name-pipe';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { ProjectMemberResponse, ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import {
  ProjectMemberAddComponent,
  ProjectMemberAddConfig,
} from 'app/modules/taskdule/pages/project-member-add/project-member-add.component';
import {
  ProjectMemberRemoveComponent,
  ProjectMemberRemoveConfig,
} from 'app/modules/taskdule/pages/project-member-remove/project-member-remove.component';
import {
  ProjectMemberRoleComponent,
  ProjectMemberRoleConfig,
} from 'app/modules/taskdule/pages/project-member-role/project-member-role.component';
import {
  canManageMember,
  isOnlyAdmin,
} from 'app/modules/taskdule/pages/project-members/project-members.utils';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';

const SKELETON_ROWS = 4;

@Component({
  selector: 'app-project-members',
  imports: [
    TranslatePipe,
    Avatar,
    Button,
    Menu,
    Skeleton,
    TableModule,
    Tag,
    Tooltip,
    RoleNamePipe,
    TemplateItemDirective,
    ItemCountComponent,
    LoadErrorComponent,
  ],
  templateUrl: './project-members.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class ProjectMembersComponent {
  private readonly destroyRef = inject(DestroyRef);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly dialogService = inject(DialogService);
  private readonly notifications = inject(NotificationService);
  private readonly accountService = inject(AccountService);
  private readonly projectMemberService = inject(ProjectMemberService);

  private readonly project = toSignal(
    this.route.data.pipe(map((data): ProjectResponse => data['project'])),
    { requireSync: true },
  );

  protected readonly skeletonRows = range(SKELETON_ROWS);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  private readonly members = signal<ProjectMemberResponse[]>([]);

  protected readonly rows = computed(() =>
    this.members().map((member) => ({
      ...member,
      fullName: getFullName(member.firstname, member.lastname),
      initials: getInitials(member.firstname, member.lastname),
      isCurrentUser: this.isCurrentUser(member),
      canManage: canManageMember(member, this.project()),
      isOnlyAdmin: isOnlyAdmin(member, this.members()),
      menuItems: this.menuItemsOf(member),
    })),
  );

  constructor() {
    this.loadMembers();
  }

  protected onRetry() {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.loadMembers();
  }

  protected onAddClick() {
    this.dialogService
      .open<ProjectMemberAddComponent, ProjectMemberAddConfig>(ProjectMemberAddComponent, {
        ...FORM_DIALOG_CONFIG,
        data: { project: this.project() },
      })
      ?.onClose.subscribe((added: ProjectMemberResponse[] | undefined) => {
        if (added) {
          this.showSuccess(added.length === 1 ? 'added.one' : 'added.other', added.length);
          this.loadMembers();
        }
      });
  }

  private onChangeRole(member: ProjectMemberResponse) {
    this.dialogService
      .open<ProjectMemberRoleComponent, ProjectMemberRoleConfig>(ProjectMemberRoleComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '32rem',
        data: { project: this.project(), member },
      })
      ?.onClose.subscribe((updated: ProjectMemberResponse | undefined) => {
        if (!updated) {
          return;
        }

        this.showSuccess('role-changed');
        this.loadMembers();
        if (this.isCurrentUser(member)) {
          void this.router.navigate([], {
            relativeTo: this.route,
            onSameUrlNavigation: 'reload',
          });
        }
      });
  }

  private onRemove(member: ProjectMemberResponse) {
    const isCurrentUser = this.isCurrentUser(member);

    this.dialogService
      .open<ProjectMemberRemoveComponent, ProjectMemberRemoveConfig>(ProjectMemberRemoveComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '24rem',
        data: { projectId: this.project().id, member, isCurrentUser },
      })
      ?.onClose.subscribe((removed: ProjectMemberResponse | undefined) => {
        if (!removed) {
          return;
        }

        this.showSuccess(isCurrentUser ? 'left' : 'removed');
        if (isCurrentUser) {
          void this.router.navigateByUrl(PROJECT_LIST_URL);
        } else {
          this.loadMembers();
        }
      });
  }

  private menuItemsOf(member: ProjectMemberResponse): MenuItem[] {
    return [
      {
        label: 'modules.taskdule.pages.project-members.change-role',
        icon: 'pi pi-shield',
        command: () => this.onChangeRole(member),
      },
      { separator: true },
      {
        label: 'modules.taskdule.pages.project-members.remove',
        icon: 'pi pi-trash',
        danger: true,
        command: () => this.onRemove(member),
      },
    ];
  }

  private isCurrentUser(member: ProjectMemberResponse): boolean {
    return isCurrentAccount(member.username, this.accountService.account());
  }

  private loadMembers() {
    this.projectMemberService
      .getMembers(this.project().id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (members) => {
          this.members.set(members);
          this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.loadFailed.set(!this.members().length);
        },
      });
  }

  private showSuccess(messageKey: string, count?: number) {
    this.notifications.success(`modules.taskdule.pages.project-members.messages.${messageKey}`, {
      count,
    });
  }
}
