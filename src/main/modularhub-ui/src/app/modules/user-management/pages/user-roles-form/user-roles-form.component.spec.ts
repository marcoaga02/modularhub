import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup, FormGroupDirective } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { of, throwError } from 'rxjs';
import { Gender, Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { UserResponse } from 'app/modules/user-management/api/generated';
import { UserService } from 'app/modules/user-management/api/services/user.service';
import { UserRolesFormComponent } from 'app/modules/user-management/pages/user-roles-form/user-roles-form.component';

describe('UserRolesFormComponent', () => {
  const SAVE = 'modules.user-management.pages.user-roles-form.save';
  const CANCEL = 'general.button.label.cancel';

  function role(id: string): RoleSummary {
    return {
      id: id as UUID,
      namespace: 'USER_MANAGEMENT',
      system: false,
      translations: [{ language: Language.En, name: id, description: `${id} description` }],
    };
  }

  const operator = role('operator');
  const auditor = role('auditor');
  const user: UserResponse = {
    id: 'user-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    taxIdNumber: 'RSSMRA80A01H501U',
    email: 'mario@test.it',
    username: 'mario.rossi',
    enabled: true,
    roles: [operator],
  };

  let fixture: ComponentFixture<UserRolesFormComponent>;
  let ref: DynamicDialogRef;
  let closedWith: unknown[];
  let userService: {
    getAssignableRoles: ReturnType<typeof vi.fn>;
    updateUserRoles: ReturnType<typeof vi.fn>;
  };
  let confirmDialog: { confirmDiscardChanges: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    ref = new DynamicDialogRef();
    closedWith = [];
    ref.onClose.subscribe((result) => closedWith.push(result));
    userService = {
      getAssignableRoles: vi.fn().mockReturnValue(of([operator, auditor])),
      updateUserRoles: vi.fn().mockReturnValue(of(user)),
    };
    confirmDialog = { confirmDiscardChanges: vi.fn() };
  });

  function createComponent() {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: DynamicDialogConfig, useValue: { data: { user } } },
        { provide: DynamicDialogRef, useValue: ref },
        { provide: UserService, useValue: userService },
      ],
    });
    fixture = TestBed.createComponent(UserRolesFormComponent);
  }

  async function setUp() {
    createComponent();
    await fixture.whenStable();
  }

  function form(): FormGroup | undefined {
    return fixture.debugElement
      .query(By.directive(FormGroupDirective))
      ?.injector.get(FormGroupDirective).form;
  }

  async function selectRoles(roleIds: UUID[]) {
    form()!.patchValue({ roleIds });
    await fixture.whenStable();
  }

  function button(label: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((instance) => instance.label === label)!;
  }

  async function click(label: string) {
    button(label).onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  describe('loading', () => {
    it('should start with the roles of the user selected', async () => {
      await setUp();

      expect(form()!.value).toEqual({ roleIds: [operator.id] });
      expect(button(SAVE).disabled).toBe(true);
    });

    it('should stop loading when the roles cannot be loaded', async () => {
      vi.useFakeTimers();
      userService.getAssignableRoles.mockReturnValue(throwError(() => new Error('unavailable')));
      createComponent();
      fixture.detectChanges();
      expect(form()).toBeUndefined();

      vi.advanceTimersByTime(MAX_RETRY_ATTEMPTS * RETRY_DELAY_MS);
      fixture.detectChanges();
      vi.useRealTimers();

      expect(form()).toBeDefined();
    });
  });

  describe('save', () => {
    it('should save the selected roles and close with the updated user', async () => {
      await setUp();
      await selectRoles([operator.id, auditor.id]);

      await click(SAVE);

      expect(userService.updateUserRoles).toHaveBeenCalledWith(user.id, [operator.id, auditor.id]);
      expect(closedWith).toEqual([user]);
    });

    it('should stay open and allow to save again when the roles cannot be saved', async () => {
      userService.updateUserRoles.mockReturnValue(throwError(() => new Error('last admin')));
      await setUp();
      await selectRoles([]);

      await click(SAVE);

      expect(closedWith).toEqual([]);
      expect(button(SAVE).loading).toBe(false);
      expect(button(SAVE).disabled).toBe(false);
    });

    it('should not allow to save when the selection is back to the initial roles', async () => {
      await setUp();
      await selectRoles([auditor.id]);
      await selectRoles([operator.id]);

      expect(button(SAVE).disabled).toBe(true);
    });
  });

  describe('cancel', () => {
    it('should close without asking when nothing changed', async () => {
      await setUp();

      await click(CANCEL);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(closedWith).toEqual([undefined]);
    });

    it('should close only after confirmation when the roles changed', async () => {
      await setUp();
      await selectRoles([]);

      await click(CANCEL);

      expect(closedWith).toEqual([]);
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      expect(closedWith).toEqual([undefined]);
    });
  });
});
